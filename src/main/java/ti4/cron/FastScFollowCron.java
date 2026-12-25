package ti4.cron;

import static java.util.function.Predicate.not;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.StrategyCardModel;
import ti4.service.button.ReactionService;
import ti4.service.fow.FowAutoDeclineService;
import ti4.service.strategycard.ImperialDrawQueue;
import ti4.service.strategycard.StrategyCardCompletionService;
import ti4.service.strategycard.StrategyCardMessageService;
import ti4.service.turn.StartTurnService;
import ti4.spring.service.deploy.ActiveLeaseService;

@UtilityClass
public class FastScFollowCron {

    private static final long ONE_HOUR_IN_MILLISECONDS = 60 * 60 * 1000;

    public static void register() {
        CronManager.schedulePeriodically(
                FastScFollowCron.class, FastScFollowCron::handleFastScFollow, 5, 10, TimeUnit.MINUTES);
    }

    private static void handleFastScFollow() {
        if (!ActiveLeaseService.shouldCurrentProcessRunScheduledWork()) return;
        BotLogger.logCron("Running FastScFollowCron");

        List<String> gameNames = GameManager.getManagedGames().stream()
                .filter(not(ManagedGame::isHasEnded))
                .filter(managedGame -> managedGame.isFastScFollowMode() || managedGame.isFogQol01())
                .map(ManagedGame::getName)
                .toList();
        ConsumeGameUtility.consumeGames(gameNames, FastScFollowCron::handleFastScFollow, ExecutionLockType.WRITE);

        BotLogger.logCron("Finished FastScFollowCron");
    }

    private static void handleFastScFollow(Game game) {
        List<Runnable> afterSave = new ArrayList<>();
        try {
            boolean changed = false;
            if (game.isFastSCFollowMode()) {
                changed = handleFastScFollowMode(game, afterSave::add);
            }
            changed |= FowAutoDeclineService.resolveDue(
                    game,
                    (declined, player) -> handleSecretObjectiveDrawOrder(declined, player, afterSave::add),
                    afterSave::add);
            if (changed) {
                GameManager.save(
                        game, "FastScFollowCron"); // TODO: This should be a property outside game, as it can be UNDO'd
            }
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "FastScFollowCron failed for game: " + game.getName(), e);
            return;
        }
        runAfterSave(game, afterSave);
    }

    private static void runAfterSave(Game game, List<Runnable> afterSave) {
        for (Runnable step : afterSave) {
            try {
                step.run();
            } catch (Exception e) {
                BotLogger.error(
                        new LogOrigin(game), "FastScFollowCron follow-up failed for game: " + game.getName(), e);
            }
        }
    }

    private static boolean handleFastScFollowMode(Game game, Consumer<Runnable> afterSave) {
        boolean changed = false;
        Map<String, GameMessage> strategyCardMessagesByKey = null;
        for (Player player : game.getRealPlayers()) {
            for (int sc : game.getPlayedSCsInOrder(player)) {
                if (player.hasFollowedSC(sc)) continue;

                if (strategyCardMessagesByKey == null) {
                    strategyCardMessagesByKey = strategyCardMessagesByKey(game);
                }
                GameMessage scMessage =
                        strategyCardMessagesByKey.get(StrategyCardMessageService.getKey(game.getRound(), sc));
                if (scMessage == null) continue;

                int twenty4 = 24;
                int half = 12;
                if (!game.getStoredValue("fastSCFollow").isEmpty()) {
                    twenty4 = Integer.parseInt(game.getStoredValue("fastSCFollow"));
                    half = twenty4 / 2;
                }
                long twelveHoursInMilliseconds = half * ONE_HOUR_IN_MILLISECONDS;
                long twentyFourHoursInMilliseconds = twenty4 * ONE_HOUR_IN_MILLISECONDS;
                long scPlayTime = scMessage.gameSaveTime();
                long timeDifference = System.currentTimeMillis() - scPlayTime;
                String timesPinged = game.getStoredValue("scPlayPingCount" + sc + player.getFaction());
                if (timeDifference > twelveHoursInMilliseconds
                        && timeDifference < twentyFourHoursInMilliseconds
                        && !"1".equalsIgnoreCase(timesPinged)) {
                    String strategyCardName = Helper.getSCName(sc, game);
                    game.setStoredValue("scPlayPingCount" + sc + player.getFaction(), "1");
                    changed = true;
                    afterSave.accept(() -> sendHalfTimeReminder(game, player, scMessage, strategyCardName));
                }
                if (timeDifference > twentyFourHoursInMilliseconds && !"2".equalsIgnoreCase(timesPinged)) {
                    Msg notFollowing = CronMessages.markedNotFollowing(player, Helper.getSCName(sc, game));
                    player.addFollowedSC(sc);
                    game.setStoredValue("scPlayPingCount" + sc + player.getFaction(), "2");
                    changed = true;
                    afterSave.accept(() -> {
                        String message = notFollowing.build(Lang.of(player));
                        ButtonHelper.sendMessageToRightStratThread(
                                player, game, message, ButtonHelper.getStratName(sc));
                        ReactionService.addReaction(player, true, "not following.", "", scMessage.messageId(), game);
                    });
                    StrategyCardCompletionService.completeIfEveryoneFollowed(game, sc, afterSave);

                    StrategyCardModel scModel =
                            game.getStrategyCardModelByInitiative(sc).orElse(null);
                    if (scModel != null && scModel.usesAutomationForSCID("pok8imperial")) {
                        handleSecretObjectiveDrawOrder(game, player, afterSave);
                    }
                }
            }
        }
        return changed;
    }

    private static Map<String, GameMessage> strategyCardMessagesByKey(Game game) {
        Map<String, GameMessage> messagesByKey = new HashMap<>();
        for (GameMessage message : GameMessageManager.getAll(game.getName(), GameMessageType.STRATEGY_CARD)) {
            if (message.key() != null) {
                messagesByKey.putIfAbsent(message.key(), message);
            }
        }
        return messagesByKey;
    }

    private static void sendHalfTimeReminder(Game game, Player player, GameMessage scMessage, String strategyCardName) {
        SupportedLanguage lang = Lang.of(player);
        Texts texts = Texts.getBean();
        StringBuilder sb = new StringBuilder()
                .append(texts.build(CronMessages.strategyCardHalfTime(player, strategyCardName), lang))
                .append(texts.build(
                        CronMessages.strategyCardMessageLink(scMessage.asJumpLink(game.getMainGameChannel())), lang))
                .append('\n');
        StartTurnService.appendStrategyPoolReminderIfHelpful(sb, game, player, lang);

        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), sb.toString());
    }

    private static void handleSecretObjectiveDrawOrder(Game game, Player player, Consumer<Runnable> afterSave) {
        String key = "factionsThatAreNotDiscardingSOs";
        if (!game.getStoredValue(key).contains(player.getFaction() + "*")) {
            game.setStoredValue(key, game.getStoredValue(key) + player.getFaction() + "*");
        }

        String key2 = "queueToDrawSOs";
        if (game.getStoredValue(key2).contains(player.getFaction() + "*")) {
            game.setStoredValue(key2, game.getStoredValue(key2).replace(player.getFaction() + "*", ""));
        }

        String key3 = "potentialBlockers";
        if (game.getStoredValue(key3).contains(player.getFaction() + "*")) {
            game.setStoredValue(key3, game.getStoredValue(key3).replace(player.getFaction() + "*", ""));
        }
        ImperialDrawQueue.recordResponse(game, player);
        afterSave.accept(Helper.resolveQueue(game)::announce);
    }
}
