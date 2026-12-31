package ti4.service.strategycard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.utility.DiscordChannelUtility;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.GameMessage;
import ti4.message.MessageHelper;
import ti4.model.metadata.AutoPingMetadataManager;

@UtilityClass
public class StrategyCardCompletionService {

    private static final String PAUSED_CARDS_KEY = "pingsPausedForSCs";
    private static final String ANNOUNCED_KEY_PREFIX = "allReactedToSC";
    private static final String SEPARATOR = "_";
    private static final long THREAD_ANNOUNCEMENT_DELAY_SECONDS = 10;
    private static final long REPLY_ANNOUNCEMENT_DELAY_SECONDS = 1;

    public static boolean hasEveryoneFollowed(Game game, int sc) {
        return game.getRealPlayers().stream().allMatch(player -> player.hasFollowedSC(sc));
    }

    public static void pausePingsUntilAllReact(Game game, int sc) {
        List<String> pausedCards = pausedCards(game);
        boolean pingsDisabledByHand = game.isTemporaryPingDisable() && pausedCards.isEmpty();
        if (pingsDisabledByHand) return;

        game.setTemporaryPingDisable(true);
        if (!pausedCards.contains(String.valueOf(sc))) {
            pausedCards.add(String.valueOf(sc));
            storePausedCards(game, pausedCards);
        }
    }

    public static void forgetPausedPings(Game game) {
        game.removeStoredValue(PAUSED_CARDS_KEY);
    }

    public static void completeIfEveryoneFollowed(Game game, int sc) {
        completeIfEveryoneFollowed(game, sc, Runnable::run);
    }

    public static void completeIfEveryoneFollowed(Game game, int sc, Consumer<Runnable> sender) {
        if (hasEveryoneFollowed(game, sc)) {
            complete(game, sc, sender);
        }
    }

    public static void complete(Game game, GameMessage strategyCardMessage) {
        int sc = NumberUtils.toInt(StringUtils.substringAfter(strategyCardMessage.key(), "::"));
        announceOnce(game, sc, strategyCardMessage, Runnable::run);
        resumePings(game, sc, Runnable::run);
    }

    private static void complete(Game game, int sc, Consumer<Runnable> sender) {
        StrategyCardMessageService.getStrategyCardMessage(game.getName(), game.getRound(), sc)
                .ifPresent(message -> announceOnce(game, sc, message, sender));
        resumePings(game, sc, sender);
    }

    private static void announceOnce(Game game, int sc, GameMessage message, Consumer<Runnable> sender) {
        String announcedKey = ANNOUNCED_KEY_PREFIX + sc;
        if (message.messageId().equals(game.getStoredValue(announcedKey))) return;

        game.setStoredValue(announcedKey, message.messageId());
        sender.accept(() -> announce(game, message.messageId()));
    }

    private static void announce(Game game, String messageId) {
        TextChannel channel = game.getMainGameChannel();
        if (channel == null) return;

        String announcement = Msg.of("common.allReacted").build(game);
        DiscordChannelUtility.retrieveThreadChannelById(channel.getGuild(), messageId)
                .queue(
                        thread -> thread.sendMessage(announcement)
                                .queueAfter(
                                        THREAD_ANNOUNCEMENT_DELAY_SECONDS,
                                        TimeUnit.SECONDS,
                                        Consumers.nop(),
                                        BotLogger::catchRestError),
                        _ -> channel.sendMessage(announcement)
                                .setMessageReference(messageId)
                                .queueAfter(
                                        REPLY_ANNOUNCEMENT_DELAY_SECONDS,
                                        TimeUnit.SECONDS,
                                        Consumers.nop(),
                                        BotLogger::catchRestError));
    }

    private static void resumePings(Game game, int sc, Consumer<Runnable> sender) {
        List<String> pausedCards = pausedCards(game);
        if (!pausedCards.remove(String.valueOf(sc))) return;

        storePausedCards(game, pausedCards);
        if (!pausedCards.isEmpty()) return;

        game.setTemporaryPingDisable(false);
        game.setLastActivePlayerChange(new Date());
        boolean activePlayerHasQueuedFollowUp = hasQueuedFollowUp(game, sc);
        sender.accept(() -> {
            AutoPingMetadataManager.setupAutoPing(game.getName());
            if (!activePlayerHasQueuedFollowUp) {
                pingActivePlayer(game, sc);
            }
        });
    }

    private static boolean hasQueuedFollowUp(Game game, int sc) {
        Player activePlayer = game.getActivePlayer();
        if (activePlayer == null) return false;
        String queuedFor = sc + activePlayer.getFaction();
        return queuedFor.equalsIgnoreCase(game.getStoredValue("endTurnWhenSCFinished"))
                || queuedFor.equalsIgnoreCase(game.getStoredValue("fleetLogWhenSCFinished"));
    }

    private static void pingActivePlayer(Game game, int sc) {
        Player activePlayer = game.getActivePlayer();
        if (activePlayer == null) return;
        MessageHelper.sendMessageToChannel(
                activePlayer.getCorrectChannel(),
                Msg.of("scs.follow.resume")
                        .withPlayer(activePlayer, PlayerForm.UNFOGGED)
                        .with("card", Helper.getSCName(sc, game))
                        .build(game));
    }

    private static List<String> pausedCards(Game game) {
        String stored = game.getStoredValue(PAUSED_CARDS_KEY);
        return stored.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(stored.split(SEPARATOR)));
    }

    private static void storePausedCards(Game game, List<String> pausedCards) {
        game.setStoredValue(PAUSED_CARDS_KEY, String.join(SEPARATOR, pausedCards));
    }
}
