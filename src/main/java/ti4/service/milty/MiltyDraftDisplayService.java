package ti4.service.milty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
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
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.draft.DraftMessages;

@UtilityClass
public class MiltyDraftDisplayService {

    public void updateDraftInformation(
            GenericInteractionCreateEvent event, MiltyDraftManager manager, Game game, String category) {
        MessageChannel channel = game.getMainGameChannel();
        if (channel == null) return;

        getMessageHistory(event, channel).queue(editDraftInfo(manager, game, category), BotLogger::catchRestError);
    }

    public void repostDraftInformation(MiltyDraftManager manager, Game game) {
        MessageChannel channel = game.getMainGameChannel();
        if (channel == null) return;
        if (manager.getSlices().isEmpty()) {
            MessageHelper.sendMessageToChannel(channel, Msg.of("setup.draft.noSlices"), game);
            return;
        }

        String draftSummary = manager.getOverallSummaryString(game);
        MiltyDraftHelper.generateAndPostSlices(game);
        MessageHelper.sendMessageToChannel(channel, draftSummary);
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, DraftMessages.Heading.SLICES.text(game), manager.getSliceButtons());
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, DraftMessages.Heading.FACTIONS.text(game), manager.getFactionButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel, DraftMessages.Heading.POSITION.text(game), manager.getPositionButtons());
        pingCurrentDraftPlayer(manager, game, true);
    }

    public void pingCurrentDraftPlayer(MiltyDraftManager manager, Game game, boolean clearOldButtons) {
        Player p = manager.getCurrentDraftPlayer(game);
        String msg = DraftMessages.prompt(game, p);

        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.gray("showMiltyDraft", Msg.of("setup.draft.reprint.button"), Lang.of(game)));
        buttons.add(Buttons.blue("miltyFactionInfo_remaining", Msg.of("setup.draft.remaining.button"), Lang.of(game)));
        buttons.add(Buttons.blue("miltyFactionInfo_picked", Msg.of("setup.draft.picked.button"), Lang.of(game)));
        buttons.add(Buttons.blue("miltyFactionInfo_all", Msg.of("setup.draft.all.button"), Lang.of(game)));
        buttons = MessageHelper.addUndoButtonToList(buttons, game.getName());

        MessageChannel channel = game.getMainGameChannel();
        if (channel == null) return;
        Consumer<Message> func = clearOldPingsAndButtonsFunc(true, clearOldButtons);
        MessageHelper.splitAndSentWithAction(msg, channel, buttons, func);
    }

    // -----------------------------------------------------------------------------------
    // Private Helper Functions
    // -----------------------------------------------------------------------------------

    private static MessageRetrieveAction getMessageHistory(
            GenericInteractionCreateEvent event, MessageChannel channel) {
        if (event != null && event.getMessageChannel() == channel && event instanceof ButtonInteractionEvent bEvent) {
            return channel.getHistoryAround(bEvent.getMessage(), 10);
        }
        return channel.getHistoryAround(channel.getLatestMessageIdLong(), 100);
    }

    private Consumer<MessageHistory> editDraftInfo(MiltyDraftManager manager, Game game, String category) {
        Predicate<String> isCategory = txt -> switch (category) {
            case "slice" -> DraftMessages.Heading.SLICES.matches(txt);
            case "faction" -> DraftMessages.Heading.FACTIONS.matches(txt);
            case "order" -> DraftMessages.Heading.POSITION.matches(txt);
            default -> false;
        };
        List<Button> categoryButtons = switch (category) {
            case "slice" -> manager.getSliceButtons();
            case "faction" -> manager.getFactionButtons(Lang.of(game));
            case "order" -> manager.getPositionButtons();
            default -> Collections.emptyList();
        };
        String newSummary = manager.getOverallSummaryString(game);
        return hist -> {
            boolean summaryDone = false, categoryDone = false, sliceImgDone = false;
            for (Message msg : hist.getRetrievedHistory()) {
                if (!msg.getAuthor().getId().equals(JdaService.getBotId())) continue;
                String txt = msg.getContentRaw();

                if (!summaryDone && DraftMessages.Heading.SUMMARY.matches(txt)) {
                    summaryDone = true;
                    editMessage(msg, newSummary, null);
                }

                if (!categoryDone && isCategory.test(txt)) {
                    categoryDone = true;
                    editMessage(msg, null, categoryButtons);
                }

                if (!sliceImgDone && messageIsSliceImg(msg)) {
                    sliceImgDone = true;
                    FileUpload newImg = MiltyDraftHelper.generateImage(game);
                    msg.editMessageAttachments(newImg).queue(Consumers.nop(), BotLogger::catchRestError);
                }
            }
        };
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

    private static boolean messageIsSliceImg(Message m) {
        if (!m.getAttachments().isEmpty()) {
            for (Attachment atch : m.getAttachments()) {
                if (atch.getFileName().contains("_miltydraft")) {
                    return true;
                }
            }
        }
        return false;
    }

    /** This method is assumed to ONLY run as a callback on player ping. Therefore, all found pings will be removed */
    private void clearHistMessages(MessageHistory hist, boolean clearFirstPing, boolean clearOldDraftInfo) {
        boolean removePings = clearFirstPing;
        boolean removeImages = false;
        boolean removeSummary = false;
        boolean removeSliceMsgs = false;
        boolean removeFactionMsgs = false;
        boolean removePositionMsgs = false;
        for (Message msg : hist.getRetrievedHistory()) {
            if (!msg.getAuthor().getId().equals(JdaService.getBotId())) continue;
            String msgTxt = msg.getContentRaw();
            if (msg.getComponentTree().findAll(Button.class).stream()
                    .anyMatch(button -> "showMiltyDraft".equals(button.getCustomId()))) {
                if (removePings) msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                removePings = true;
            }

            if (clearOldDraftInfo && DraftMessages.Heading.SUMMARY.matches(msgTxt)) {
                if (removeSummary) msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                removeSummary = true;
            }
            if (clearOldDraftInfo && DraftMessages.Heading.SLICES.matches(msgTxt)) {
                if (removeSliceMsgs) msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                removeSliceMsgs = true;
            }
            if (clearOldDraftInfo && DraftMessages.Heading.FACTIONS.matches(msgTxt)) {
                if (removeFactionMsgs) msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                removeFactionMsgs = true;
            }
            if (clearOldDraftInfo && DraftMessages.Heading.POSITION.matches(msgTxt)) {
                if (removePositionMsgs) msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                removePositionMsgs = true;
            }
            if (clearOldDraftInfo && messageIsSliceImg(msg)) {
                if (removeImages) msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                removeImages = true;
            }
        }
    }

    private Consumer<Message> clearOldPingsAndButtonsFunc(boolean clearFirstPing, boolean clearOldDraftInfo) {
        return msg -> msg.getChannel()
                .getHistoryBefore(msg, 100)
                .queue(hist -> clearHistMessages(hist, clearFirstPing, clearOldDraftInfo), BotLogger::catchRestError);
    }
}
