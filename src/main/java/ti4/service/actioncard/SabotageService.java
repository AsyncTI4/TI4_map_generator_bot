package ti4.service.actioncard;

import java.util.Calendar;
import java.util.Set;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageReaction;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.service.button.ReactionService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.fow.GMService;
import ti4.service.unit.CheckUnitContainmentService;

@UtilityClass
public class SabotageService {

    private static final String WAR_MACHINE_TITLE = "War Machine";
    private static final String WAR_MACHINE_SPENT = "warmachine";
    private static final String DISABLE_TITLE = "Disable";
    private static final String FLANK_SPEED_TITLE = "Flank Speed";
    private static final String FLANK_SPEED_BOOST = "flankspeedBoost";
    private static final String LOST_STAR_CHART_TITLE = "Lost Star Chart";
    private static final String LOST_STAR_CHART_PLAYED = "lostStarChart";
    private static final String NAV_SUITE_TITLE = "Nav Suite";
    private static final String NAV_SUITE_PLAYED = "navSuite";
    private static final String SILENCE_OF_SPACE_TITLE = "In The Silence Of Space";
    private static final String SILENCE_OF_SPACE_PLAYED = "silenceOfSpace";
    private static final String CANCELED_WINDOWS = "canceledActionCardWindows";
    private static final String CANCELED_WINDOW_SEPARATOR = "_";
    private static final Set<String> ALL_SABOTAGE_CARD_ALIASES = Set.of(
            "sabo1",
            "sabo2",
            "sabo3",
            "sabo4",
            "sabotage_ds",
            "sabotage1_acd2",
            "sabotage2_acd2",
            "sabotage3_acd2",
            "sabotage4_acd2",
            "tf-shatter1",
            "tf-shatter2");

    public static boolean couldFeasiblySabotage(Player player, Game game) {
        if (player.isNpc()) return false;

        if (couldUseInstinctTraining(player) || couldUseWatcherMech(player, game) || couldUseTriune(player, game)) {
            return true;
        }

        if (!ActionCardHelper.canPlayActionCards(player)) return false;

        if (isAffectedByTransparasteel(player, game)) return false;

        if (playerHasSabotage(player)) return true;

        return !allSabotagesAreDiscarded(game, player);
    }

    private static boolean isAffectedByTransparasteel(Player player, Game game) {
        if (!player.isPassed() || game.getActivePlayer() == null) return false;

        return game.getActivePlayer().hasTech("tp") || game.getActivePlayer().hasTech("tf-crafty");
    }

    public static boolean couldUseInstinctTraining(Player player) {
        return player.hasTechReady("it") && (player.getStrategicCC() > 0 || player.hasRelicReady("emelpar"));
    }

    public static boolean couldUseWatcherMech(Player player, Game game) {
        return player.hasUnit("empyrean_mech")
                && !CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, Units.UnitType.Mech)
                        .isEmpty();
    }

    private static boolean couldUseTriune(Player player, Game game) {
        return player.hasUnit("tf-triune")
                && !CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, Units.UnitType.Fighter)
                        .isEmpty();
    }

    public static boolean canSabotage(Player player, Game game) {
        if (couldUseInstinctTraining(player) || couldUseWatcherMech(player, game) || couldUseTriune(player, game)) {
            return true;
        }

        boolean bigAcDeckGame =
                (game.getActionCardDeckSize() + game.getDiscardActionCards().size()) > 180;
        return bigAcDeckGame || playerHasSabotage(player);
    }

    private static boolean playerHasSabotage(Player player) {
        return player.getPlayableActionCards().stream().anyMatch(ALL_SABOTAGE_CARD_ALIASES::contains);
    }

    public static boolean isSaboAllowed(Game game, Player player) {
        if (allSabotagesAreDiscarded(game, player)) return false;

        if (game.playerHasLeaderUnlockedOrAlliance(player, "bastioncommander")) {
            GMService.logPlayerActivity(game, player, "Sabotage not allowed due to Nip and Tuck.", null, true);
            if (!game.isFowMode()) {
                return false;
            }
        }
        if (player.hasTech("tf-biosyntheticsynergy")) {
            GMService.logPlayerActivity(game, player, "Sabotage not allowed due to Bio-Synthetic Synergy.", null, true);
            if (!game.isFowMode()) {
                return false;
            }
        }
        if ((player.hasTech("tp") || player.hasTech("tf-crafty"))
                && game.getActivePlayerID() != null
                && game.getActivePlayerID().equalsIgnoreCase(player.getUserID())) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                if (!p2.isPassed()) {
                    return true;
                }
            }
            GMService.logPlayerActivity(
                    game,
                    player,
                    "Sabotage not allowed: Transparasteel Plating or Crafty, and all other players have passed.",
                    null,
                    true);
            return game.isFowMode();
        }
        return true;
    }

    public static String noSaboReason(Game game, Player player, SupportedLanguage lang) {
        if (allSabotagesAreDiscarded(game, player)) {
            return text(
                    Msg.of("ac.sabotage.allDiscarded")
                            .with("cancel", game.isTwilightsFallMode() ? "shatter" : "sabotage"),
                    lang,
                    game);
        }

        String playerName = FoWHelper.actorOrAnon(game, player, "Player");
        if (game.playerHasLeaderUnlockedOrAlliance(player, "bastioncommander")) {
            LeaderModel nipAndTuck = Mapper.getLeader("bastioncommander");
            return text(
                    withPlayerOrFog(Msg.of("ac.sabotage.noSabo.nipAndTuck"), game, player)
                            .with("commander", Arg.raw(nipAndTuck.getNameRepresentation())),
                    lang,
                    game);
        }
        if (player.hasTech("tf-biosyntheticsynergy")) {
            return text(withPlayerOrFog(Msg.of("ac.sabotage.noSabo.bioSyntheticSynergy"), game, player), lang, game);
        }
        if (player.hasTech("tp")
                && game.getActivePlayerID() != null
                && game.getActivePlayerID().equalsIgnoreCase(player.getUserID())) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) continue;
                if (!p2.isPassed()) return null;
            }
            return text(
                    withPlayerOrFog(Msg.of("ac.sabotage.noSabo.transparasteel"), game, player)
                            .with("emoji", Arg.raw(String.valueOf(FactionEmojis.Yssaril))),
                    lang,
                    game);
        }
        if (player.hasTech("tf-crafty")
                && game.getActivePlayerID() != null
                && game.getActivePlayerID().equalsIgnoreCase(player.getUserID())) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) continue;
                if (!p2.isPassed()) return null;
            }
            return text(
                    withPlayerOrFog(Msg.of("ac.sabotage.noSabo.crafty"), game, player)
                            .with("emoji", Arg.raw(String.valueOf(FactionEmojis.Yssaril))),
                    lang,
                    game);
        }
        if (player.hasTech("baarvag")) {
            return playerName + " has _Unyielding Will_ and, thus their action cards cannot be cancelled.";
        }
        return null;
    }

    private static Msg withPlayerOrFog(Msg msg, Game game, Player player) {
        return msg.with("fog", game.isFowMode() ? "yes" : "no")
                .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING));
    }

    private static String text(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    public static boolean wasWindowCanceled(Game game, String messageId) {
        return Set.of(game.getStoredValue(CANCELED_WINDOWS).split(CANCELED_WINDOW_SEPARATOR))
                .contains(messageId);
    }

    public static void rememberCanceledWindow(Game game, String messageId) {
        String canceled = game.getStoredValue(CANCELED_WINDOWS);
        game.setStoredValue(
                CANCELED_WINDOWS, canceled.isEmpty() ? messageId : canceled + CANCELED_WINDOW_SEPARATOR + messageId);
    }

    public static void undoEffectsOfCanceledCard(Game game, @Nullable Player cardPlayer, String title) {
        if (WAR_MACHINE_TITLE.equals(title) && cardPlayer != null) cardPlayer.removeSpentThing(WAR_MACHINE_SPENT);
        if (FLANK_SPEED_TITLE.equals(title)) game.removeStoredValue(FLANK_SPEED_BOOST);
        if (LOST_STAR_CHART_TITLE.equals(title)) game.removeStoredValue(LOST_STAR_CHART_PLAYED);
        if (NAV_SUITE_TITLE.equals(title)) game.removeStoredValue(NAV_SUITE_PLAYED);
        if (SILENCE_OF_SPACE_TITLE.equals(title)) game.removeStoredValue(SILENCE_OF_SPACE_PLAYED);
        if (DISABLE_TITLE.equals(title)) DisableService.clear(game);
    }

    public static boolean isShameixBaneCancellationBlocked(Player canceller, Player actionCardPlayer) {
        if (actionCardPlayer == null) return false;
        return actionCardPlayer.hasUnlockedBreakthrough("toldarbthonor")
                        && canceller.getTotalVictoryPoints() > actionCardPlayer.getTotalVictoryPoints()
                || actionCardPlayer.hasUnlockedBreakthrough("toldarbtdishonor")
                        && canceller.getTotalVictoryPoints() < actionCardPlayer.getTotalVictoryPoints();
    }

    private static boolean allSabotagesAreDiscarded(Game game, Player player) {
        return Mapper.getDeck(game.getAcDeckID()).getCardIDs().stream()
                .filter(ALL_SABOTAGE_CARD_ALIASES::contains)
                .allMatch(alias -> isActionCardNotPlayable(game, player, alias)
                        && game.getDiscardACStatus().get(alias) != ActionCardHelper.ACStatus.garbozia);
    }

    private static boolean isActionCardNotPlayable(Game game, Player player, String acAlias) {
        ActionCardHelper.ACStatus status = game.getDiscardACStatus().get(acAlias);
        if (status == ActionCardHelper.ACStatus.garbozia) {
            return !player.hasPlanet("garbozia");
        }
        // this first condition could go away if getDiscardACStatus starts correctly tracking discarded ACs
        return game.getDiscardActionCards().containsKey(acAlias) || status != null;
    }

    public static void startOfTurnSaboWindowReminders(Game game, Player player) {
        var gameMessages = GameMessageManager.getAll(game.getName(), GameMessageType.ACTION_CARD);
        for (GameMessage gameMessage : gameMessages) {
            if (ReactionService.checkForSpecificPlayerReact(gameMessage.messageId(), player, game)) continue;

            game.getMainGameChannel()
                    .retrieveMessageById(gameMessage.messageId())
                    .queue(mainMessage -> {
                        Emoji reactionEmoji = Helper.getPlayerReactionEmoji(game, player, gameMessage.messageId());
                        MessageReaction reaction = mainMessage.getReaction(reactionEmoji);
                        if (reaction == null) {
                            Calendar rightNow = Calendar.getInstance();
                            if (rightNow.get(Calendar.DAY_OF_YEAR)
                                                    - mainMessage
                                                            .getTimeCreated()
                                                            .getDayOfYear()
                                            > 2
                                    || rightNow.get(Calendar.DAY_OF_YEAR)
                                                    - mainMessage
                                                            .getTimeCreated()
                                                            .getDayOfYear()
                                            < -100) {
                                GameMessageManager.remove(game.getName(), gameMessage.messageId());
                            }
                        }
                    });
        }
    }
}
