package ti4.service.draft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Message.Attachment;
import net.dv8tion.jda.api.entities.MessageHistory;
import net.dv8tion.jda.api.entities.MessageHistory.MessageRetrieveAction;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.JdaService;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

@UtilityClass
public class PublicDraftInfoService {

    public static void send(
            DraftManager draftManager,
            List<String> playerOrder,
            String currentPlayer,
            String nextPlayer,
            List<Button> extraButtons) {

        Game game = draftManager.getGame();
        MessageChannel channel = game.getMainGameChannel();
        if (channel == null) return;

        List<String> clearOldAttachments = new ArrayList<>();

        for (Draftable d : draftManager.getDraftables()) {
            String uniqueKey = game.getName() + "_" + d.getType().toString().toLowerCase();
            FileUpload uploadedImage = d.generateSummaryImage(draftManager, uniqueKey, null);
            if (uploadedImage != null) {
                clearOldAttachments.add(uniqueKey);
                MessageHelper.sendFileUploadToChannel(channel, uploadedImage);
            }
        }

        String draftSummary = getSummary(draftManager, playerOrder, currentPlayer, nextPlayer);
        MessageHelper.sendMessageToChannel(channel, draftSummary);

        List<String> clearOldHeaders = new ArrayList<>();

        for (Draftable d : draftManager.getDraftables()) {
            String draftableHeader = getSectionHeader(DraftMessages.category(game, d));
            List<Button> buttons = new ArrayList<>(getDraftButtons(draftManager, d));

            clearOldHeaders.add(draftableHeader);
            MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(channel, draftableHeader, buttons);
        }

        // Clean up old messages, buttons, images, pings
        // Ping the current player
        pingCurrentPlayer(draftManager, currentPlayer, clearOldHeaders, clearOldAttachments, extraButtons);
    }

    public static void edit(
            GenericInteractionCreateEvent event,
            DraftManager draftManager,
            List<String> playerOrder,
            String currentPlayer,
            String nextPlayer,
            DraftableType draftableType) {

        Game game = draftManager.getGame();
        MessageChannel channel = game.getMainGameChannel();
        if (channel == null) return;

        String draftSummary = getSummary(draftManager, playerOrder, currentPlayer, nextPlayer);

        getMessageHistory(event, channel)
                .queue(editDraftInfo(draftManager, draftableType, draftSummary), BotLogger::catchRestError);
    }

    public static void pingCurrentPlayer(
            DraftManager draftManager,
            String currentPlayerUserID,
            List<String> clearMessageHeaders,
            List<String> clearAttachments,
            List<Button> extraButtons) {
        Game game = draftManager.getGame();
        Player p = game.getPlayer(currentPlayerUserID);
        String msg = DraftMessages.prompt(game, p);

        List<Button> buttons = new ArrayList<>(extraButtons != null ? extraButtons : List.of());
        buttons = MessageHelper.addUndoButtonToList(buttons, game.getName());

        MessageChannel channel = game.getMainGameChannel();
        if (channel == null) return;
        Consumer<Message> clearOldFunc = clearOldPingsAndButtonsFunc(true, clearMessageHeaders, clearAttachments);
        MessageHelper.splitAndSentWithAction(msg, channel, buttons, clearOldFunc);
    }

    // Produce button message

    private List<Button> getDraftButtons(DraftManager draftManager, Draftable draftable) {
        List<DraftChoice> allDraftChoices = draftable.getAllDraftChoices();
        List<Button> buttons = new ArrayList<>();
        for (DraftChoice choice : allDraftChoices) {
            // Skip this choice if someone already has it.
            if (!draftManager
                    .getPlayersWithChoiceKey(draftable.getType(), choice.choiceKey())
                    .isEmpty()) {
                continue;
            }

            buttons.add(DraftMessages.choiceButton(draftManager.getGame(), choice));
        }

        // Append custom buttons
        buttons.addAll(draftable.getCustomChoiceButtons(null, Lang.of(draftManager.getGame())));

        return buttons;
    }

    // Summary generation

    private static String getSummary(
            DraftManager draftManager, List<String> playerOrder, String currentPlayer, String nextPlayer) {
        Game game = draftManager.getGame();
        List<Draftable> draftables = draftManager.getDraftables();
        int padding = String.format("%s", playerOrder.size()).length() + 1;
        List<String> skippedPlayerIds = new ArrayList<>();

        Map<DraftableType, DraftChoice> defaultChoices = draftables.stream()
                .collect(HashMap::new, (m, d) -> m.put(d.getType(), d.getNothingPickedChoice()), Map::putAll);

        StringBuilder sb = new StringBuilder(DraftMessages.Heading.SUMMARY.text(game));
        int pickNum = 1;
        for (String userId : playerOrder) {
            Player player = game.getPlayer(userId);
            PlayerDraftState picks = draftManager.getPlayerStates().get(userId);
            if (player == null || picks == null) {
                skippedPlayerIds.add(userId);
                continue;
            }

            sb.append("\n> `").append(Helper.leftpad(pickNum + ".", padding)).append("` ");
            StringBuilder bulletSummary = new StringBuilder();
            for (Draftable draftable : draftables) {
                List<String> longChoiceNames = new ArrayList<>();
                if (picks.getPicks().containsKey(draftable.getType())) {
                    List<DraftChoice> draftablePicks = picks.getPicks().get(draftable.getType());
                    for (DraftChoice choice : draftablePicks) {
                        if (choice.identifyingEmoji() != null) {
                            sb.append(choice.identifyingEmoji());
                        } else {
                            longChoiceNames.add(DraftMessages.choice(game, choice));
                        }
                    }
                } else if (defaultChoices.containsKey(draftable.getType())) {
                    DraftChoice noChoice = defaultChoices.get(draftable.getType());
                    if (noChoice.identifyingEmoji() != null) {
                        sb.append(noChoice.identifyingEmoji());
                    }
                    // Skip adding anything if no default emoji
                }

                if (!longChoiceNames.isEmpty()) {
                    bulletSummary
                            .append("- ")
                            .append(DraftMessages.category(game, draftable))
                            .append(": ")
                            .append(System.lineSeparator())
                            .append("  - ");
                    bulletSummary.append(String.join(System.lineSeparator() + "  - ", longChoiceNames));
                }
            }

            if (userId.equals(nextPlayer)) sb.append("*");
            if (userId.equals(currentPlayer)) sb.append("**__");
            sb.append(player.getUserName());
            if (userId.equals(currentPlayer))
                sb.append("   <- " + Texts.getBean().render(Msg.of("setup.draft.current"), Lang.of(game), game));
            if (userId.equals(nextPlayer))
                sb.append("   <- " + Texts.getBean().render(Msg.of("setup.draft.next"), Lang.of(game), game));
            if (userId.equals(currentPlayer)) sb.append("__**");
            if (userId.equals(nextPlayer)) sb.append("*");

            pickNum++;
        }

        if (!skippedPlayerIds.isEmpty()) {
            BotLogger.warning("Skipping stale public draft summary entries for game `"
                    + game.getName()
                    + "`: "
                    + String.join(", ", skippedPlayerIds));
        }
        return sb.toString();
    }

    private static String getSectionHeader(String displayName) {
        return "__**" + displayName.toUpperCase(java.util.Locale.ROOT) + ":**__";
    }

    // Edit previous messages

    private static MessageRetrieveAction getMessageHistory(
            GenericInteractionCreateEvent event, MessageChannel channel) {
        if (event != null && event.getMessageChannel() == channel && event instanceof ButtonInteractionEvent bEvent) {
            return channel.getHistoryAround(bEvent.getMessage(), 15);
        }
        return channel.getHistoryAround(channel.getLatestMessageIdLong(), 100);
    }

    private Consumer<MessageHistory> editDraftInfo(
            DraftManager draftManager, DraftableType draftableType, String newSummary) {
        Map<String, List<Button>> buttonsByHeader = new HashMap<>();
        for (Draftable draftable : draftablesToRefresh(draftManager, draftableType)) {
            buttonsByHeader.put(
                    getSectionHeader(DraftMessages.category(draftManager.getGame(), draftable)),
                    new ArrayList<>(getDraftButtons(draftManager, draftable)));
        }

        // Images are good place for representing several elements of the draft state.
        // Assume they're not siloed to any draftable, and always try to do them all.
        Map<String, FileUpload> updateImageKeys = new HashMap<>();
        for (Draftable d : draftManager.getDraftables()) {
            String key = draftManager.getGame().getName() + "_"
                    + d.getType().toString().toLowerCase();
            FileUpload fileUpload = d.generateSummaryImage(draftManager, key, null);
            if (fileUpload != null) {
                updateImageKeys.put(key, fileUpload);
            }
        }

        return hist -> {
            boolean summaryDone = false;
            for (Message msg : hist.getRetrievedHistory()) {
                if (!msg.getAuthor().getId().equals(JdaService.getBotId())) continue;
                String txt = msg.getContentRaw();

                if (!summaryDone && DraftMessages.Heading.SUMMARY.matches(txt)) {
                    summaryDone = true;
                    editMessage(msg, newSummary, null);
                }

                List<Button> draftableButtons = buttonsByHeader.remove(txt);
                if (draftableButtons != null) {
                    editMessage(msg, null, draftableButtons);
                }

                if (!updateImageKeys.isEmpty()) {
                    for (Attachment atch : msg.getAttachments()) {
                        String keyDone = null;
                        for (Map.Entry<String, FileUpload> entry : updateImageKeys.entrySet()) {
                            String uniqueKey = entry.getKey();
                            if (atch.getFileName().contains(uniqueKey)) {
                                keyDone = uniqueKey;
                                FileUpload draftableImage = entry.getValue();
                                msg.editMessageAttachments(draftableImage)
                                        .queue(Consumers.nop(), BotLogger::catchRestError);
                                break;
                            }
                        }
                        if (keyDone != null) {
                            updateImageKeys.remove(keyDone);
                        }
                    }
                }
            }
        };
    }

    private List<Draftable> draftablesToRefresh(DraftManager draftManager, DraftableType draftableType) {
        if (draftableType == null) {
            return draftManager.getDraftables();
        }
        Draftable draftable = draftManager.getDraftable(draftableType);
        if (draftable == null) {
            throw new IllegalArgumentException("No draftable of type " + draftableType + " found");
        }
        return List.of(draftable);
    }

    private void editMessage(Message msg, String newMessage, List<Button> newButtons) {
        List<MessageTopLevelComponent> newComponents = new ArrayList<>();
        if (newButtons != null) {
            List<List<Button>> partitioned = new ArrayList<>(ListUtils.partition(newButtons, 5));
            List<ActionRow> newRows = partitioned.stream().map(ActionRow::of).toList();
            newComponents.addAll(newRows);
        }

        if (newMessage != null && newButtons != null)
            msg.editMessage(newMessage).setComponents(newComponents).queue(Consumers.nop(), BotLogger::catchRestError);
        else if (newMessage != null) msg.editMessage(newMessage).queue(Consumers.nop(), BotLogger::catchRestError);
        else if (newButtons != null)
            msg.editMessageComponents(newComponents).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    // Clear previous

    /**
     * This method is assumed to ONLY run as a callback on player ping. Therefore,
     * all found pings will be removed
     */
    private void clearHistMessages(
            MessageHistory hist,
            boolean clearFirstPing,
            List<String> clearMessageHeaders,
            List<String> clearAttachments) {
        boolean removePings = clearFirstPing;
        Iterable<String> removeHeaders = new HashSet<>(clearMessageHeaders != null ? clearMessageHeaders : List.of());
        Iterable<String> removeAttachments = new HashSet<>(clearAttachments != null ? clearAttachments : List.of());
        Set<String> seenHeader = new HashSet<>();
        Set<String> seenAttachment = new HashSet<>();
        for (Message msg : hist.getRetrievedHistory()) {
            if (!msg.getAuthor().getId().equals(JdaService.getBotId())) continue;
            String msgTxt = msg.getContentRaw();
            if (msg.getComponentTree().findAll(Button.class).stream()
                    .anyMatch(button -> "jwds_psd_reprintdraft".equals(button.getCustomId()))) {
                if (removePings) msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                removePings = true;
            }

            for (String header : removeHeaders) {
                if (msgTxt.startsWith(header)) {
                    if (seenHeader.contains(header)) {
                        msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                    } else {
                        seenHeader.add(header);
                    }
                    break;
                }
            }

            if (DraftMessages.Heading.SUMMARY.matches(msgTxt)) {
                if (seenHeader.contains(DraftMessages.Heading.SUMMARY.name())) {
                    msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                } else {
                    seenHeader.add(DraftMessages.Heading.SUMMARY.name());
                }
            }

            for (Attachment atch : msg.getAttachments()) {
                for (String attachName : removeAttachments) {
                    if (atch.getFileName().contains(attachName)) {
                        if (seenAttachment.contains(attachName)) {
                            msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                        } else {
                            seenAttachment.add(attachName);
                        }
                        break;
                    }
                }
            }
        }
    }

    private Consumer<Message> clearOldPingsAndButtonsFunc(
            boolean clearFirstPing, List<String> clearMessageHeaders, List<String> clearAttachments) {
        return msg -> msg.getChannel()
                .getHistoryBefore(msg, 100)
                .queue(
                        hist -> clearHistMessages(hist, clearFirstPing, clearMessageHeaders, clearAttachments),
                        BotLogger::catchRestError);
    }
}
