package ti4.message;

import static ti4.discord.utility.ButtonEmojiStripper.*;
import static ti4.discord.utility.DiscordErrorUtility.*;

import java.io.File;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.StringTokenizer;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.Component;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.components.selections.SelectMenu;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.attribute.IThreadContainer;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel.AutoArchiveDuration;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.entities.emoji.CustomEmoji;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.entities.emoji.UnicodeEmoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.utils.FileUpload;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import org.jetbrains.annotations.NotNull;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.utility.DiscordThreadUtility;
import ti4.executors.CircuitBreaker;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.StringHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.leak.EnglishLeakCounter;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.service.actioncard.SabotageService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.button.ReactionService;
import ti4.service.emoji.ApplicationEmojiService;
import ti4.service.game.GameNameService;
import ti4.service.game.GameUndoNameService;
import ti4.service.testbed.TestBedService;

@UtilityClass
public class MessageHelper {

    private static final int SECONDS_PER_RATE_LIMITED_CHANNEL_MESSAGE = 2;
    static final int MAX_MESSAGES_PER_SEND = 20;

    public static Consumer<Message> pin() {
        return msg -> msg.pin().queue(Consumers.nop(), error -> {
            String err = getRestActionFailureMessage(msg.getChannel(), "Failed to pin message", null, error);
            BotLogger.error(err, error);
        });
    }

    public static void sendMessageToChannel(MessageChannel channel, String messageText) {
        splitAndSent(messageText, channel);
    }

    public static void sendMessageToChannel(MessageChannel channel, String messageText, List<Button> buttons) {
        sendMessageToChannelWithButtons(channel, messageText, buttons);
    }

    public static void sendMessageToEventChannel(GenericInteractionCreateEvent event, String messageText) {
        sendMessageToChannel(event.getMessageChannel(), messageText);
    }

    public static void sendMessageToChannel(MessageChannel channel, Msg message, @Nullable Game game) {
        sendMessageToChannel(channel, buildForGame(message, game));
    }

    public static void sendMessageToChannel(
            MessageChannel channel, Msg message, @Nullable Game game, List<Button> buttons) {
        sendMessageToChannel(channel, buildForGame(message, game), buttons);
    }

    public static void sendMessageToChannelWithButtons(
            MessageChannel channel, Msg message, @Nullable Game game, List<Button> buttons) {
        sendMessageToChannelWithButtons(channel, buildForGame(message, game), buttons);
    }

    public static void sendMessageToChannel(
            MessageChannel channel, Msg message, SupportedLanguage lang, @Nullable Game game) {
        sendMessageToChannel(channel, build(message, lang));
    }

    public static void sendMessageToChannelWithButtons(
            MessageChannel channel, Msg message, SupportedLanguage lang, @Nullable Game game, List<Button> buttons) {
        sendMessageToChannelWithButtons(channel, build(message, lang), buttons);
    }

    public static void sendMessageToChannelWithButtonsAndNoUndo(
            MessageChannel channel, Msg message, SupportedLanguage lang, @Nullable Game game, List<Button> buttons) {
        sendMessageToChannelWithButtonsAndNoUndo(channel, build(message, lang), buttons);
    }

    public static void sendTurnButtonsToChannel(
            MessageChannel channel, Msg message, SupportedLanguage lang, @Nullable Game game, List<Button> buttons) {
        sendTurnButtonsToChannel(channel, build(message, lang), buttons);
    }

    public static void sendMessageToCorrectChannel(Player player, Msg message) {
        sendMessageToChannel(player.getCorrectChannel(), buildForCorrectChannel(message, player));
    }

    public static void sendMessageToCorrectChannelWithButtons(Player player, Msg message, List<Button> buttons) {
        sendMessageToChannelWithButtons(player.getCorrectChannel(), buildForCorrectChannel(message, player), buttons);
    }

    public static void sendMessageToEventChannel(
            GenericInteractionCreateEvent event, Msg message, @Nullable Game game) {
        sendMessageToEventChannel(event, buildForGame(message, game));
    }

    public static void sendEphemeralMessageToEventChannel(
            GenericInteractionCreateEvent event, Msg message, @Nullable Game game) {
        sendEphemeralMessageToEventChannel(event, build(message, ephemeralLanguage(event, game)));
    }

    static SupportedLanguage ephemeralLanguage(GenericInteractionCreateEvent event, @Nullable Game game) {
        if (event instanceof GenericComponentInteractionCreateEvent) {
            return Lang.of(event, game);
        }
        return Lang.of(game);
    }

    public static void sendMessageToPlayerCardsInfoThread(@NotNull Player player, Msg message) {
        sendMessageToPlayerCardsInfoThread(player, buildForPlayer(message, player));
    }

    public static boolean sendPrivateMessageToPlayer(Player player, Game game, Msg message) {
        return sendPrivateMessageToPlayer(player, game, build(message, Lang.of(player)));
    }

    private static String buildForGame(Msg message, @Nullable Game game) {
        return build(message, Lang.of(game));
    }

    private static String buildForPlayer(Msg message, Player player) {
        return build(message, Lang.of(player));
    }

    private static String buildForCorrectChannel(Msg message, Player player) {
        return build(message, Lang.forCorrectChannel(player));
    }

    private static String build(Msg message, SupportedLanguage lang) {
        return message.build(lang);
    }

    public static void sendMessageToEventChannelWithButtons(
            GenericInteractionCreateEvent event, String messageText, List<Button> buttons) {
        sendMessageToChannelWithButtons(event.getMessageChannel(), messageText, buttons);
    }

    public static void sendMessageToEventServerBotLogChannel(GenericInteractionCreateEvent event, String messageText) {
        splitAndSent(messageText, getBotLogChannel(event));
    }

    private static TextChannel getBotLogChannel(GenericInteractionCreateEvent event) {
        TextChannel botLogChannel = null;
        if (event != null) {
            botLogChannel = getBotLogChannel(event.getGuild().getTextChannels());
        }
        if (botLogChannel == null) {
            botLogChannel = getBotLogChannel(JdaService.guildPrimary.getTextChannels());
        }
        return botLogChannel;
    }

    private static TextChannel getBotLogChannel(List<TextChannel> textChannels) {
        for (TextChannel textChannel : textChannels) {
            if ("bot-log".equals(textChannel.getName())) {
                return textChannel;
            }
        }
        return null;
    }

    public static void sendMessageToChannelWithEmbed(MessageChannel channel, String messageText, MessageEmbed embed) {
        splitAndSent(messageText, channel, Collections.singletonList(embed), null);
    }

    public static void sendMessageToChannelWithEmbeds(
            MessageChannel channel, String messageText, List<MessageEmbed> embeds) {
        splitAndSent(messageText, channel, embeds, null);
    }

    public static void sendMessageToChannelWithEmbedsAndPin(
            MessageChannel channel, String messageText, List<MessageEmbed> embeds) {
        splitAndSentWithAction(messageText, channel, pin(), embeds, null);
    }

    public static void sendMessageToChannelWithButton(MessageChannel channel, String messageText, Button button) {
        splitAndSent(messageText, channel, null, Collections.singletonList(button));
    }

    public static void sendMessageToEventChannelWithEphemeralButtons(
            ButtonInteractionEvent event, String message, List<Button> buttons) {
        EnglishLeakCounter.check(event.getChannel(), message, buttons);
        List<MessageCreateData> messageList = getMessageCreateDataObjects(message, buttons);
        for (MessageCreateData messageD : messageList) {
            event.getHook().setEphemeral(true).sendMessage(messageD).queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static void sendEphemeralMessageToEventChannel(GenericInteractionCreateEvent event, String msg) {
        if (event instanceof GenericComponentInteractionCreateEvent e) {
            EnglishLeakCounter.check(e.getChannel(), msg, null);
            e.getHook().setEphemeral(true).sendMessage(msg).queue(Consumers.nop(), BotLogger::catchRestError);
        } else {
            sendMessageToEventChannel(event, msg);
        }
    }

    public static void sendMessageToChannelWithButtons(
            MessageChannel channel, String messageText, List<Button> buttons) {
        sendMessageToChannelWithButtons(channel, messageText, buttons, null);
    }

    public static void sendTurnButtonsToChannel(MessageChannel channel, String messageText, List<Button> buttons) {
        sendMessageToChannelWithButtons(channel, messageText, buttons, GameMessageType.TURN);
    }

    public static void sendSpendSummaryToChannel(MessageChannel channel, String messageText) {
        splitAndSentWithAction(messageText, channel, null, null, null, GameMessageType.SPEND_SUMMARY);
    }

    public static void sendSpendSummaryToChannelWithButtons(
            MessageChannel channel, String messageText, List<Button> buttons) {
        sendMessageToChannelWithButtons(channel, messageText, buttons, GameMessageType.SPEND_SUMMARY);
    }

    private static void sendMessageToChannelWithButtons(
            MessageChannel channel, String messageText, List<Button> buttons, @Nullable GameMessageType managedType) {
        if (channel == null) return;
        String gameName = GameNameService.getGameNameFromChannel(channel);
        if (GameManager.isValid(gameName)
                && buttons instanceof ArrayList
                && !buttons.isEmpty()
                && !(channel instanceof ThreadChannel)
                && channel.getName().contains("actions")) {
            buttons = addUndoButtonToList(buttons, gameName);
        }
        splitAndSentWithAction(messageText, channel, null, null, buttons, managedType);
    }

    public static void sendMessageToChannelWithButtonsAndNoUndo(
            MessageChannel channel, String messageText, List<Button> buttons) {
        sendMessageToChannelWithEmbedsAndButtons(channel, messageText, null, buttons);
    }

    public static void sendMessageToChannelWithEmbedsAndButtons(
            @Nonnull MessageChannel channel,
            @Nullable String messageText,
            @Nullable List<MessageEmbed> embeds,
            @Nullable List<Button> buttons) {
        splitAndSent(messageText, channel, embeds, buttons);
    }

    public static void sendMessageToChannelWithEmbedsAndButtons(
            @Nonnull MessageChannel channel,
            @Nullable String messageText,
            @Nullable List<MessageEmbed> embeds,
            @Nullable List<Button> buttons,
            @Nullable Consumer<Message> restAction) {
        splitAndSentWithAction(messageText, channel, restAction, embeds, buttons);
    }

    public static List<Button> addUndoButtonToList(List<Button> buttons, String gameName) {
        for (Button button : buttons) {
            if (button.getCustomId() != null
                    && (button.getCustomId().contains("ultimateUndo")
                            || button.getCustomId().contains("answerSurvey"))) {
                return buttons;
            }
        }

        try {
            int maxNumber = GameUndoNameService.getLatestUndoNumber(gameName);
            if (maxNumber == -1) {
                return buttons;
            }
            List<Button> newButtons = new ArrayList<>(buttons);
            SupportedLanguage lang = Lang.of(GameManager.getManagedGame(gameName));
            newButtons.add(Buttons.gray("ultimateUndo_" + maxNumber, Msg.of("setup.controls.undo.button"), lang));
            return newButtons;
        } catch (Exception e) {
            BotLogger.error("Error trying to make undo copy for map: " + gameName, e);
            return buttons;
        }
    }

    private static void addFactionReactToMessage(Game game, Player player, Message message) {
        Emoji reactionEmoji = Helper.getPlayerReactionEmoji(game, player, message);
        message.addReaction(reactionEmoji)
                .queue(
                        _ -> GameMessageManager.addReaction(game.getName(), player.getFaction(), message.getId()),
                        error -> handleFailedReaction(game, player, message, error));
    }

    private static void handleFailedReaction(Game game, Player player, Message message, Throwable error) {
        if (isUnknownMessageError(error) || isUnknownEmojiError(error)) {
            return;
        }
        if (isDiscordServerError(error)) {
            CircuitBreaker.incrementThresholdCount(
                    "Discord server error while adding reaction to message " + message.getId());
        }
        Emoji reactionEmoji = Helper.getPlayerReactionEmoji(game, player, message);
        String msg = "Failed to add reaction [" + reactionEmoji.getFormatted() + "] to message.";
        String restFailMsg = getRestActionFailureMessage(message.getChannel(), msg, null, error);
        BotLogger.error(new LogOrigin(game), restFailMsg, error);
    }

    public static void sendMessageToChannelWithFactionReact(
            MessageChannel channel, String messageText, Game game, Player player, List<Button> buttons) {
        sendMessageToChannelWithFactionReact(channel, messageText, game, player, buttons, false);
    }

    public static void sendManagedMessageWithFactionReact(
            MessageChannel channel,
            String messageText,
            Game game,
            Player player,
            List<Button> buttons,
            GameMessageType managedType) {
        sendWithFactionReact(channel, messageText, game, player, null, buttons, false, null, managedType, null);
    }

    private static void sendMessageToChannelWithFactionReact(
            MessageChannel channel,
            String messageText,
            Game game,
            Player player,
            List<Button> buttons,
            boolean saboable) {
        sendMessageToChannelWithEmbedsAndFactionReact(channel, messageText, game, player, null, buttons, saboable);
    }

    public static void sendMessageToChannelWithEmbedsAndFactionReact(
            MessageChannel channel,
            String messageText,
            Game game,
            Player player,
            List<MessageEmbed> embeds,
            List<Button> buttons,
            boolean saboable) {
        sendMessageToChannelWithEmbedsAndFactionReact(
                channel, messageText, game, player, embeds, buttons, saboable, null);
    }

    public static void sendMessageToChannelWithEmbedsAndFactionReact(
            MessageChannel channel,
            String messageText,
            Game game,
            Player player,
            List<MessageEmbed> embeds,
            List<Button> buttons,
            boolean saboable,
            @Nullable Consumer<Message> andThen) {
        sendWithFactionReact(channel, messageText, game, player, embeds, buttons, saboable, andThen, null, null);
    }

    public static void sendSaboableActionCardMessage(
            MessageChannel channel,
            String messageText,
            Game game,
            Player player,
            List<MessageEmbed> embeds,
            List<Button> buttons,
            @Nullable Consumer<Message> andThen,
            String actionCardId) {
        sendWithFactionReact(channel, messageText, game, player, embeds, buttons, true, andThen, null, actionCardId);
    }

    private static void sendWithFactionReact(
            MessageChannel channel,
            String messageText,
            Game game,
            Player player,
            List<MessageEmbed> embeds,
            List<Button> buttons,
            boolean saboable,
            @Nullable Consumer<Message> andThen,
            @Nullable GameMessageType managedType,
            @Nullable String actionCardId) {
        Consumer<Message> addFactionReact = (message) -> {
            if (andThen != null) {
                andThen.accept(message);
            }
            if (saboable) {
                GameMessageManager.add(
                        game.getName(),
                        new GameMessage(
                                message.getId(),
                                GameMessageType.ACTION_CARD,
                                game.getLastModifiedDate(),
                                actionCardId));
            }
            addFactionReactToMessage(game, player, message);
            if (!saboable) {
                return;
            }
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player || SabotageService.couldFeasiblySabotage(p2, game)) {
                    continue;
                }
                addFactionReactToMessage(game, p2, message);
            }
            ReactionService.progressGameIfAllPlayersHaveReacted(message.getId(), game);
        };
        splitAndSentWithAction(messageText, channel, addFactionReact, embeds, buttons, managedType);
    }

    public static void sendSCFollowMessageToChannel(MessageChannel channel, String messageText, Game game, int scNum) {
        Consumer<Message> addFactionReact = (message) -> GameMessageManager.add(
                game.getName(),
                new GameMessage(
                        message.getId(),
                        GameMessageType.STRATEGY_FOLLOW,
                        game.getLastModifiedDate(),
                        game.getRound() + "_" + scNum));
        splitAndSentWithAction(messageText, channel, addFactionReact);
    }

    public static void sendMessageToChannelWithPersistentReacts(
            MessageChannel channel, String messageText, Game game, List<Button> buttons, GameMessageType messageType) {
        Consumer<Message> addFactionReact = (message) -> {
            StringTokenizer players = switch (messageType) {
                case STATUS_SCORING -> {
                    StringBuilder scored = new StringBuilder();
                    for (Player player : game.getRealPlayers()) {
                        String po = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "PO");
                        String so = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "SO");

                        if (!po.isEmpty() && !so.isEmpty()) {
                            if (scored.isEmpty()) {
                                scored = new StringBuilder(player.getFaction());
                            } else {
                                scored.append("_").append(player.getFaction());
                            }
                        }
                    }
                    yield new StringTokenizer(scored.toString(), "_");
                }
                case AGENDA_WHEN -> {
                    String oldMessageId = GameMessageManager.replace(
                            game.getName(),
                            new GameMessage(message.getId(), GameMessageType.AGENDA_WHEN, game.getLastModifiedDate()));
                    if (oldMessageId != null) {
                        game.getMainGameChannel()
                                .deleteMessageById(oldMessageId)
                                .queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                    yield new StringTokenizer(game.getPlayersWhoHitPersistentNoWhen(), "_");
                }
                case AGENDA_AFTER -> {
                    String oldMessageId = GameMessageManager.replace(
                            game.getName(),
                            new GameMessage(message.getId(), GameMessageType.AGENDA_AFTER, game.getLastModifiedDate()));
                    if (oldMessageId != null) {
                        game.getMainGameChannel()
                                .deleteMessageById(oldMessageId)
                                .queue(Consumers.nop(), BotLogger::catchRestError);
                    }
                    yield new StringTokenizer(game.getPlayersWhoHitPersistentNoAfter(), "_");
                }
                case AGENDA_CONFOUNDING_CONFUSING_LEGAL_TEXT, AGENDA_DEADLY_PLOT -> {
                    StringBuilder noShenanigans = new StringBuilder(game.getStoredValue("Pass On Shenanigans"));
                    for (Player p2 : game.getRealPlayers()) {
                        if (p2.getAcCount() == 0
                                || IsPlayerElectedService.isPlayerElected(game, p2, "censure")
                                || IsPlayerElectedService.isPlayerElected(game, p2, "absol_censure")) {
                            noShenanigans.append("_").append(p2.getFaction());
                        }
                    }
                    yield new StringTokenizer(noShenanigans.toString(), "_");
                }
                default -> {
                    BotLogger.warning(new LogOrigin(game), "Unable to handle message type: " + messageType);
                    yield null;
                }
            };

            while (players != null && players.hasMoreTokens()) {
                String playerString = players.nextToken();
                Player player = game.getPlayerFromColorOrFaction(playerString);
                addFactionReactToMessage(game, player, message);
            }
        };
        splitAndSentWithAction(messageText, channel, addFactionReact, null, buttons);
    }

    public static void sendMessageToChannelAndPin(MessageChannel channel, String messageText) {
        splitAndSentWithAction(messageText, channel, pin());
    }

    public static void sendFileToChannel(MessageChannel channel, File file) {
        FileUpload fileUpload = FileUpload.fromData(file);
        sendFileUploadToChannel(channel, fileUpload);
    }

    public static void sendFileUploadToChannel(MessageChannel channel, FileUpload fileUpload) {
        sendFileUploadToChannel(channel, fileUpload, null);
    }

    public static void sendFileUploadToChannel(
            MessageChannel channel, FileUpload fileUpload, @Nullable Consumer<Message> onSuccess) {
        if (fileUpload == null) {
            BotLogger.error("FileUpload null");
            return;
        }
        channel.sendFiles(fileUpload)
                .queue(
                        onSuccess,
                        error -> BotLogger.error(
                                getRestActionFailureMessage(channel, "Failed to send File to Channel", null, error),
                                error));
    }

    public static void sendEphemeralFileInResponseToButtonPress(
            FileUpload fileUpload, GenericInteractionCreateEvent event) {
        if (fileUpload == null) {
            BotLogger.error(new LogOrigin(event), "FileUpload null");
            return;
        }
        if (event instanceof ButtonInteractionEvent button) {
            String msg = "Here is your requested image";
            if (button.getButton().getCustomId().contains("ringTile")) {
                msg = "Here is a picture of the active system";
            }
            button.getHook()
                    .sendMessage(msg)
                    .addFiles(fileUpload)
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        } else if (event instanceof SlashCommandInteractionEvent slash)
            slash.getHook()
                    .sendMessage("Here is your requested image")
                    .addFiles(fileUpload)
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void sendEphemeralFilesInResponse(List<FileUpload> fileUploads, GenericInteractionCreateEvent event) {
        if (fileUploads.isEmpty() || !(event instanceof IReplyCallback callback)) {
            return;
        }
        callback.getHook().sendFiles(fileUploads).setEphemeral(true).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void sendEphemeralFileInResponseToButtonPressComplete(
            FileUpload fileUpload, GenericInteractionCreateEvent event) {
        if (fileUpload == null) {
            BotLogger.error(new LogOrigin(event), "FileUpload null");
            return;
        }
        if (event instanceof ButtonInteractionEvent button) {
            String msg = "Here is your requested image";
            if (button.getButton().getCustomId().contains("ringTile")) {
                msg = "Here is a picture of the active system";
            }
            try {
                // Use of complete() is intentional here to keep the image before the movement buttons.
                button.getHook()
                        .sendMessage(msg)
                        .addFiles(fileUpload)
                        .setEphemeral(true)
                        .complete();
            } catch (RuntimeException e) {
                BotLogger.catchRestError(e);
            }
        } else if (event instanceof SlashCommandInteractionEvent slash)
            slash.getHook()
                    .sendMessage("Here is your requested image")
                    .addFiles(fileUpload)
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void sendFileToChannelAndAddLinkToButtons(
            MessageChannel channel, FileUpload fileUpload, String message, List<Button> buttons) {
        sendFileToChannelAndAddLinkToButtons(channel, fileUpload, message, buttons, null);
    }

    public static void sendFileToChannelAndAddLinkToButtons(
            MessageChannel channel,
            FileUpload fileUpload,
            String message,
            List<Button> buttons,
            @Nullable Consumer<Message> onSuccess) {
        if (fileUpload == null) {
            BotLogger.error("FileUpload null");
            return;
        }
        List<Button> realButtons = new ArrayList<>();
        channel.sendFiles(fileUpload)
                .queue(
                        msg -> {
                            if (onSuccess != null) {
                                onSuccess.accept(msg);
                            }
                            String link = msg.getAttachments().getFirst().getUrl();
                            Button fullResButton = Button.link(link, "Full Res");
                            if (!buttons.isEmpty() && "Web View".equals(buttons.getFirst().getLabel())) {
                                realButtons.add(buttons.getFirst());
                                realButtons.add(fullResButton);
                                realButtons.addAll(buttons.subList(1, buttons.size()));
                                splitAndSent(message, channel, null, realButtons);
                                return;
                            }
                            realButtons.add(fullResButton);
                            realButtons.addAll(buttons);
                            splitAndSent(message, channel, null, realButtons);
                        },
                        BotLogger::catchRestError);
    }

    public static void sendFileToChannelWithButtonsAfter(
            MessageChannel channel, FileUpload fileUpload, String message, List<Button> buttons) {
        sendFileToChannelWithButtonsAfter(channel, fileUpload, message, buttons, null);
    }

    public static void sendFileToChannelWithButtonsAfter(
            MessageChannel channel,
            FileUpload fileUpload,
            String message,
            List<Button> buttons,
            @Nullable Consumer<Message> onSuccess) {
        sendFileUploadToChannel(channel, fileUpload, onSuccess);
        splitAndSent(message, channel, null, buttons);
    }

    public static void replyToMessage(GenericInteractionCreateEvent event, String messageText) {
        splitAndSent(messageText, event.getMessageChannel());
    }

    public static void replyToMessage(GenericInteractionCreateEvent event, FileUpload fileUpload) {
        replyToMessage(event, fileUpload, false, null, false);
    }

    public static void replyToMessage(
            GenericInteractionCreateEvent event, FileUpload fileUpload, boolean forceShowMap) {
        replyToMessage(event, fileUpload, forceShowMap, null, false);
    }

    public static void editMessageButtons(ButtonInteractionEvent event, List<Button> buttons) {
        EnglishLeakCounter.check(event.getChannel(), null, buttons);
        editMessageWithButtonsAndFiles(event, event.getMessage().getContentRaw(), buttons, Collections.emptyList());
    }

    public static void editMessageWithButtons(ButtonInteractionEvent event, String message, List<Button> buttons) {
        EnglishLeakCounter.check(event.getChannel(), message, buttons);
        editMessageWithButtonsAndFiles(event, message, buttons, Collections.emptyList());
    }

    private static void editMessageWithButtonsAndFiles(
            ButtonInteractionEvent event, String message, List<Button> buttons, List<FileUpload> files) {
        editMessageWithActionRowsAndFiles(event, message, ActionRow.partitionOf(buttons), files);
    }

    public static void editMessageWithActionRowsAndFiles(
            ButtonInteractionEvent event, String message, List<ActionRow> rows, List<FileUpload> files) {
        if (message.length() > 2000) {
            message = message.substring(0, 1920) + "\nMessage shortened due to exceeding max char limit. Sorry.";
        }
        event.getHook()
                .editOriginal(message)
                .setComponents(rows)
                .setFiles(files)
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    /** How many buttons fit on a single message: max action rows x max buttons per row. */
    private static int maxButtonsInOneMessage() {
        return Message.MAX_COMPONENT_COUNT * ActionRow.getMaxAllowed(Component.Type.BUTTON);
    }

    /**
     * Posts a button list, or rewrites the message the clicked button lives on. Use this for any refreshable
     * list of buttons: send fresh when opening it (the click came from a different message), edit in place on
     * every subsequent refresh, so repeatedly toggling something doesn't leave a trail of stale copies.
     *
     * <p>Not to be confused with {@code NewStuffHelper.sendOrEditButtons}, which decides implicitly (it edits
     * only when the new text is byte-identical to the old), replaces components without rewriting the text,
     * and keeps only the first action row. This one takes an explicit flag and does rewrite the text.
     *
     * <p>Editing can't span messages, so a list too large for one message falls back to a fresh send (which
     * paginates) rather than silently losing the overflow.
     */
    public static void postOrEditWithButtons(
            ButtonInteractionEvent event, String message, List<Button> buttons, boolean editInPlace) {
        if (editInPlace && buttons.size() <= maxButtonsInOneMessage()) {
            editMessageWithButtons(event, message, buttons);
        } else {
            sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
        }
    }

    /**
     * Posts {@code options} as one or more string-select menus, splitting on Discord's per-menu option cap.
     * Callers build the {@link SelectOption}s themselves - those already carry label, value, emoji and
     * description, so no mapper callbacks are needed here.
     *
     * <p>Every page reuses {@code menuId}: Discord only requires component ids to be unique within a single
     * message, and the handler registry prefix-matches, so all pages route to the same handler.
     *
     * <p>When the options span multiple pages each prompt gains an "(A - M)" style suffix so the pages can be
     * told apart; a single page is left unsuffixed.
     */
    public static void sendPagedSelectMenus(
            MessageChannel channel, String menuId, List<SelectOption> options, String prompt) {
        sendPagedSelectMenus(channel, menuId, options, prompt, SupportedLanguage.EN);
    }

    public static void sendPagedSelectMenus(
            MessageChannel channel, String menuId, List<SelectOption> options, String prompt, SupportedLanguage lang) {
        if (channel == null || options.isEmpty()) return;
        List<List<SelectOption>> pages = ListUtils.partition(options, SelectMenu.OPTIONS_MAX_AMOUNT);
        for (List<SelectOption> page : pages) {
            StringSelectMenu menu = StringSelectMenu.create(menuId)
                    .addOptions(page)
                    .setRequiredRange(1, 1)
                    .build();
            String pagePrompt = prompt + (pages.size() > 1 ? pageRangeLabel(page, lang) : "");
            channel.sendMessage(pagePrompt)
                    .addComponents(ActionRow.of(menu))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    /** " (A - M)" style suffix describing the range of labels on one select-menu page. */
    private static String pageRangeLabel(List<SelectOption> page, SupportedLanguage lang) {
        String first = page.getFirst().getLabel();
        String last = page.getLast().getLabel();
        return first.equals(last) ? pageLabel(first, lang) : pageRangeLabel(first, last, lang);
    }

    public static String pageLabel(String label, SupportedLanguage lang) {
        return Msg.of("common.paging.single").with("label", label).build(lang);
    }

    public static String pageRangeLabel(String first, String last, SupportedLanguage lang) {
        return Msg.of("common.paging.range")
                .with("first", first)
                .with("last", last)
                .build(lang);
    }

    private static void replyToMessage(
            GenericInteractionCreateEvent event,
            FileUpload fileUpload,
            boolean forceShowMap,
            String messageText,
            boolean pinMessage) {
        try {
            if (forceShowMap && event.getChannel() instanceof MessageChannel) {
                sendMessageWithFile((MessageChannel) event.getChannel(), fileUpload, messageText, pinMessage);
                return;
            }
            if (event.getChannel() instanceof MessageChannel) {
                sendMessageWithFile((MessageChannel) event.getChannel(), fileUpload, messageText, pinMessage);
            }
        } catch (Exception e) {
            replyToMessage(event, "Could not send response, use `/show_game` or contact Admins or Bothelper.");
        }
    }

    public static void sendMessageWithFile(
            MessageChannel channel, FileUpload fileUpload, String messageText, boolean pinMessage) {
        sendMessageWithFile(channel, fileUpload, messageText, pinMessage, true);
    }

    public static void sendMessageWithFile(
            MessageChannel channel,
            FileUpload fileUpload,
            String messageText,
            boolean pinMessage,
            boolean overrideActionChannel) {
        if (overrideActionChannel && channel.getName().contains("-actions")) {
            String threadName = channel.getName().replace("-actions", "") + "-bot-map-updates";
            List<ThreadChannel> threadChannels = ((IThreadContainer) channel).getThreadChannels();
            for (ThreadChannel threadChannel_ : threadChannels) {
                if (threadChannel_.getName().equals(threadName)) {
                    channel = threadChannel_;
                }
            }
        }

        MessageCreateBuilder message = new MessageCreateBuilder();
        if (messageText != null) {
            message.addContent(messageText);
        }
        MessageCreateData messageObject = message.addFiles(fileUpload).build();
        channel.sendMessage(messageObject).queue(msg -> {
            if (pinMessage) msg.pin().queue(Consumers.nop(), BotLogger::catchRestError);
        });
    }

    public static void sendMessageWithFiles(
            MessageChannel channel, List<FileUpload> filesUpload, String messageText, boolean pinMessage) {
        sendMessageWithFiles(channel, filesUpload, messageText, pinMessage, true);
    }

    public static void sendMessageWithFiles(
            MessageChannel channel,
            List<FileUpload> filesUpload,
            String messageText,
            boolean pinMessage,
            boolean overrideActionChannel) {
        if (overrideActionChannel && channel.getName().contains("-actions")) {
            String threadName = channel.getName().replace("-actions", "") + "-bot-map-updates";
            List<ThreadChannel> threadChannels = ((IThreadContainer) channel).getThreadChannels();
            for (ThreadChannel threadChannel_ : threadChannels) {
                if (threadChannel_.getName().equals(threadName)) {
                    channel = threadChannel_;
                }
            }
        }

        MessageCreateBuilder message = new MessageCreateBuilder();
        if (messageText != null) {
            message.addContent(messageText);
        }
        MessageCreateData messageObject = message.setFiles(filesUpload).build();
        channel.sendMessage(messageObject).queue(msg -> {
            if (pinMessage) msg.pin().queue(Consumers.nop(), BotLogger::catchRestError);
        });
    }

    private static void splitAndSent(String messageText, MessageChannel channel) {
        splitAndSent(messageText, channel, null, null);
    }

    private static void splitAndSent(
            String messageText, MessageChannel channel, List<MessageEmbed> embeds, List<Button> buttons) {
        splitAndSentWithAction(messageText, channel, null, embeds, buttons);
    }

    public static void splitAndSentWithAction(
            String messageText, MessageChannel channel, Consumer<Message> restAction) {
        splitAndSentWithAction(messageText, channel, restAction, null, null);
    }

    public static void splitAndSentWithAction(
            String messageText, MessageChannel channel, List<Button> buttons, Consumer<Message> restAction) {
        splitAndSentWithAction(messageText, channel, restAction, null, buttons);
    }

    private static void splitAndSentWithAction(
            String messageText,
            MessageChannel channel,
            Consumer<Message> restAction,
            List<MessageEmbed> embeds,
            List<Button> buttons) {
        splitAndSentWithAction(messageText, channel, restAction, embeds, buttons, null);
    }

    private static void splitAndSentWithAction(
            String messageText,
            MessageChannel channel,
            Consumer<Message> restAction,
            List<MessageEmbed> embeds,
            List<Button> buttons,
            @Nullable GameMessageType managedType) {
        if (channel == null) {
            return;
        }

        EnglishLeakCounter.check(channel, messageText, buttons);

        if (channel instanceof GuildMessageChannel guildChannel) {
            try {
                if (!guildChannel.canTalk()) {
                    BotLogger.warning(guildChannel.getAsMention() + " Bot missing permission to send messages");
                    return;
                }
            } catch (Exception e) {
                BotLogger.error("Permission check failure for channel: " + guildChannel.getId(), e);
                return;
            }
        }

        List<MessageEmbed> sanitizedEmbeds;
        if (embeds == null) {
            sanitizedEmbeds = Collections.emptyList();
        } else {
            sanitizedEmbeds = embeds.stream().filter(Objects::nonNull).collect(Collectors.toList());
        }

        if (channel instanceof ThreadChannel thread) {
            if (thread.isArchived() && !thread.isLocked()) {
                String txt = messageText;
                List<Button> butts = buttons;
                thread.getManager()
                        .setArchived(false)
                        .queue(
                                (v) -> splitAndSentWithAction(
                                        txt, channel, restAction, sanitizedEmbeds, butts, managedType),
                                BotLogger::catchRestError);
                return;
            } else if (thread.isLocked()) {
                BotLogger.warning("WARNING: Attempting to send a message to locked thread: " + thread.getJumpUrl());
            }
        }

        buttons = sanitizeButtons(buttons, channel);

        String gameName = GameNameService.getGameNameFromChannel(channel);
        if (shouldInjectRules(GameManager.getManagedGame(gameName))) {
            messageText = RulesLinkInjector.inject(messageText);
        }

        String finalMessageText = messageText;
        List<MessageCreateData> objects = getMessageCreateDataObjects(finalMessageText, sanitizedEmbeds, buttons);
        boolean sentAsOneMessage = objects.size() == 1;
        sendMessagesWithRetry(
                channel,
                objects,
                message -> {
                    updateManagedMessages(finalMessageText, message, gameName, managedType, sentAsOneMessage);
                    if (restAction != null) {
                        restAction.accept(message);
                    }
                },
                finalMessageText,
                1);
    }

    private static void updateManagedMessages(
            String text,
            Message message,
            String gameName,
            @Nullable GameMessageType managedType,
            boolean sentAsOneMessage) {
        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        if (text == null || message == null || managedGame == null) return;
        if (SpendSummaries.shouldTag(managedType, sentAsOneMessage)) {
            SpendSummaries.tag(gameName, message, managedGame.getLastModifiedDate());
        }
        boolean turnMessage = isTurnMessage(managedType);
        if (managedGame.isFowMode()) {
            replaceFogTurnMessage(turnMessage, message, managedGame);
            return;
        }

        String id = message.getId();
        long date = managedGame.getLastModifiedDate();

        if (turnMessage) {
            String old = GameMessageManager.replace(gameName, new GameMessage(id, GameMessageType.TURN, date));
            if (old != null) {
                message.getChannel().deleteMessageById(old).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }

        if (managedType == GameMessageType.VISIONARIA) {
            GameMessageManager.replace(gameName, new GameMessage(id, GameMessageType.VISIONARIA, date));
        }
    }

    static boolean isTurnMessage(@Nullable GameMessageType managedType) {
        return managedType == GameMessageType.TURN;
    }

    private static void replaceFogTurnMessage(boolean isTurnMessage, Message message, ManagedGame managedGame) {
        if (!isTurnMessage || !managedGame.isFogQol01()) return;
        MessageChannel channel = message.getChannel();
        GameMessage turnMessage = new GameMessage(
                message.getId(), GameMessageType.TURN, managedGame.getLastModifiedDate(), channel.getId());
        String old = GameMessageManager.replace(managedGame.getName(), turnMessage);
        if (old != null) {
            channel.deleteMessageById(old).queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    public static void sendMessagesWithRetry(
            MessageChannel channel,
            List<MessageCreateData> messageCreateDataList,
            Consumer<Message> successAction,
            String errorHeader,
            int remainingAttempts) {
        if (messageCreateDataList.size() > MAX_MESSAGES_PER_SEND) {
            BotLogger.warning(channel.getAsMention() + " Output of "
                    + StringHelper.pluralize(messageCreateDataList.size(), "message") + " was capped at "
                    + MAX_MESSAGES_PER_SEND + ".");
        }
        List<MessageCreateData> cappedMessages = capMessageCount(messageCreateDataList);
        boolean backlogAware = BacklogTimeouts.appliesTo(channel);
        int lastPosition = cappedMessages.size() - 1;
        for (int queuePosition = 0; queuePosition <= lastPosition; queuePosition++) {
            MessageCreateData messageCreateData = cappedMessages.get(queuePosition);
            if (queuePosition < lastPosition) {
                sendMessageWithRetry(
                        channel,
                        messageCreateData,
                        null,
                        "Failed to send intermediate message",
                        remainingAttempts,
                        queuePosition,
                        backlogAware);
            } else {
                sendMessageWithRetry(
                        channel,
                        messageCreateData,
                        successAction,
                        errorHeader,
                        remainingAttempts,
                        queuePosition,
                        backlogAware);
            }
        }
    }

    static List<MessageCreateData> capMessageCount(List<MessageCreateData> messages) {
        if (messages.size() <= MAX_MESSAGES_PER_SEND) {
            return messages;
        }
        int keptLeadingMessages = MAX_MESSAGES_PER_SEND - 2;
        int omittedMessages = messages.size() - keptLeadingMessages - 1;
        List<MessageCreateData> capped = new ArrayList<>(messages.subList(0, keptLeadingMessages));
        capped.add(new MessageCreateBuilder()
                .addContent("-# Output truncated: " + StringHelper.pluralize(omittedMessages, "message")
                        + " omitted to avoid flooding the channel.")
                .build());
        capped.add(messages.getLast());
        return capped;
    }

    private static long sendTimeoutSecondsForQueuePosition(int queuePosition) {
        return JdaService.DISCORD_REQUEST_TIMEOUT_SECONDS
                + (long) queuePosition * SECONDS_PER_RATE_LIMITED_CHANNEL_MESSAGE;
    }

    private static void sendMessageWithRetry(
            MessageChannel channel,
            MessageCreateData messageCreateData,
            Consumer<Message> successAction,
            String errorHeader,
            int remainingAttempts,
            int queuePosition,
            boolean backlogAware) {
        long timeoutSeconds = backlogAware
                ? BacklogTimeouts.timeoutSeconds(BacklogTimeouts.reserve(channel.getId()))
                : sendTimeoutSecondsForQueuePosition(queuePosition);
        try {
            queueMessageWithRetry(
                    channel,
                    messageCreateData,
                    successAction,
                    errorHeader,
                    remainingAttempts,
                    queuePosition,
                    backlogAware,
                    timeoutSeconds);
        } catch (RuntimeException e) {
            releaseBacklogSlot(channel, backlogAware);
            throw e;
        }
    }

    private static void releaseBacklogSlot(MessageChannel channel, boolean backlogAware) {
        if (backlogAware) {
            BacklogTimeouts.release(channel.getId());
        }
    }

    private static void queueMessageWithRetry(
            MessageChannel channel,
            MessageCreateData messageCreateData,
            Consumer<Message> successAction,
            String errorHeader,
            int remainingAttempts,
            int queuePosition,
            boolean backlogAware,
            long timeoutSeconds) {
        channel.sendMessage(messageCreateData)
                .timeout(timeoutSeconds, TimeUnit.SECONDS)
                .queue(
                        message -> {
                            releaseBacklogSlot(channel, backlogAware);
                            if (successAction != null) {
                                successAction.accept(message);
                            }
                        },
                        error -> {
                            releaseBacklogSlot(channel, backlogAware);
                            if (isIgnorableError(error)) {
                                return;
                            }
                            if (isDiscordServerError(error)) {
                                CircuitBreaker.incrementThresholdCount(
                                        "Discord server error while sending message in channel " + channel.getId());
                            }
                            if (channel.getType() == ChannelType.PRIVATE
                                    && isUserUnreachableByDirectMessageError(error)) {
                                BotLogger.warning("Could not DM user in private channel " + channel.getId() + ": "
                                        + error.getMessage());
                                return;
                            }
                            if (isInvalidComponentEmojiError(error) && hasButtonEmoji(messageCreateData)) {
                                BotLogger.warning(
                                        getRestActionFailureMessage(
                                                channel,
                                                errorHeader + " (retrying without button emoji)",
                                                messageCreateData,
                                                error),
                                        error);
                                sendMessageWithRetry(
                                        channel,
                                        withoutButtonEmoji(messageCreateData),
                                        successAction,
                                        errorHeader,
                                        remainingAttempts,
                                        queuePosition,
                                        backlogAware);
                                return;
                            }
                            boolean shouldRetry = error instanceof ErrorResponseException
                                    && error.getCause() instanceof SocketTimeoutException
                                    && remainingAttempts > 0;
                            if (shouldRetry) {
                                BotLogger.warning(
                                        getRestActionFailureMessage(
                                                channel, errorHeader + " (retrying)", messageCreateData, error),
                                        error);
                                sendMessageWithRetry(
                                        channel,
                                        messageCreateData,
                                        successAction,
                                        errorHeader,
                                        remainingAttempts - 1,
                                        queuePosition,
                                        backlogAware);
                            } else {
                                BotLogger.error(
                                        getRestActionFailureMessage(channel, errorHeader, messageCreateData, error),
                                        error);
                            }
                        });
    }

    public static String getRestActionFailureMessage(
            MessageChannel channel, String errorHeader, MessageCreateData messageCreateData, Throwable error) {
        StringBuilder sb = new StringBuilder();
        sb.append(channel.getAsMention()).append("\nRestAction Failure within MessageHelper.splitAndSentWithAction: ");
        sb.append(errorHeader);
        sb.append("\n```").append(error.getMessage()).append("```");
        if (messageCreateData != null && !isDiscordServerError(error)) {
            sb.append("\nMessageContent: ").append(messageCreateData.getContent());
        }
        return sb.toString();
    }

    /**
     * Send a private message to the player.
     * <p>
     * This implementation does not provide feedback
     *
     * @param player Player to send a message to
     * @param game Active map
     * @param messageText Message to send
     * @return True if the message was sent successfully, false otherwise
     */
    public static boolean sendPrivateMessageToPlayer(Player player, Game game, String messageText) {
        if (player != null && player.getUser() != null && player.getUser().isBot() && !game.isCommunityMode()) {
            return true;
        }
        return sendPrivateMessageToPlayer(player, game, null, messageText, null, null);
    }

    /**
     * Send a private message to the player.
     *
     * @param player Player to send a message to
     * @param game Active map
     * @param feedbackChannel Channel to send feedback to
     * @param messageText Message to send
     * @param failText Feedback if the message failed to send
     * @param successText Feedback if the message successfully sent
     * @return True if the message was send successfully, false otherwise
     */
    public static boolean sendPrivateMessageToPlayer(
            Player player,
            Game game,
            MessageChannel feedbackChannel,
            String messageText,
            String failText,
            String successText) {
        if (messageText == null || messageText.isEmpty()) return true; // blank message counts as a success
        User user = player == null ? null : JdaService.jda.getUserById(player.getUserID());
        if (player == null || (user == null && !TestBedService.isVirtualSeatInTestBed(game, player))) {
            sendMessageToChannel(feedbackChannel, failText);
            return false;
        } else {
            MessageChannel privateChannel = player.getPrivateChannel();
            if (!game.isFowMode()) {
                privateChannel = player.getCardsInfoThread();
            }
            if (privateChannel == null && user == null) {
                sendMessageToChannel(feedbackChannel, failText);
                return false;
            }
            if (privateChannel == null) {
                sendMessageToUser(game.getName() + " " + messageText, user, feedbackChannel, failText);
            } else {
                sendMessageToChannel(privateChannel, messageText);
            }
            sendMessageToChannel(feedbackChannel, successText);
            return true;
        }
    }

    public static boolean privatelyPingPlayerList(List<Player> players, Game game, String message) {
        return privatelyPingPlayerList(players, game, null, message, null, null);
    }

    private static boolean privatelyPingPlayerList(
            List<Player> players,
            Game game,
            MessageChannel feedbackChannel,
            String message,
            String failText,
            String successText) {
        int count = 0;
        for (Player player : players) {
            String playerRepresentation = player.getRepresentationUnfogged();
            boolean success = sendPrivateMessageToPlayer(
                    player, game, feedbackChannel, playerRepresentation + message, failText, successText);
            if (success) count++;
        }
        return count == players.size();
    }

    public static void sendMessageToUser(String messageText, GenericInteractionCreateEvent event) {
        sendMessageToUser(messageText, event.getUser());
    }

    public static void sendMessageToUser(String messageText, User user) {
        sendMessageToUser(messageText, user, null);
    }

    private static void sendMessageToUser(String messageText, User user, @Nullable MessageChannel failureChannel) {
        sendMessageToUser(messageText, user, failureChannel, null);
    }

    private static void sendMessageToUser(
            String messageText, User user, @Nullable MessageChannel failureChannel, @Nullable String failText) {
        if (user == null) {
            return;
        }
        user.openPrivateChannel().queue(channel -> splitAndSent(messageText, channel), error -> {
            BotLogger.warning("Failed to DM user " + user.getId(), error);
            if (failureChannel != null && failText != null) {
                sendMessageToChannel(failureChannel, failText);
            }
        });
    }

    /**
     * @param player Player to send the messageText
     * @param messageText messageText - handles large text ()>1500 chars)
     */
    public static void sendMessageToPlayerCardsInfoThread(@NotNull Player player, String messageText) {
        if (messageText == null || messageText.isEmpty()) {
            return;
        }

        // GET CARDS INFO THREAD
        ThreadChannel threadChannel = player.getCardsInfoThread();

        sendMessageToChannel(threadChannel, messageText);
    }

    public static void sendMessageToPlayerCardsInfoThreadAndPin(
            @NotNull Game game, @NotNull Player player, @NotNull String storedValueKeyPrefix, String messageText) {
        if (messageText == null || messageText.isEmpty()) {
            return;
        }

        sendMessageToPlayerCardsInfoThread(player, messageText);
    }

    public static void sendMessageToPlayerCardsInfoThreadWithButtonsAndPin(
            @NotNull Game game,
            @NotNull Player player,
            @NotNull String storedValueKeyPrefix,
            String messageText,
            List<Button> buttons) {
        if (messageText == null || messageText.isEmpty()) {
            return;
        }

        ThreadChannel threadChannel = player.getCardsInfoThread();
        if (threadChannel == null) {
            return;
        }

        sendMessageToChannelWithButtons(threadChannel, messageText, buttons);
    }

    /**
     * Given a text string and a maximum length, will return a List<String> split by
     * either the max length or the last newline "\n"
     *
     * @param messageText any non-null, non-empty string
     * @param maxLength maximum length, any positive integer
     */
    public static List<String> splitLargeText(String messageText, int maxLength) {
        List<String> texts = new ArrayList<>();
        if (messageText == null || messageText.isEmpty()) return Collections.emptyList();
        int messageLength = messageText.length();
        if (messageLength <= maxLength) return Collections.singletonList(messageText);
        int index = 0;
        while (index < messageLength) {
            String nextChars = messageText.substring(index, Math.min(index + maxLength, messageLength));
            int lastNewLineIndex = nextChars.lastIndexOf('\n') + 1; // number of chars until right after the last \n
            String textToAdd;
            if (lastNewLineIndex > 0) {
                textToAdd = nextChars.substring(0, lastNewLineIndex);
                index += lastNewLineIndex;
            } else {
                textToAdd = nextChars;
                index += nextChars.length();
            }
            texts.add(textToAdd);
            if (index + maxLength > messageLength) {
                texts.add(messageText.substring(index));
                break;
            }
        }
        return texts;
    }

    /**
     * Packs blocks into as few messages as possible without ever splitting one across two of them.
     * A block is whatever the caller does not want broken up - a heading with its notes, or a list
     * item with the bullets nested under it, which Discord renders as a list of their own if they
     * arrive in a message without the line they hang off.
     * <p>
     * A block longer than maxLength on its own cannot be kept whole, and is split by
     * {@link #splitLargeText(String, int)} as a last resort.
     *
     * @param blocks text blocks to pack, in the order they should appear
     * @param maxLength maximum length of each returned message, any positive integer
     */
    public static List<String> packBlocksIntoMessages(List<String> blocks, int maxLength) {
        List<String> messages = new ArrayList<>();
        if (blocks == null || blocks.isEmpty()) return messages;
        StringBuilder message = new StringBuilder();
        for (String block : blocks) {
            if (block == null || block.isEmpty()) continue;
            if (message.length() + block.length() > maxLength && !message.isEmpty()) {
                messages.add(message.toString());
                message.setLength(0);
            }
            if (block.length() > maxLength) {
                // splitLargeText can trail an empty part, and Discord rejects an empty message.
                for (String part : splitLargeText(block, maxLength)) {
                    if (!part.isEmpty()) messages.add(part);
                }
                continue;
            }
            message.append(block);
        }
        if (!message.isEmpty()) {
            messages.add(message.toString());
        }
        return messages;
    }

    /**
     * @message Message to send - can be large or null/empty
     * @embeds List of MessageEmbed - will truncate after the first 5
     * @buttons List of Button - can be large or null/empty
     *          <p>
     *          </p>
     *          Example of use:
     *
     *          <pre>
     * {@code
     * for (MessageCreateData messageData : getMessageObject(message, embeds, buttons)) {
     * channel.sendMessage(messageData).queue(Consumers.nop(), BotLogger::catchRestError);
     * }
     * }
     * </pre>
     */
    private static List<MessageCreateData> getMessageCreateDataObjects(
            String message, List<MessageEmbed> embeds, List<Button> buttons) {
        List<MessageCreateData> messageCreateDataList = new ArrayList<>();

        List<List<ActionRow>> partitionedButtons = getPartitionedButtonLists(buttons);
        Iterator<List<ActionRow>> buttonIterator = partitionedButtons.iterator();

        List<List<MessageEmbed>> partitionedEmbeds = getPartitionedEmbedLists(embeds);
        Iterator<List<MessageEmbed>> embedsIterator = partitionedEmbeds.iterator();

        List<String> messageList = splitLargeText(message, 2000);
        Iterator<String> messageIterator = messageList.iterator();

        while (messageIterator.hasNext()) {
            String smallMessage = messageIterator.next();

            // More messages exists, so just frontload the plain messages
            if (messageIterator.hasNext()
                    && smallMessage != null
                    && !smallMessage.trim().isEmpty()) {
                messageCreateDataList.add(
                        new MessageCreateBuilder().addContent(smallMessage).build());

                // We are at the last message, so try and add the first row of buttons
            } else if (!messageIterator.hasNext()
                    && smallMessage != null
                    && !smallMessage.trim().isEmpty()) {
                MessageCreateBuilder messageCreateBuilder = new MessageCreateBuilder();
                messageCreateBuilder.addContent(smallMessage);

                // add first set of embeds if it exists
                if (embedsIterator.hasNext()) {
                    List<MessageEmbed> messageEmbeds = embedsIterator.next();
                    if (messageEmbeds != null && !messageEmbeds.isEmpty()) {
                        messageCreateBuilder.addEmbeds(messageEmbeds);
                    }
                }

                // add first row of buttons if it exists AND there are no more embeds
                if (buttonIterator.hasNext() && !embedsIterator.hasNext()) {
                    List<ActionRow> actionRows = buttonIterator.next();
                    if (actionRows != null && !actionRows.isEmpty()) {
                        messageCreateBuilder.addComponents(actionRows);
                    }
                }
                messageCreateDataList.add(messageCreateBuilder.build());
            }
        }

        // ADD REMAINING EMBEDS IF THEY EXIST
        while (embedsIterator.hasNext()) {
            List<MessageEmbed> messageEmbeds = embedsIterator.next();
            MessageCreateBuilder messageCreateBuilder = new MessageCreateBuilder();
            if (messageEmbeds != null && !messageEmbeds.isEmpty()) {
                messageCreateBuilder.addEmbeds(messageEmbeds);
            } else {
                break;
            }

            // Add the first set of buttons if we're done with embeds
            if (buttonIterator.hasNext() && !embedsIterator.hasNext()) {
                List<ActionRow> actionRows = buttonIterator.next();
                if (actionRows != null && !actionRows.isEmpty()) {
                    messageCreateBuilder.addComponents(actionRows);
                }
            }
            messageCreateDataList.add(messageCreateBuilder.build());
        }

        // ADD REMAINING BUTTONS IF THEY EXIST
        while (buttonIterator.hasNext()) {
            List<ActionRow> actionRows = buttonIterator.next();
            if (actionRows != null && !actionRows.isEmpty()) {
                messageCreateDataList.add(
                        new MessageCreateBuilder().addComponents(actionRows).build());
            }
        }

        for (MessageCreateData mcd : messageCreateDataList) {
            if (mcd != null) {
                mcd.getContent();
                continue;
            }
            StringBuilder error = new StringBuilder("MessageCreateData is invalid for arguments: \n");
            int cutoff = message.indexOf('\n');
            error.append("> Message: ")
                    .append(cutoff == -1 ? message : message.substring(0, cutoff))
                    .append("...\n");
            error.append("> Buttons:\n");
            for (Button b : buttons) {
                error.append("> - id:`").append(b.getCustomId()).append('`');
            }
            BotLogger.error(error.toString(), null);
            break;
        }
        return messageCreateDataList;
    }

    public static List<MessageCreateData> getMessageCreateDataObjects(String message, List<Button> buttons) {
        return getMessageCreateDataObjects(message, null, buttons);
    }

    public static List<List<ActionRow>> getPartitionedButtonLists(List<Button> buttons) {
        List<List<ActionRow>> partitionedButtonRows = new ArrayList<>();
        try {
            buttons.removeIf(Objects::isNull);
        } catch (Exception e) {
            // Do nothing
        }
        if (buttons == null || buttons.isEmpty()) return partitionedButtonRows;

        List<List<Button>> partitions = ListUtils.partition(buttons, 5);
        List<ActionRow> buttonRows = new ArrayList<>();
        for (List<Button> partition : partitions) {
            buttonRows.add(ActionRow.of(partition));
        }
        partitionedButtonRows = ListUtils.partition(buttonRows, 5);
        return partitionedButtonRows;
    }

    public static List<List<MessageEmbed>> getPartitionedEmbedLists(List<MessageEmbed> embeds) {
        if (embeds == null) {
            return new ArrayList<>();
        }
        if (embeds.isEmpty()) {
            return new ArrayList<>();
        }
        embeds = embeds.stream().filter(Objects::nonNull).collect(Collectors.toList());

        int characterLimit = 6000;
        int currentChars = 0;
        List<MessageEmbed> currentList = new ArrayList<>();
        List<List<MessageEmbed>> partition = new ArrayList<>();
        for (MessageEmbed embed : embeds) {
            int len = embed.getLength();
            if (currentChars + len > characterLimit || currentList.size() == 8) {
                partition.add(currentList);
                currentList = new ArrayList<>();
                currentChars = 0;
            }
            currentChars += len;
            currentList.add(embed);
        }
        if (!currentList.isEmpty()) partition.add(currentList);
        return partition;
    }

    public static void sendMessageToThread(
            MessageChannel channel, Msg title, SupportedLanguage language, List<String> blocks) {
        String threadName = title.build(SupportedLanguage.EN);
        if (language == SupportedLanguage.EN || blocks == null || blocks.isEmpty()) {
            sendMessageToThread(channel, threadName, blocks);
            return;
        }
        List<String> translated = new ArrayList<>();
        translated.add("## " + title.build(language) + "\n");
        translated.addAll(blocks);
        sendMessageToThread(channel, threadName, translated);
    }

    public static void sendMessageToThread(MessageChannel channel, Msg title, SupportedLanguage language, String body) {
        String threadName = title.build(SupportedLanguage.EN);
        String message = language == SupportedLanguage.EN || body == null || body.isEmpty()
                ? body
                : "## " + title.build(language) + "\n" + body;
        sendMessageToThread(channel, threadName, message);
    }

    public static void sendMessageToThread(MessageChannel channel, String threadName, String messageToSend) {
        if (channel instanceof MessageChannelUnion union) {
            sendMessageToThread(union, threadName, messageToSend);
        } else {
            messageToSend = "Something went wrong trying to send this to a thread! Sorry!\n" + messageToSend;
            sendMessageToChannel(channel, messageToSend);
        }
    }

    public static void sendMessageToThread(MessageChannelUnion channel, String threadName, String messageToSend) {
        if (channel == null
                || threadName == null
                || messageToSend == null
                || threadName.isEmpty()
                || messageToSend.isEmpty()) return;
        if (channel instanceof TextChannel) {
            channel.asTextChannel()
                    .createThreadChannel(DiscordThreadUtility.fitThreadName(threadName))
                    .setAutoArchiveDuration(AutoArchiveDuration.TIME_1_HOUR)
                    .queueAfter(500, TimeUnit.MILLISECONDS, t -> sendMessageToChannel(t, messageToSend));
        } else if (channel instanceof ThreadChannel) {
            sendMessageToChannel(channel, messageToSend);
        }
    }

    /**
     * Sends blocks to a thread, packed into as few messages as possible without splitting a block
     * across two of them. Use this over the String overload whenever the text has units - such as
     * a bullet and the bullets nested under it - that have to arrive in the same message.
     */
    public static void sendMessageToThread(MessageChannelUnion channel, String threadName, List<String> blocks) {
        if (channel == null || threadName == null || threadName.isEmpty()) return;
        List<String> messages = packBlocksIntoMessages(blocks, 2000);
        if (messages.isEmpty()) return;
        if (channel instanceof TextChannel) {
            channel.asTextChannel()
                    .createThreadChannel(DiscordThreadUtility.fitThreadName(threadName))
                    .setAutoArchiveDuration(AutoArchiveDuration.TIME_1_HOUR)
                    .queueAfter(
                            500,
                            TimeUnit.MILLISECONDS,
                            t -> messages.forEach(message -> sendMessageToChannel(t, message)));
        } else if (channel instanceof ThreadChannel) {
            messages.forEach(message -> sendMessageToChannel(channel, message));
        }
    }

    public static void sendMessageToThread(MessageChannel channel, String threadName, List<String> blocks) {
        if (channel instanceof MessageChannelUnion union) {
            sendMessageToThread(union, threadName, blocks);
        } else {
            sendMessageToChannel(channel, "Something went wrong trying to send this to a thread! Sorry!");
            packBlocksIntoMessages(blocks, 2000).forEach(message -> sendMessageToChannel(channel, message));
        }
    }

    public static void sendMessageEmbedsToThread(
            MessageChannelUnion channel, String threadName, List<MessageEmbed> embeds) {
        if (channel == null || threadName == null || embeds == null || threadName.isEmpty() || embeds.isEmpty()) {
            return;
        }
        if (channel instanceof TextChannel) {
            channel.asTextChannel()
                    .createThreadChannel(DiscordThreadUtility.fitThreadName(threadName))
                    .setAutoArchiveDuration(AutoArchiveDuration.TIME_1_HOUR)
                    .queueAfter(
                            500,
                            TimeUnit.MILLISECONDS,
                            t -> sendMessageToChannelWithEmbeds(t, null, embeds),
                            error -> BotLogger.error(
                                    "Error creating thread channel: " + threadName + " in channel: "
                                            + channel.getAsMention(),
                                    error));
        } else if (channel instanceof ThreadChannel thread) {
            if (embeds.size() > 8 && thread.getParentChannel() instanceof TextChannel chan) {
                chan.createThreadChannel(DiscordThreadUtility.fitThreadName(threadName))
                        .setAutoArchiveDuration(AutoArchiveDuration.TIME_1_HOUR)
                        .queueAfter(
                                500,
                                TimeUnit.MILLISECONDS,
                                t -> {
                                    sendMessageToChannelWithEmbeds(t, null, embeds);
                                    sendMessageToChannel(
                                            channel,
                                            "Redirected your results to the following thread: " + t.getJumpUrl());
                                },
                                error -> BotLogger.error(
                                        "Error creating thread channel: " + threadName + " in channel: "
                                                + chan.getAsMention(),
                                        error));

            } else {
                sendMessageToChannelWithEmbeds(channel, null, embeds);
            }
        }
    }

    public static void sendMessageEmbedsToCardsInfoThread(Player player, String message, List<MessageEmbed> embeds) {
        ThreadChannel channel = player.getCardsInfoThread();
        if (embeds == null || embeds.isEmpty()) {
            return;
        }
        sendMessageToChannelWithEmbeds(channel, message, embeds);
    }

    public static List<Button> sanitizeButtons(List<Button> buttons, MessageChannel channel) {
        if (buttons == null) return null;
        List<Button> newButtons = new ArrayList<>();
        List<String> goodButtonIDs = new ArrayList<>();
        List<String> badButtonIDsAndReason = new ArrayList<>();
        for (Button button : buttons) {
            if (button == null) continue;
            if (button.getCustomId() == null && button.getStyle() != ButtonStyle.LINK) continue;

            // REMOVE DUPLICATE IDs
            if (goodButtonIDs.contains(button.getCustomId())) {
                badButtonIDsAndReason.add("Button:  " + button.getCustomId() + "\n Label:  " + button.getLabel()
                        + "\n Error:  Duplicate ID");
                continue;
            }
            goodButtonIDs.add(button.getCustomId());

            // REMOVE EMOJIS IF BOT CAN'T SEE IT
            if (button.getEmoji() instanceof CustomEmoji emoji
                    && !ApplicationEmojiService.isValidAppEmoji(emoji)
                    && JdaService.jda.getEmojiById(emoji.getId()) == null) {
                String label = button.getLabel();
                if (label.isBlank()) {
                    label = String.format(":%s:", emoji.getName());
                }
                badButtonIDsAndReason.add("Button:  " + ButtonHelper.getButtonRepresentation(button)
                        + "\n Error:  Emoji Not Found in Cache: " + emoji.getName() + " " + emoji.getId());
                button = Button.of(button.getStyle(), button.getCustomId(), label);
            }
            if (button.getEmoji() instanceof UnicodeEmoji emoji
                    && StringUtils.countMatches(emoji.getAsCodepoints(), "+")
                            > 4) { // TODO: something better than (plus_sign_count > 4)
                String label = button.getLabel();
                if (label.isBlank()) {
                    label = String.format(":%s:", emoji.getName());
                }
                badButtonIDsAndReason.add("Button:  " + ButtonHelper.getButtonRepresentation(button)
                        + "\n Error:  Bad Unicode Emoji: " + emoji.getName());
                button = Button.of(button.getStyle(), button.getCustomId(), label);
            }
            newButtons.add(button);
        }

        // REPORT BAD BUTTONS
        if (!badButtonIDsAndReason.isEmpty()) {
            StringBuilder sb = new StringBuilder(channel.getAsMention());
            sb.append(" Bad Buttons detected and sanitized:\n");
            for (String error : badButtonIDsAndReason) {
                sb.append("```\n");
                sb.append(error);
                sb.append("\n```");
            }
            BotLogger.warning(sb.toString());
        }
        return newButtons;
    }

    static boolean shouldInjectRules(ManagedGame managedGame) {
        return managedGame != null
                && managedGame.isInjectRules()
                && !managedGame.isFowMode()
                && Lang.of(managedGame).isEnglish();
    }
}
