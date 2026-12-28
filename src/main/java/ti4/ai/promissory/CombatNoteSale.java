package ti4.ai.promissory;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.AiExperiments;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.GameHorizon;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.perception.PromptButton;
import ti4.ai.tactical.CombatForecast;
import ti4.ai.tactical.CombatForecast.ExtraDie;
import ti4.ai.tactical.CombatRules;
import ti4.ai.trade.TradeRules;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ComponentIdEnvelope;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;

@UtilityClass
public class CombatNoteSale {

    public static final String BUY_PREFIX = "noteSaleBuy_";
    public static final String DECLINE_PREFIX = "noteSaleNo_";
    public static final int PRICE = 1;
    static final long PATIENCE_MILLIS = Duration.ofMinutes(5).toMillis();
    static final int NEAR_WIN_GAP = 2;
    static final String SOLD_KEY = "combatNoteSold";
    private static final String KEY = "noteSale|";
    private static final String ROLL_PREFIX = "combatRoll_";
    private static final String SEPARATOR = "_";
    private static final String FIELD = ";";
    private static final int ROLL_PARTS = 3;
    private static final int MIN_OFFER_PARTS = 8;
    private static final int SALE_FIELDS = 5;

    enum SaleNote {
        WAR_FUNDING("wf", NoteGiving.WAR_FUNDING, false, "War Funding", "reroll your misses now"),
        TEKKLAR_LEGION(
                "tk", NoteGiving.TEKKLAR_LEGION, true, "Tekklar Legion", "+1 to each of your ground combat rolls");

        final String code;
        final String alias;
        final boolean ground;
        final String title;
        final String effect;

        SaleNote(String code, String alias, boolean ground, String title, String effect) {
            this.code = code;
            this.alias = alias;
            this.ground = ground;
            this.title = title;
            this.effect = effect;
        }

        static Optional<SaleNote> ofCode(String code) {
            return Arrays.stream(values())
                    .filter(note -> note.code.equals(code))
                    .findFirst();
        }

        boolean usedAfterTheRoll() {
            return !ground;
        }

        boolean inWindow(int combatRound) {
            return usedAfterTheRoll() ? combatRound > 0 : combatRound == 0;
        }
    }

    record Offer(SaleNote note, String position, String holder, int gameRound, int round, String active, String buyer) {

        String suffix() {
            return String.join(
                    SEPARATOR,
                    note.code,
                    position,
                    holder,
                    String.valueOf(gameRound),
                    String.valueOf(round),
                    active,
                    buyer);
        }

        static Optional<Offer> parse(String handlerId) {
            String[] parts = handlerId.split(SEPARATOR);
            if (parts.length < MIN_OFFER_PARTS) return Optional.empty();
            int last = parts.length - 1;
            String gameRound = parts[last - 3];
            String round = parts[last - 2];
            Optional<SaleNote> note = SaleNote.ofCode(parts[1]);
            if (note.isEmpty() || !StringUtils.isNumeric(gameRound) || !StringUtils.isNumeric(round)) {
                return Optional.empty();
            }
            String holder = String.join(SEPARATOR, Arrays.copyOfRange(parts, 3, last - 3));
            return Optional.of(new Offer(
                    note.get(),
                    parts[2],
                    holder,
                    Integer.parseInt(gameRound),
                    Integer.parseInt(round),
                    parts[last - 1],
                    parts[last]));
        }
    }

    record Sale(String window, String seller, String buyer, Offer offer, long soldAt) {

        String encode() {
            return String.join(FIELD, window, seller, buyer, offer.suffix(), String.valueOf(soldAt));
        }

        static Optional<Sale> decode(String encoded) {
            String[] fields = StringUtils.splitPreserveAllTokens(encoded, FIELD);
            if (fields == null || fields.length != SALE_FIELDS || !StringUtils.isNumeric(fields[4])) {
                return Optional.empty();
            }
            return Offer.parse(BUY_PREFIX + fields[3])
                    .map(offer -> new Sale(fields[0], fields[1], fields[2], offer, Long.parseLong(fields[4])));
        }
    }

    public static Optional<AiDecision> offer(AiTurnContext context) {
        if (!AiExperiments.auditFixes(context.seat())) return Optional.empty();
        for (SaleNote note : SaleNote.values()) {
            if (!holdsOwn(context.seat(), note)) continue;
            for (AiPrompt prompt : combatPrompts(context)) {
                for (PromptButton roll : prompt.enabledButtons()) {
                    Optional<AiDecision> post = offerAt(context, prompt, roll, note);
                    if (post.isPresent()) return post;
                }
            }
        }
        return Optional.empty();
    }

    public static Optional<AiDecision> answer(AiTurnContext context) {
        List<AiPrompt> combat = combatPrompts(context);
        Optional<Match> buy = Prompts.owned(combat, context.faction(), id -> id.startsWith(BUY_PREFIX));
        Optional<Match> decline = Prompts.owned(combat, context.faction(), id -> id.startsWith(DECLINE_PREFIX));
        if (buy.isPresent()
                && context.alreadyPressed(buy.get().prompt(), buy.get().button())) return Optional.empty();
        Optional<Offer> offer = buy.flatMap(match -> Offer.parse(match.button().handlerId()));
        if (offer.isPresent() && AiExperiments.auditFixes(context.seat()) && wantsToBuy(context, offer.get())) {
            return Optional.of(buy.get()
                    .press("buy " + offer.get().note().title + " for " + PRICE + " trade good for this combat"));
        }
        return decline.filter(match -> !context.alreadyPressed(match.prompt(), match.button()))
                .map(match -> match.press("decline the promissory note on offer"));
    }

    public static Optional<AiDecision> holdRoll(AiTurnContext context) {
        Game game = context.game();
        for (AiPrompt prompt : combatPrompts(context)) {
            for (PromptButton button : prompt.enabledButtons()) {
                if (!button.handlerId().startsWith(BUY_PREFIX)) continue;
                Optional<Offer> offer = Offer.parse(button.handlerId());
                if (offer.isEmpty() || !sellerTriesFixes(game, offer.get())) continue;
                if (!inCombat(game, context.seat(), offer.get())) continue;
                long until = prompt.createdAtMillis() + PATIENCE_MILLIS;
                if (context.now() < until) {
                    return Optional.of(new AiDecision.Wait(until, "a promissory note offer is open"));
                }
            }
        }
        return holdForBoughtWarFunding(context);
    }

    public static void observe(AiTurnContext context) {
        Game game = context.game();
        String window = TradeRules.tradeWindow(game);
        for (SaleNote note : SaleNote.values()) {
            sale(game, note)
                    .filter(sale -> sale.window().equals(window))
                    .flatMap(sale -> partnerIn(game, context.faction(), sale))
                    .filter(partner -> !TradeRules.tradeWindowUsed(context, partner))
                    .ifPresent(partner -> TradeRules.useTradeWindow(context, partner));
        }
    }

    static void recordSale(Game game, Player seller, Player buyer, Offer offer, long now) {
        Sale sale = new Sale(TradeRules.tradeWindow(game), seller.getFaction(), buyer.getFaction(), offer, now);
        game.setStoredValue(SOLD_KEY + offer.note().code, sale.encode());
    }

    static boolean indifferent(Game game, Player seller, Tile tile, List<Player> fighters) {
        boolean ownPlanetThere = tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> seller.getPlanets().contains(planet.getName()));
        if (ownPlanetThere) return false;
        int nearWin = GameHorizon.goal(game) - NEAR_WIN_GAP;
        return fighters.stream().noneMatch(fighter -> fighter.getTotalVictoryPoints() >= nearWin);
    }

    static boolean helps(Game game, Player buyer, SaleNote note, String position, String holder) {
        OptionalDouble loss = CombatForecast.lossChance(game, buyer, position, holder);
        if (loss.isEmpty()) return false;
        double win = 1 - loss.getAsDouble();
        if (win < ExtraDie.HOPELESS || win >= ExtraDie.DECIDED_WIN) return false;
        if (note != SaleNote.TEKKLAR_LEGION) return true;
        Tile tile = game.getTileByPosition(position);
        UnitHolder planet = tile == null ? null : tile.getUnitHolders().get(holder);
        if (planet == null) return false;
        return opponentOf(game, buyer, tile, planet, note)
                .filter(opponent -> CombatNotes.tekklarHelps(game, buyer, planet, opponent))
                .isPresent();
    }

    static String buyId(Offer offer) {
        return ComponentIdEnvelope.ownedBy(offer.buyer()) + BUY_PREFIX + offer.suffix();
    }

    static String declineId(Offer offer) {
        return ComponentIdEnvelope.ownedBy(offer.buyer()) + DECLINE_PREFIX + offer.suffix();
    }

    static boolean stillOnOffer(Game game, Player seller, Player buyer, Offer offer) {
        Player active = game.getActivePlayer();
        Tile tile = game.getTileByPosition(offer.position());
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(offer.holder());
        if (holder == null || active == null || active != buyer) return false;
        if (game.getRound() != offer.gameRound() || !active.getFaction().equals(offer.active())) return false;
        if (!buyer.getFaction().equals(offer.buyer()) || !holdsOwn(seller, offer.note())) return false;
        if (CombatRules.tracker(game, offer.buyer(), offer.position(), offer.holder()) != offer.round()) return false;
        if (offer.note().usedAfterTheRoll() && !CombatNotes.hasMisses(game, buyer)) return false;
        List<Player> fighters = fighters(game, tile, holder, offer.note());
        return fighters.contains(buyer)
                && !fighters.contains(seller)
                && indifferent(game, seller, tile, fighters)
                && mayTransact(game, seller, buyer);
    }

    static boolean mayTransact(Game game, Player seller, Player buyer) {
        return game.getActivePlayer() == buyer && TradeRules.canTransact(game, seller, buyer);
    }

    static boolean holdsOwn(Player seller, SaleNote note) {
        return seller.ownsPromissoryNote(note.alias)
                && seller.getPromissoryNotes().containsKey(note.alias);
    }

    private static Optional<AiDecision> offerAt(
            AiTurnContext context, AiPrompt prompt, PromptButton roll, SaleNote note) {
        Game game = context.game();
        String[] parts = roll.handlerId().split(SEPARATOR);
        if (!roll.isUnowned()
                || !roll.handlerId().startsWith(ROLL_PREFIX)
                || parts.length != ROLL_PARTS
                || !parts[1].equals(game.getActiveSystem())
                || note.ground == BoardView.SPACE.equals(parts[2])) {
            return Optional.empty();
        }
        String position = parts[1];
        String holderName = parts[2];
        Tile tile = game.getTileByPosition(position);
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(holderName);
        String key = KEY + note.code + "|" + position + "|" + holderName + "|" + game.getRound();
        if (holder == null || context.memory().has(key)) return Optional.empty();
        List<Player> fighters = fighters(game, tile, holder, note);
        Player buyer = game.getActivePlayer();
        if (fighters.size() != 2 || fighters.contains(context.seat()) || !fighters.contains(buyer)) {
            return Optional.empty();
        }
        int round = CombatRules.tracker(game, fighters.get(0).getFaction(), position, holderName);
        if (round != CombatRules.tracker(game, fighters.get(1).getFaction(), position, holderName)) {
            return Optional.empty();
        }
        if (!note.inWindow(round) || !indifferent(game, context.seat(), tile, fighters)) return Optional.empty();
        if (!mayBuy(context, buyer, note, position, holderName)) return Optional.empty();
        Offer offer =
                new Offer(note, position, holderName, game.getRound(), round, buyer.getFaction(), buyer.getFaction());
        context.memory().put(key, String.valueOf(context.now()));
        return Optional.of(
                new AiDecision.Post(prompt.channelId(), offerText(context.seat(), buyer, note), offerButtons(offer)));
    }

    private static boolean mayBuy(AiTurnContext context, Player buyer, SaleNote note, String position, String holder) {
        Game game = context.game();
        if (buyer.isNeutral() || buyer.getTg() < PRICE) return false;
        if (!mayTransact(game, context.seat(), buyer) || TradeRules.tradeWindowUsed(context, buyer)) return false;
        if (note.usedAfterTheRoll() && !CombatNotes.hasMisses(game, buyer)) return false;
        return helps(game, buyer, note, position, holder);
    }

    private static boolean wantsToBuy(AiTurnContext context, Offer offer) {
        Game game = context.game();
        Player seat = context.seat();
        Player seller = game.getPNOwner(offer.note().alias);
        return seat.getTg() >= PRICE
                && seller != null
                && stillOnOffer(game, seller, seat, offer)
                && !TradeRules.tradeWindowUsed(context, seller)
                && helps(game, seat, offer.note(), offer.position(), offer.holder());
    }

    private static boolean sellerTriesFixes(Game game, Offer offer) {
        Player seller = game.getPNOwner(offer.note().alias);
        return seller != null && AiExperiments.auditFixes(seller);
    }

    private static Optional<AiDecision> holdForBoughtWarFunding(AiTurnContext context) {
        Game game = context.game();
        Optional<Sale> sale =
                sale(game, SaleNote.WAR_FUNDING).filter(found -> found.window().equals(TradeRules.tradeWindow(game)));
        if (sale.isEmpty()) return Optional.empty();
        Player buyer = game.getPlayerFromColorOrFaction(sale.get().buyer());
        long until = sale.get().soldAt() + PATIENCE_MILLIS;
        if (buyer == null
                || !AiExperiments.auditFixes(buyer)
                || context.now() >= until
                || !NoteHand.holdsForeign(buyer, SaleNote.WAR_FUNDING.alias)
                || !CombatNotes.hasMisses(game, buyer)
                || !inCombat(game, context.seat(), sale.get().offer())) {
            return Optional.empty();
        }
        return Optional.of(new AiDecision.Wait(until, "the War Funding just sold is not played yet"));
    }

    private static Optional<Player> partnerIn(Game game, String faction, Sale sale) {
        String partner = null;
        if (faction.equals(sale.seller())) partner = sale.buyer();
        if (faction.equals(sale.buyer())) partner = sale.seller();
        return Optional.ofNullable(partner).map(game::getPlayerFromColorOrFaction);
    }

    private static Optional<Sale> sale(Game game, SaleNote note) {
        return Sale.decode(game.getStoredValue(SOLD_KEY + note.code));
    }

    private static boolean inCombat(Game game, Player seat, Offer offer) {
        Tile tile = game.getTileByPosition(offer.position());
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(offer.holder());
        return holder != null
                && game.getRound() == offer.gameRound()
                && present(seat, tile, holder, offer.note())
                && CombatRules.tracker(game, seat.getFaction(), offer.position(), offer.holder()) == offer.round();
    }

    private static Optional<Player> opponentOf(Game game, Player buyer, Tile tile, UnitHolder holder, SaleNote note) {
        return fighters(game, tile, holder, note).stream()
                .filter(fighter -> fighter != buyer)
                .findFirst();
    }

    private static List<Player> fighters(Game game, Tile tile, UnitHolder holder, SaleNote note) {
        return game.getPlayers().values().stream()
                .filter(player -> player.getColor() != null && present(player, tile, holder, note))
                .toList();
    }

    private static boolean present(Player player, Tile tile, UnitHolder holder, SaleNote note) {
        return note.ground ? BoardView.groundForces(holder, player) > 0 : BoardView.hasOwnShips(player, tile);
    }

    private static String offerText(Player seller, Player buyer, SaleNote note) {
        return buyer.getRepresentationUnfogged() + " " + seller.getFactionEmojiOrColor() + " offers " + note.title
                + " for " + PRICE + " trade good, for this combat only: " + note.effect + ", then it goes back to "
                + seller.getFactionEmojiOrColor() + ".";
    }

    private static List<Button> offerButtons(Offer offer) {
        return List.of(
                Buttons.green(buyId(offer), "Buy for 1 TG (" + offer.buyer() + ")"),
                Buttons.gray(declineId(offer), "No thanks (" + offer.buyer() + ")"));
    }

    private static List<AiPrompt> combatPrompts(AiTurnContext context) {
        return Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.source() == PromptSource.COMBAT_THREAD)
                .toList();
    }
}
