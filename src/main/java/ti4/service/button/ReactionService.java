package ti4.service.button;

import static org.apache.commons.lang3.StringUtils.*;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.ids.ActionCardButtonRefs;
import ti4.discord.utility.DiscordChannelUtility;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.GameMessage;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.service.fow.GMService;

@UtilityClass
public class ReactionService {

    private static final Pattern LEGACY_CARD_PATTERN = Pattern.compile("card\\s_(.+?)_");
    private static final long STRATEGY_CARD_FALLBACK_REPLY_DELAY_SECONDS = 1;
    private static final long STRATEGY_CARD_THREAD_REPLY_DELAY_SECONDS = 10;
    private static final String FOW_STATUS_DONE = "fowStatusDone";

    public static void addReaction(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            boolean skipReaction,
            boolean sendPublic,
            String message,
            String additionalMessage) {
        addReaction(event, game, player, skipReaction, sendPublic, message, additionalMessage, false);
    }

    public static void addStatusDoneReaction(ButtonInteractionEvent event, Game game, Player player, String message) {
        addReaction(event, game, player, false, false, message, null, true);
    }

    private static void addReaction(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            boolean skipReaction,
            boolean sendPublic,
            String message,
            String additionalMessage,
            boolean marksStatusDone) {
        if (event == null) {
            if (message != null && !message.isEmpty()) {
                String text;
                if (game.isFowMode() && sendPublic) {
                    text = message;
                } else if (game.isFowMode()) {
                    text = you(game, player) + " " + message;
                } else {
                    text = player.getRepresentation(false, false) + " " + message;
                }

                if (isNotBlank(additionalMessage)) {
                    text += " " + game.getPing() + " " + additionalMessage;
                }
                text = text.replace("  ", " ");

                if (game.isFowMode() && !sendPublic) {
                    MessageHelper.sendPrivateMessageToPlayer(player, game, text);
                    if (marksStatusDone && !isFowStatusDone(game, player)) {
                        GMService.logPlayerActivity(game, player, player.getRepresentation(true, false) + text);
                        markFowStatusDone(game, player);
                    }
                    return;
                }
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), text);
            }
            return;
        }
        Message mainMessage = event.getInteraction().getMessage();
        Emoji emojiToUse = Helper.getPlayerReactionEmoji(game, player, mainMessage);
        String messageId = mainMessage.getId();

        if (!skipReaction) {
            if (event.getMessageChannel() instanceof ThreadChannel) {
                game.getActionsChannel()
                        .addReactionById(event.getChannel().getId(), emojiToUse)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
            event.getChannel().addReactionById(messageId, emojiToUse).queue(Consumers.nop(), BotLogger::catchRestError);
            GameMessageManager.addReaction(game.getName(), player.getFaction(), messageId);

            ReactionCheckService.checkForAllReactions(event, game);
            if (isBlank(message)) {
                return;
            }
        }

        String text;
        if (game.isFowMode() && sendPublic) {
            text = message;
        } else if (game.isFowMode()) {
            text = you(game, player) + " " + emojiToUse.getFormatted() + " " + message;
        } else {
            text = player.getRepresentation(false, false) + " " + message;
        }

        if (isNotBlank(additionalMessage)) {
            text += " " + game.getPing() + " " + additionalMessage;
        }
        text = text.replace("  ", " ");

        if (game.isFowMode() && !sendPublic) {
            MessageHelper.sendPrivateMessageToPlayer(player, game, text);
            if (marksStatusDone && !isFowStatusDone(game, player)) {
                GMService.logPlayerActivity(game, player, player.getRepresentation(true, false) + text);
                markFowStatusDone(game, player);
            }
            return;
        }

        MessageHelper.sendMessageToChannel(Helper.getThreadChannelIfExists(event), text);
    }

    public static void addReaction(
            ButtonInteractionEvent event,
            Game game,
            Player player,
            boolean skipReaction,
            boolean sendPublic,
            String message) {
        addReaction(event, game, player, skipReaction, sendPublic, message, null);
    }

    public static void addReaction(ButtonInteractionEvent event, Game game, Player player) {
        addReaction(event, game, player, false, false, "", null);
    }

    public static void addReaction(ButtonInteractionEvent event, Game game, Player player, String message) {
        addReaction(event, game, player, false, false, message, null);
    }

    public static void addReaction(
            Player player, boolean sendPublic, String message, String additionalMessage, String messageID, Game game) {
        Message mainMessage =
                game.getMainGameChannel().retrieveMessageById(messageID).complete();

        Emoji emojiToUse = Helper.getPlayerReactionEmoji(game, player, mainMessage);
        String messageId = mainMessage.getId();

        game.getMainGameChannel()
                .addReactionById(messageId, emojiToUse)
                .queue(Consumers.nop(), BotLogger::catchRestError);
        GameMessageManager.addReaction(game.getName(), player.getFaction(), messageId);
        progressGameIfAllPlayersHaveReacted(messageId, game);

        if (message == null || message.isEmpty()) {
            return;
        }

        String text = player.getRepresentation() + " " + message;
        if (game.isFowMode() && sendPublic) {
            text = message;
        } else if (game.isFowMode()) {
            text = you(game, player) + " " + emojiToUse.getFormatted() + " " + message;
        }

        if (additionalMessage != null && !additionalMessage.isEmpty()) {
            text += game.getPing() + " " + additionalMessage;
        }

        if (game.isFowMode() && !sendPublic) {
            MessageHelper.sendPrivateMessageToPlayer(player, game, text);
        }
    }

    public static boolean isFowStatusDone(Game game, Player player) {
        String done = game.getStoredValue(FOW_STATUS_DONE);
        if (!done.isEmpty() && !done.contains(",")) {
            return done.contains(player.getFaction());
        }
        return Arrays.asList(done.split(",")).contains(player.getFaction());
    }

    private static void markFowStatusDone(Game game, Player player) {
        game.setStoredValue(FOW_STATUS_DONE, game.getStoredValue(FOW_STATUS_DONE) + "," + player.getFaction());
    }

    public static void progressGameIfAllPlayersHaveReacted(String messageId, Game game) {
        GameMessageManager.getOne(game.getName(), messageId)
                .ifPresent(gameMessage -> progressGameIfAllPlayersHaveReacted(gameMessage, game));
    }

    private static void progressGameIfAllPlayersHaveReacted(GameMessage gameMessage, Game game) {
        int matchingFactionReactions = 0;
        for (Player player : game.getRealPlayers()) {
            if (gameMessage.factionsThatReacted().contains(player.getFaction())) {
                matchingFactionReactions++;
            }
        }
        int numberOfPlayers = game.getRealPlayers().size();
        if (matchingFactionReactions < numberOfPlayers) {
            return;
        }

        var message = game.getMainGameChannel()
                .retrieveMessageById(gameMessage.messageId())
                .complete();
        if (gameMessage.type() == GameMessageType.AGENDA_AFTER) {
            handleAllPlayersReactingNoAfters(message, game);
        } else if (gameMessage.type() == GameMessageType.AGENDA_WHEN) {
            handleAllPlayersReactingNoWhens(message, game);
        } else if (gameMessage.type() == GameMessageType.STRATEGY_CARD) {
            handleAllPlayersReactingToStrategyCard(message, game);
        } else {
            handleAllPlayersReactingNoSabotage(message, game, gameMessage);
        }
    }

    public static void handleAllPlayersReactingNoAfters(Message message, Game game) {
        message.reply(text(game, Lang.of(game), Msg.of("agenda.afters.allNoAfters")))
                .queueAfter(100, TimeUnit.MILLISECONDS);
        AgendaHelper.startTheVoting(game);
        GameMessageManager.remove(game.getName(), message.getId());
    }

    public static void handleAllPlayersReactingNoWhens(Message message, Game game) {
        message.reply(text(game, Lang.of(game), Msg.of("agenda.whens.allNoWhens")))
                .queueAfter(100, TimeUnit.MILLISECONDS);
        GameMessageManager.remove(game.getName(), message.getId());
    }

    public static void handleAllPlayersReactingNoSabotage(Message message, Game game) {
        var gameMessage =
                GameMessageManager.getOne(game.getName(), message.getId()).orElse(null);
        handleAllPlayersReactingNoSabotage(message, game, gameMessage);
    }

    public static void handleAllPlayersReactingToStrategyCard(Message message, Game game) {
        String response = text(game, Lang.of(game), Msg.of("scs.allReacted"));
        DiscordChannelUtility.retrieveThreadChannelById(message.getGuild(), message.getId())
                .queue(
                        thread -> thread.sendMessage(response)
                                .queueAfter(STRATEGY_CARD_THREAD_REPLY_DELAY_SECONDS, TimeUnit.SECONDS),
                        error -> message.reply(response)
                                .queueAfter(STRATEGY_CARD_FALLBACK_REPLY_DELAY_SECONDS, TimeUnit.SECONDS));
        GameMessageManager.remove(game.getName(), message.getId());
    }

    private static void handleAllPlayersReactingNoSabotage(Message message, Game game, GameMessage gameMessage) {
        String card = sabotageWindowCardName(gameMessage, message.getContentRaw());
        String msg2 = text(game, Lang.of(game), noSabotageMessage(card, null));
        if (gameMessage != null) {
            String factionToPing = gameMessage.factionsThatReacted().getFirst();
            Player playerToPing = game.getPlayerFromColorOrFaction(factionToPing);
            if (playerToPing != null) {
                boolean ping = !game.getPhaseOfGame().contains("action") || game.getActivePlayer() == playerToPing;
                String representation = playerToPing.getRepresentation(true, ping);
                if (game.isFowMode()) {
                    MessageHelper.sendMessageToChannel(
                            playerToPing.getPrivateChannel(),
                            text(game, Lang.of(playerToPing), noSabotageMessage(card, representation)));
                } else {
                    msg2 = text(game, Lang.of(game), noSabotageMessage(card, representation));
                }
            }
        }
        message.reply(msg2).queueAfter(1, TimeUnit.SECONDS);
        GameMessageManager.remove(game.getName(), message.getId());
    }

    static String sabotageWindowCardName(@Nullable GameMessage gameMessage, String legacyContent) {
        if (gameMessage != null && ActionCardButtonRefs.isCardId(gameMessage.key())) {
            return ActionCardButtonRefs.cardName(gameMessage.key());
        }
        Matcher legacyCard = LEGACY_CARD_PATTERN.matcher(legacyContent == null ? "" : legacyContent);
        return legacyCard.find() ? legacyCard.group(1) : null;
    }

    private static Msg noSabotageMessage(String card, String playerRepresentation) {
        String key = playerRepresentation == null ? "ac.sabotage.allNoSabotage" : "ac.sabotage.allNoSabotage.ping";
        Msg msg = Msg.of(card == null ? key : key + "To");
        if (card != null) {
            msg = msg.with("card", Arg.raw(card));
        }
        return playerRepresentation == null ? msg : msg.with("player", Arg.raw(playerRepresentation));
    }

    private static String you(Game game, Player player) {
        return text(game, Lang.of(player), Msg.of("common.reaction.you"));
    }

    private static String text(Game game, SupportedLanguage lang, Msg msg) {
        return Texts.getBean().render(msg, lang, game);
    }

    private static boolean checkForSpecificPlayerReact(Player player, GameMessage gameMessage) {
        return gameMessage.factionsThatReacted().contains(player.getFaction());
    }

    public static boolean checkForSpecificPlayerReact(String messageId, Player player, Game game) {
        return GameMessageManager.getOne(game.getName(), messageId)
                .filter(message -> checkForSpecificPlayerReact(player, message))
                .isPresent();
    }
}
