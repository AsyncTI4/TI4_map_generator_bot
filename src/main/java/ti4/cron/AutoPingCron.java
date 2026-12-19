package ti4.cron;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.discord.interactions.buttons.Buttons;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.AgendaHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.metadata.AutoPingMetadataManager;
import ti4.model.metadata.AutoPingMetadataManager.AutoPing;
import ti4.service.button.ReactionService;
import ti4.service.fow.GMService;
import ti4.service.leader.HeroCardTracker;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.megagame.MegagameStrategyPhaseService;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.deploy.ActiveLeaseService;

@UtilityClass
public class AutoPingCron {

    private static final long ONE_HOUR_IN_MILLISECONDS = Duration.ofHours(1).toMillis();
    private static final long TEN_MINUTES_IN_MILLISECONDS =
            Duration.ofMinutes(10).toMillis();
    private static final long REPLACEMENT_REMINDER_AFTER_HOURS = 120;
    private static final int DEFAULT_NUMBER_OF_HOURS_BETWEEN_PINGS = 8;
    private static final int PING_NUMBER_TO_GIVE_UP_ON = 50;

    public static void register() {
        CronManager.schedulePeriodically(AutoPingCron.class, AutoPingCron::autoPingGames, 5, 10, TimeUnit.MINUTES);
    }

    private static void autoPingGames() {
        if (!ActiveLeaseService.shouldCurrentProcessRunScheduledWork()) return;
        BotLogger.logCron("Running AutoPingCron.");

        removeEndedGamesFromAutoPingMetadata();

        Map<String, AutoPing> autoPingsByGameName = AutoPingMetadataManager.getAllAutoPings();
        List<ManagedGame> gamesToCheck = GameManager.getManagedGames().stream()
                .filter(managedGame -> isDueForAutoPingCheck(managedGame, autoPingsByGameName.keySet()))
                .toList();
        Map<String, UserSettings> activePlayerSettings = UserSettingsManager.getAll(gamesToCheck.stream()
                .map(ManagedGame::getActivePlayerId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        for (ManagedGame managedGame : gamesToCheck) {
            Game game = managedGame.getGame();
            if (game == null) continue;
            autoPingGame(game, autoPingsByGameName.get(game.getName()), activePlayerSettings);
        }

        BotLogger.logCron("Finished AutoPingCron.");
    }

    static boolean isDueForAutoPingCheck(ManagedGame managedGame, Set<String> gamesWithAutoPing) {
        return !managedGame.isHasEnded()
                && managedGame.isAutoPingEnabled()
                && !managedGame.isTemporaryPingDisable()
                && gamesWithAutoPing.contains(managedGame.getName());
    }

    private static void removeEndedGamesFromAutoPingMetadata() {
        List<String> endedGames = GameManager.getManagedGames().stream()
                .filter(ManagedGame::isHasEnded)
                .map(ManagedGame::getName)
                .toList();
        AutoPingMetadataManager.remove(endedGames);
    }

    private static void autoPingGame(
            Game game, AutoPing latestAutoPing, Map<String, UserSettings> activePlayerSettings) {
        try {
            long now = System.currentTimeMillis();
            int hours = game.getAutoPingSpacer() > 0 ? game.getAutoPingSpacer() : DEFAULT_NUMBER_OF_HOURS_BETWEEN_PINGS;
            long cutoff = now - Duration.ofHours(hours).toMillis();
            if (HeroCardTracker.hasDueReminder(game, cutoff)) {
                ConsumeGameUtility.consumeGames(
                        List.of(game.getName()),
                        current -> {
                            if (HeroCardTracker.remind(current, cutoff, now))
                                GameManager.save(current, "Hero card reminders");
                        },
                        ExecutionLockType.WRITE);
            }
            handleAutoPing(game, latestAutoPing, activePlayerSettings);
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "AutoPing failed for game: " + game.getName(), e);
        }
    }

    private static void handleAutoPing(
            Game game, AutoPing latestAutoPing, Map<String, UserSettings> activePlayerSettings) {
        if (latestAutoPing == null) {
            return;
        }

        long milliSinceLastPing = System.currentTimeMillis() - latestAutoPing.lastPingTimeEpochMilliseconds();
        if ("agendawaiting".equalsIgnoreCase(game.getPhaseOfGame())) {
            agendaPhasePing(game, milliSinceLastPing);
            return;
        }
        if ("statusScoring".equalsIgnoreCase(game.getPhaseOfGame())) {
            scoringPhasePing(game, milliSinceLastPing);
            return;
        }
        if ("statusHomework".equalsIgnoreCase(game.getPhaseOfGame())) {
            statusHomeworkPing(game, milliSinceLastPing);
            return;
        }
        if ("strategy".equalsIgnoreCase(game.getPhaseOfGame()) && MegagameGroupService.isActive(game)) {
            groupPickersPing(game, latestAutoPing, milliSinceLastPing);
            return;
        }

        Player player = game.getActivePlayer();
        if (player == null || player.isAFK()) {
            return;
        }

        int spacer = getPingIntervalInHours(game, settingsFor(player, activePlayerSettings));
        if (spacer == 0) {
            return;
        }

        int pingNumber = latestAutoPing.pingCount() + 1;
        if (pingNumber > PING_NUMBER_TO_GIVE_UP_ON) {
            return;
        }

        boolean quickPing = latestAutoPing.quickPing();
        if (!hoursHavePassed(milliSinceLastPing, spacer) && !(quickPing && tenMinutesHavePassed(milliSinceLastPing))) {
            return;
        }

        pingPlayer(game, player, pingNumber, milliSinceLastPing, quickPing);
        AutoPingMetadataManager.addPing(game.getName());

        String playersInCombat = game.getStoredValue("factionsInCombat");
        if (!playersInCombat.isBlank() && playersInCombat.contains(player.getFaction())) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 != player && playersInCombat.contains(p2.getFaction())) {
                    MessageHelper.sendMessageToCorrectChannel(p2, CronMessages.combatReminder(p2));
                }
            }
        }

        sendReplacementReminder(game, spacer, pingNumber);
    }

    private static boolean hoursHavePassed(long milliSinceLastPing, int numberOfHours) {
        return milliSinceLastPing >= ONE_HOUR_IN_MILLISECONDS * numberOfHours;
    }

    private static boolean tenMinutesHavePassed(long milliSinceLastPing) {
        return milliSinceLastPing >= TEN_MINUTES_IN_MILLISECONDS;
    }

    private static void pingPlayer(
            Game game, Player player, int pingNumber, long milliSinceLastPing, boolean quickPing) {
        pingPlayer(game, player, pingNumber, milliSinceLastPing, quickPing, true);
    }

    private static void pingPlayer(
            Game game,
            Player player,
            int pingNumber,
            long milliSinceLastPing,
            boolean quickPing,
            boolean offerPingDisable) {
        if (pingNumber == PING_NUMBER_TO_GIVE_UP_ON) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), CronMessages.gaveUp(), game);
            return;
        }
        Msg pingMessage = getPingMessage(player, milliSinceLastPing, pingNumber, quickPing);
        if (game.isFowMode()) {
            MessageHelper.sendPrivateMessageToPlayer(player, game, pingMessage);
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), CronMessages.fogPinged(pingNumber), game);
            if (pingNumber == 2 && FoWHelper.isFogQol01(game) && player.getPrivateChannel() != null) {
                offerTemporaryPingDisable(player, player.getPrivateChannel());
            }
            return;
        }
        MessageChannel gameChannel = player.getCorrectChannel();
        if (gameChannel == null) {
            return;
        }
        MessageHelper.sendMessageToChannel(gameChannel, pingMessage, Lang.forCorrectChannel(player), game);
        if (pingNumber == 2 && offerPingDisable) {
            offerTemporaryPingDisable(player, gameChannel);
        }
    }

    private static void offerTemporaryPingDisable(Player player, MessageChannel channel) {
        SupportedLanguage lang = Lang.forCorrectChannel(player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("temporaryPingDisable", CronMessages.disablePingButton(), lang));
        buttons.add(Buttons.gray("deleteButtons", CronMessages.deleteTheseButtons(), lang));
        MessageHelper.sendMessageToChannelWithButtons(
                channel, CronMessages.disablePingOffer(player), lang, player.getGame(), buttons);
    }

    private static Msg getPingMessage(Player player, long milliSinceLastPing, int pingNumber, boolean quickPing) {
        if (quickPing && tenMinutesHavePassed(milliSinceLastPing)) {
            return CronMessages.quickNudge(player);
        }
        return CronMessages.turnPing(player, pingNumber);
    }

    private static void sendReplacementReminder(Game game, int hoursBetweenPings, int pingNumber) {
        long hoursPassed = (long) hoursBetweenPings * pingNumber;
        boolean shouldSendReminder = hoursPassed >= REPLACEMENT_REMINDER_AFTER_HOURS
                && ((long) hoursBetweenPings * (pingNumber - 1)) < REPLACEMENT_REMINDER_AFTER_HOURS;
        if (!shouldSendReminder) return;
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(), CronMessages.replacementReminder(game.getPing()), game);
    }

    private static void agendaPhasePing(Game game, long milliSinceLastPing) {
        if (milliSinceLastPing > (ONE_HOUR_IN_MILLISECONDS / 3 * game.getAutoPingSpacer())) {
            pingMissingAgendaPlayers(game);
            AutoPingMetadataManager.addPing(game.getName());
        }
    }

    private static void scoringPhasePing(Game game, long milliSinceLastPing) {
        if (milliSinceLastPing > (ONE_HOUR_IN_MILLISECONDS / 2 * game.getAutoPingSpacer())) {
            StringBuilder poMsg = new StringBuilder();
            StringBuilder soMsg = new StringBuilder();
            for (Player player : game.getActionPhaseTurnOrder()) {
                String po = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "PO");
                String so = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "SO");
                if (po.isEmpty()) {
                    if (game.isFowMode()) {
                        MessageHelper.sendMessageToCorrectChannel(player, CronMessages.scorePublicReminder(player));
                    }
                    poMsg.append(player.getRepresentation()).append(", ");
                }
                if (so.isEmpty()) {
                    if (game.isFowMode()) {
                        MessageHelper.sendMessageToCorrectChannel(player, CronMessages.scoreSecretReminder(player));
                    }
                    soMsg.append(player.getRepresentation()).append(", ");
                }
            }
            if (!game.isFowMode() && !poMsg.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(), CronMessages.scorePublicGroupReminder(poMsg.toString()), game);
            }
            if (!game.isFowMode() && !soMsg.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(), CronMessages.scoreSecretGroupReminder(soMsg.toString()), game);
            }
            AutoPingMetadataManager.addPing(game.getName());
        }
    }

    private static void statusHomeworkPing(Game game, long milliSinceLastPing) {
        if (milliSinceLastPing > (ONE_HOUR_IN_MILLISECONDS / 2 * game.getAutoPingSpacer())) {

            StringBuilder msg = new StringBuilder();
            List<String> fogPlayersNotReady = new ArrayList<>();
            for (Player player : game.getRealPlayers()) {
                if (game.isFowMode()) {
                    pingFogPlayerForStatusHomework(game, player);
                    if (!ReactionService.isFowStatusDone(game, player)) {
                        fogPlayersNotReady.add(player.getRepresentationNoPing());
                    }
                } else if (game.getStoredValue(
                                "statusHomeworkReactionFor" + player.getFaction() + "Round" + game.getRound())
                        .isEmpty()) {
                    msg.append(player.getRepresentation()).append(", ");
                }
            }
            if (!msg.isEmpty()) {
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(), CronMessages.allocateTokensGroupReminder(msg.toString()), game);
            }
            if (FoWHelper.isFogQol01(game) && !fogPlayersNotReady.isEmpty()) {
                Msg waitingOn = CronMessages.homeworkWaitingOn(String.join(", ", fogPlayersNotReady));
                GMService.sendMessageToGMRoom(game, waitingOn.build(game));
            }
            AutoPingMetadataManager.addPing(game.getName());
        }
    }

    private static void pingFogPlayerForStatusHomework(Game game, Player player) {
        if (!ReactionService.isFowStatusDone(game, player)) {
            MessageHelper.sendMessageToCorrectChannel(
                    player, CronMessages.readyForNextPhaseReminder(player, game.isCustodiansScored()));
        }
        if (!game.getCurrentACDrawStatusInfo().contains(player.getFaction())) {
            MessageHelper.sendMessageToCorrectChannel(player, CronMessages.drawActionCardsReminder(player));
        }
    }

    private static void groupPickersPing(Game game, AutoPing latestAutoPing, long milliSinceLastPing) {
        int pingNumber = latestAutoPing.pingCount() + 1;
        if (pingNumber > PING_NUMBER_TO_GIVE_UP_ON) {
            return;
        }
        List<Player> pickers = MegagameStrategyPhaseService.currentPickers(game).stream()
                .filter(picker -> !picker.isAFK())
                .toList();
        int spacer = game.getAutoPingSpacer() > 0 ? game.getAutoPingSpacer() : DEFAULT_NUMBER_OF_HOURS_BETWEEN_PINGS;
        if (pickers.isEmpty() || !hoursHavePassed(milliSinceLastPing, spacer)) {
            return;
        }
        if (pingNumber == PING_NUMBER_TO_GIVE_UP_ON) {
            pingPlayer(game, pickers.getFirst(), pingNumber, milliSinceLastPing, false, false);
        } else {
            pickers.forEach(picker -> pingPlayer(game, picker, pingNumber, milliSinceLastPing, false, false));
        }
        AutoPingMetadataManager.addPing(game.getName());
    }

    private static UserSettings settingsFor(Player player, Map<String, UserSettings> activePlayerSettings) {
        UserSettings preloaded = activePlayerSettings.get(player.getUserID());
        return preloaded != null ? preloaded : UserSettingsManager.get(player.getUserID());
    }

    private static int getPingIntervalInHours(Game game, UserSettings activePlayerSettings) {
        int personalPingInterval = activePlayerSettings.getPersonalPingInterval();
        int gamePingInterval = game.getAutoPingSpacer();
        int pingIntervalInHours = DEFAULT_NUMBER_OF_HOURS_BETWEEN_PINGS;
        if (personalPingInterval > 0 && gamePingInterval > 0) {
            pingIntervalInHours = Math.min(personalPingInterval, gamePingInterval);
        } else if (personalPingInterval > 0) {
            pingIntervalInHours = personalPingInterval;
        } else if (gamePingInterval > 0) {
            pingIntervalInHours = gamePingInterval;
        }
        return pingIntervalInHours;
    }

    public static void pingMissingAgendaPlayers(Game game) {
        if (game.getStoredValue("queuedAgendasMode").isEmpty()) {
            return;
        }
        for (Player p2 : game.getRealPlayers()) {
            if (p2.isAFK()) continue;
            SupportedLanguage lang = Lang.of(p2);

            if (!game.getStoredValue("queuedWhens").contains(p2.getFaction())
                    && !game.getStoredValue("declinedWhens").contains(p2.getFaction())) {
                List<Button> buttons = new ArrayList<>();

                buttons.add(Buttons.gray("queueAWhen", CronMessages.playWhenButton(), lang));
                buttons.add(Buttons.passOnWhens(lang));
                MessageHelper.sendMessageToChannelWithButtons(
                        p2.getCardsInfoThread(), CronMessages.whensReminder(p2), lang, game, buttons);
                continue;
            }
            if (!game.getStoredValue("queuedAfters").contains(p2.getFaction())
                    && !game.getStoredValue("declinedAfters").contains(p2.getFaction())
                    && !game.getStoredValue("queuedWhens").contains(p2.getFaction())) {
                List<Button> buttons = new ArrayList<>();

                buttons.add(Buttons.gray("queueAnAfter", CronMessages.playAfterButton(), lang));
                buttons.add(Buttons.passOnAfters(lang));
                MessageHelper.sendMessageToChannelWithButtons(
                        p2.getCardsInfoThread(), CronMessages.aftersReminder(p2), lang, game, buttons);
            }
            if (game.isHiddenAgendaMode() || game.isOmegaPhaseMode()) {
                if (AgendaHelper.getPlayersWhoNeedToPreVoted(game).contains(p2)) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.preVote(lang));
                    buttons.add(Buttons.preAbstain(lang));
                    buttons.add(Buttons.dontDoAnything(lang));
                    MessageHelper.sendMessageToChannelWithButtons(
                            p2.getCardsInfoThread(), CronMessages.voteReminder(p2), lang, game, buttons);
                }
            }
        }
    }
}
