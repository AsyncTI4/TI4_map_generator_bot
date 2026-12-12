package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.kalora;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.StatusHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.service.emoji.FactionEmojis;
import ti4.spring.service.gameevent.GameSubEvent;

@UtilityClass
public class KaloraAbilityHandler {

    private static final String PRIMORDIAL = "primordial";
    private static final String SHARED_TREASURE = "bapnkalo";
    private static final String PUBLIC = "PUBLIC";

    public static boolean eusocialityRetreat(Player player, GenericInteractionCreateEvent event, Tile activeTile) {
        if (CommandCounterHelper.hasCC(event, player.getColor(), activeTile)) return false;
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getFactionEmoji()
                        + " did not place a command token in system they retreated to due to **Eusociality**.");
        return true;
    }

    public static void carapaceRegeneration(Player player, Tile destTile, GenericInteractionCreateEvent event) {
        String colorID = Mapper.getColorID(player.getColor());
        UnitHolder space = destTile.getSpaceUnitHolder();
        for (UnitType unitType : UnitType.values()) {
            if (unitType == UnitType.Mech) continue;
            int damaged = space.getDamagedUnitCount(unitType, colorID);
            if (damaged > 0) space.removeDamagedUnit(Units.getUnitKey(unitType, colorID), damaged);
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getFactionEmoji()
                        + " repaired all damaged ships that retreated due to **Carapace Regeneration**.");
    }

    /**
     * Call once for every player who scores a public objective. Outside the status phase (e.g. via Imperial) the
     * bot already gates whose turn is active, so click order and initiative order already agree and this resolves
     * immediately. During the status phase, every player's scoring buttons go out at once
     * ({@code StatusHelper#beginScoring}), so click order doesn't reflect real initiative order; those scores are
     * resolved once for the whole round by {@code resolveStatusPhaseScoring}.
     */
    public static void onPublicObjectiveScored(Game game, Player player, String objectiveId) {
        if (StatusHelper.isStatusScoring(game) || Mapper.getPublicObjective(objectiveId) == null) return;
        Player owner = game.getPNOwner(SHARED_TREASURE);
        Player holder = findSharedTreasureHolder(game, owner);
        KaloraCard card = firstToScoreCard(player, holder);
        if (card == null) return;
        Player partner = partnerOf(player, owner, holder);
        boolean isFirst = isFirstIgnoringPair(game, objectiveId, player, partner);
        grantFirstToScoreBonus(player, game, objectiveId, isFirst, card);
    }

    public static void firstToScoreMessage(Game game) {
        Player holder = findSharedTreasureHolder(game, game.getPNOwner(SHARED_TREASURE));
        for (Player player : game.getRealPlayers()) {
            KaloraCard card = firstToScoreCard(player, holder);
            if (card != null) {
                firstToScoreMessage(player, card);
            }
        }
    }

    private static void firstToScoreMessage(Player player, KaloraCard card) {
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + ", " + card.display + " resolves during status cleanup: if you"
                        + " are first by initiative to score a public objective this status phase, you will gain your"
                        + " trade goods then.");
    }

    /**
     * Resolves every public objective scored during this round's status-phase scoring, once scoring for the round
     * is over (called from {@code StatusHelper#commitStatusScoringEvent}) so every scorer is known before deciding
     * who was actually first by initiative.
     */
    public static void resolveStatusPhaseScoring(Game game, List<GameSubEvent> scoredThisStatusPhase) {
        Player owner = game.getPNOwner(SHARED_TREASURE);
        Player holder = findSharedTreasureHolder(game, owner);
        scorersThisStatusPhase(game, scoredThisStatusPhase).forEach((objectiveId, scoredThisPhase) -> {
            List<String> currentScorers = game.getScoredPublicObjectives().getOrDefault(objectiveId, List.of());
            List<Player> scorers = currentScorers.stream()
                    .map(game::getPlayer)
                    .filter(Objects::nonNull)
                    .toList();
            for (Player scorer : scorers) {
                if (!scoredThisPhase.contains(scorer.getUserID())) continue;
                KaloraCard card = firstToScoreCard(scorer, holder);
                if (card == null) continue;
                Player partner = partnerOf(scorer, owner, holder);
                if (!onlyPairScoredEarlier(currentScorers, scoredThisPhase, scorer, partner)) continue;
                boolean isFirst = isFirstByInitiative(scorer, partner, scorers);
                grantFirstToScoreBonus(scorer, game, objectiveId, isFirst, card);
            }
        });
    }

    private static boolean onlyPairScoredEarlier(
            List<String> currentScorers, Set<String> scoredThisPhase, Player self, Player partner) {
        String partnerUserId = partner == null ? null : partner.getUserID();
        return currentScorers.stream()
                .filter(userId -> !scoredThisPhase.contains(userId))
                .allMatch(userId -> userId.equals(self.getUserID()) || userId.equals(partnerUserId));
    }

    private static Map<String, Set<String>> scorersThisStatusPhase(Game game, List<GameSubEvent> events) {
        Map<String, Set<String>> userIdsByObjective = new LinkedHashMap<>();
        for (GameSubEvent event : events) {
            if (!(event instanceof GameSubEvent.ObjectiveScored scored) || !PUBLIC.equals(scored.category())) continue;
            if (Mapper.getPublicObjective(scored.objectiveId()) == null) continue;
            Player scorer = game.getPlayerFromColorOrFaction(scored.faction());
            if (scorer == null) continue;
            userIdsByObjective
                    .computeIfAbsent(scored.objectiveId(), id -> new HashSet<>())
                    .add(scorer.getUserID());
        }
        return userIdsByObjective;
    }

    private static boolean isFirstByInitiative(Player scorer, Player partner, List<Player> scorers) {
        int lowestOtherInitiative = scorers.stream()
                .filter(p -> !p.equals(scorer) && !p.equals(partner))
                .mapToInt(Player::getInitiative)
                .min()
                .orElse(Integer.MAX_VALUE);
        return scorer.getInitiative() <= lowestOtherInitiative;
    }

    private static KaloraCard firstToScoreCard(Player player, Player sharedTreasureHolder) {
        if (player.hasAbility(PRIMORDIAL)) return KaloraCard.PRIMORDIAL;
        if (player.equals(sharedTreasureHolder)) return KaloraCard.SHARED_TREASURE;
        return null;
    }

    private static Player partnerOf(Player player, Player sharedTreasureOwner, Player sharedTreasureHolder) {
        if (sharedTreasureOwner == null || sharedTreasureHolder == null) return null;
        if (player.equals(sharedTreasureOwner)) return sharedTreasureHolder;
        if (player.equals(sharedTreasureHolder)) return sharedTreasureOwner;
        return null;
    }

    private static Player findSharedTreasureHolder(Game game, Player sharedTreasureOwner) {
        for (Player p : game.getRealPlayers()) {
            if (!p.equals(sharedTreasureOwner)
                    && p.getPromissoryNotesInPlayArea().contains(SHARED_TREASURE)) {
                return p;
            }
        }
        return null;
    }

    /** Whether {@code self} is first to score {@code objectiveId}, ignoring any scoring by {@code partner}. */
    private static boolean isFirstIgnoringPair(Game game, String objectiveId, Player self, Player partner) {
        List<String> scorers = game.getScoredPublicObjectives().getOrDefault(objectiveId, List.of());
        String partnerUserId = partner == null ? null : partner.getUserID();
        return scorers.stream().allMatch(uid -> uid.equals(self.getUserID()) || uid.equals(partnerUserId));
    }

    private enum KaloraCard {
        PRIMORDIAL("**Primordial**", ""),
        SHARED_TREASURE(
                FactionEmojis.kalora + " **Shared Treasure**", " (the card owner's score doesn't count against you)");

        final String display;
        final String extraContext;

        KaloraCard(String display, String extraContext) {
            this.display = display;
            this.extraContext = extraContext;
        }
    }

    private static void grantFirstToScoreBonus(
            Player player, Game game, String objectiveId, boolean isFirst, KaloraCard card) {
        if (!isFirst) return;
        PublicObjectiveModel objective = Mapper.getPublicObjective(objectiveId);
        String poName = objective == null ? objectiveId : objective.getName();
        int tgAmount = game.getRealPlayers().size() - 1;
        int before = player.getTg();
        player.setTg(before + tgAmount);
        MessageChannel channel = game.isFowMode() ? player.getCorrectChannel() : game.getMainGameChannel();
        MessageHelper.sendMessageToChannel(
                channel,
                player.getRepresentation() + " gained " + tgAmount + " trade good"
                        + (tgAmount == 1 ? "" : "s") + " (" + before + " -> " + player.getTg() + ") for being first to"
                        + " score _" + poName + "_" + card.extraContext + " via " + card.display
                        + ". This is optional but was done automatically.");
    }

    public static void chitinShielding(Player player, Player opponent, Game game) {
        Button resolve = Buttons.green(
                player.factionButtonChecker() + "kaloraChitinShielding_"
                        + FoWHelper.factionOrColorForButtonId(opponent),
                "Resolve Chitin Shielding");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged()
                        + ", if you win this space combat, you may exhaust _Chitin Shielding_ to place 1 of "
                        + opponent.fogSafeEmoji() + "'s command tokens into the active system.",
                List.of(resolve));
    }

    @ButtonHandler("kaloraChitinShielding_")
    public static void resolveChitinShielding(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String opponentFaction = buttonID.replace("kaloraChitinShielding_", "");
        Player opponent = game.getPlayerFromColorOrFaction(opponentFaction);
        if (opponent == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    "Could not find that player. Please resolve _Chitin Shielding_ manually.");
            ButtonHelper.deleteMessage(event);
            return;
        }
        Tile activeTile = game.getTileByPosition(game.getActiveSystem());
        player.exhaustTech("bakalor");
        CommandCounterHelper.addCC(event, opponent, activeTile);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getFactionEmoji() + " exhausted _Chitin Shielding_ to place " + opponent.fogSafeEmoji()
                        + "'s command token in the active system.");
        if (game.isFowMode() && activeTile != null) {
            MessageHelper.sendMessageToChannel(
                    opponent.getCorrectChannel(),
                    opponent.getRepresentation() + ", 1 of your command tokens was placed in "
                            + activeTile.getRepresentationForButtons(game, opponent) + ".");
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }
}
