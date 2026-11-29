package ti4.ai.promissory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import org.apache.commons.lang3.StringUtils;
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
    private static final String KEY = "noteSale|";
    private static final String ROLL_PREFIX = "combatRoll_";
    private static final String SEPARATOR = "_";
    private static final int ROLL_PARTS = 3;
    private static final int MIN_OFFER_PARTS = 6;

    enum SaleNote {
        WAR_FUNDING("wf", NoteGiving.WAR_FUNDING, false, "War Funding", "after you roll, reroll your misses"),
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

        boolean onlyForTheActivePlayer() {
            return !ground;
        }

        boolean onlyAtCombatStart() {
            return ground;
        }
    }

    record Offer(SaleNote note, String position, String holder, int round, String buyer) {

        String suffix() {
            return String.join(SEPARATOR, note.code, position, holder, String.valueOf(round), buyer);
        }

        static Optional<Offer> parse(String handlerId) {
            String[] parts = handlerId.split(SEPARATOR);
            if (parts.length < MIN_OFFER_PARTS) return Optional.empty();
            String round = parts[parts.length - 2];
            Optional<SaleNote> note = SaleNote.ofCode(parts[1]);
            if (note.isEmpty() || !StringUtils.isNumeric(round)) return Optional.empty();
            String holder = String.join(SEPARATOR, Arrays.copyOfRange(parts, 3, parts.length - 2));
            return Optional.of(
                    new Offer(note.get(), parts[2], holder, Integer.parseInt(round), parts[parts.length - 1]));
        }
    }

    public static Optional<AiDecision> offer(AiTurnContext context) {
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
        if (offer.isPresent() && wantsToBuy(context, offer.get())) {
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
                if (offer.isEmpty() || !inCombat(game, context.seat(), offer.get())) continue;
                long until = prompt.createdAtMillis() + PATIENCE_MILLIS;
                if (context.now() < until) {
                    return Optional.of(new AiDecision.Wait(until, "a promissory note offer is open"));
                }
            }
        }
        return Optional.empty();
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

    static boolean stillBeforeTheRoll(Game game, Offer offer) {
        return CombatRules.tracker(game, offer.buyer(), offer.position(), offer.holder()) == offer.round();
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
        if (fighters.size() != 2 || fighters.contains(context.seat())) return Optional.empty();
        int round = CombatRules.tracker(game, fighters.get(0).getFaction(), position, holderName);
        if (round != CombatRules.tracker(game, fighters.get(1).getFaction(), position, holderName)) {
            return Optional.empty();
        }
        if (note.onlyAtCombatStart() && round != 0) return Optional.empty();
        if (!indifferent(game, context.seat(), tile, fighters)) return Optional.empty();
        List<Offer> offers = fighters.stream()
                .filter(buyer -> mayBuy(game, buyer, note, position, holderName))
                .map(buyer -> new Offer(note, position, holderName, round, buyer.getFaction()))
                .toList();
        if (offers.isEmpty()) return Optional.empty();
        context.memory().put(key, String.valueOf(context.now()));
        return Optional.of(new AiDecision.Post(
                prompt.channelId(), offerText(game, context.seat(), note, offers), offerButtons(offers)));
    }

    private static boolean mayBuy(Game game, Player buyer, SaleNote note, String position, String holder) {
        if (buyer.isNeutral() || buyer.getTg() < PRICE) return false;
        if (note.onlyForTheActivePlayer() && game.getActivePlayer() != buyer) return false;
        return helps(game, buyer, note, position, holder);
    }

    private static boolean wantsToBuy(AiTurnContext context, Offer offer) {
        Game game = context.game();
        Player seat = context.seat();
        return seat.getTg() >= PRICE
                && seat.getFaction().equals(offer.buyer())
                && stillBeforeTheRoll(game, offer)
                && game.getRealPlayers().stream().anyMatch(seller -> holdsOwn(seller, offer.note()))
                && helps(game, seat, offer.note(), offer.position(), offer.holder());
    }

    private static boolean inCombat(Game game, Player seat, Offer offer) {
        Tile tile = game.getTileByPosition(offer.position());
        UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(offer.holder());
        return holder != null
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

    private static String offerText(Game game, Player seller, SaleNote note, List<Offer> offers) {
        String addressed = String.join(
                " ",
                offers.stream()
                        .map(offer -> game.getPlayerFromColorOrFaction(offer.buyer()))
                        .map(Player::getRepresentationUnfogged)
                        .toList());
        return addressed + " " + seller.getFactionEmojiOrColor() + " offers " + note.title + " for " + PRICE
                + " trade good, for this combat only: " + note.effect + ", then it goes back to "
                + seller.getFactionEmojiOrColor() + ". The first to buy gets it.";
    }

    private static List<Button> offerButtons(List<Offer> offers) {
        List<Button> buttons = new ArrayList<>();
        for (Offer offer : offers) {
            buttons.add(Buttons.green(buyId(offer), "Buy for 1 TG (" + offer.buyer() + ")"));
            buttons.add(Buttons.gray(declineId(offer), "No thanks (" + offer.buyer() + ")"));
        }
        return buttons;
    }

    private static List<AiPrompt> combatPrompts(AiTurnContext context) {
        return Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.source() == PromptSource.COMBAT_THREAD)
                .toList();
    }
}
