package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper.ACStatus;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;

public final class NewStuffHelper {

    public static List<Button> buttonPagination(List<Button> allButtons, String prefixID, int pageNum) {
        return buttonPagination(allButtons, prefixID, pageNum, SupportedLanguage.EN);
    }

    public static List<Button> buttonPagination(
            List<Button> allButtons, String prefixID, int pageNum, SupportedLanguage lang) {
        return buttonPagination(allButtons, null, prefixID, 25, pageNum, false, lang);
    }

    /**
     *
     * @param allButtons
     * @param prefixID
     * @param allottedSpace
     * @param pageNum
     * @return Page of buttons, with 2 additional "back" and "forward" buttons. Additional buttons are formatted like "prefixId_page1"
     */
    public static List<Button> buttonPagination(
            List<Button> allButtons,
            List<Button> extraButtons,
            String prefixID,
            int allottedSpace,
            int pageNum,
            boolean deleteButton) {
        return buttonPagination(
                allButtons, extraButtons, prefixID, allottedSpace, pageNum, deleteButton, SupportedLanguage.EN);
    }

    public static List<Button> buttonPagination(
            List<Button> allButtons,
            List<Button> extraButtons,
            String prefixID,
            int allottedSpace,
            int pageNum,
            boolean deleteButton,
            SupportedLanguage lang) {
        if (deleteButton) allottedSpace--;
        if (extraButtons != null) allottedSpace -= extraButtons.size();

        if (allottedSpace < allButtons.size()) {
            if (allottedSpace < 3) {
                // This shouldn't ever happen as I don't really expect to ever see more than 7 other buttons,
                // which means allotted space should always be >= 18
                return Collections.emptyList();
            }
            List<List<Button>> paginated = ListUtils.partition(allButtons, allottedSpace - 2);
            int maxPage = paginated.size() - 1;
            if (pageNum < 0) pageNum = 0;
            if (pageNum > maxPage) pageNum = maxPage;

            List<Button> buttonsToUse = new ArrayList<>();
            if (pageNum > 0) {
                buttonsToUse.add(previousPageButton(prefixID, pageNum, maxPage, lang));
            }
            buttonsToUse.addAll(paginated.get(pageNum));
            if (pageNum < maxPage) {
                buttonsToUse.add(nextPageButton(prefixID, pageNum, maxPage, lang));
            }
            if (extraButtons != null) buttonsToUse.addAll(extraButtons);
            if (deleteButton) buttonsToUse.add(Buttons.deleteButtons(lang));
            return buttonsToUse;
        }
        return allButtons;
    }

    private static Button previousPageButton(String prefixID, int pageNum, int maxPage, SupportedLanguage lang) {
        Msg label = Msg.of("common.pages.previous.button").with("page", pageNum).with("pages", maxPage + 1);
        return Buttons.blue(prefixID + "page" + (pageNum - 1), label.build(lang), "⏪");
    }

    private static Button nextPageButton(String prefixID, int pageNum, int maxPage, SupportedLanguage lang) {
        Msg label = Msg.of("common.pages.next.button").with("page", pageNum + 2).with("pages", maxPage + 1);
        return Buttons.blue(prefixID + "page" + (pageNum + 1), label.build(lang), "⏩");
    }

    public static List<Button> paginateWithPinnedButtons(
            List<Button> allButtons, List<Button> pinnedButtons, String prefixID, int allottedSpace, int pageNum) {
        return paginateWithPinnedButtons(
                allButtons, pinnedButtons, prefixID, allottedSpace, pageNum, SupportedLanguage.EN);
    }

    public static List<Button> paginateWithPinnedButtons(
            List<Button> allButtons,
            List<Button> pinnedButtons,
            String prefixID,
            int allottedSpace,
            int pageNum,
            SupportedLanguage lang) {
        int capacityPerPage = allottedSpace - pinnedButtons.size();
        if (capacityPerPage < 3) {
            return Collections.emptyList();
        }
        if (allButtons.size() <= capacityPerPage) {
            List<Button> onlyPage = new ArrayList<>(allButtons);
            onlyPage.addAll(pinnedButtons);
            return onlyPage;
        }

        List<List<Button>> pages = splitIntoPagesLeavingRoomForNavButtons(allButtons, capacityPerPage);
        int maxPage = pages.size() - 1;
        if (pageNum < 0) pageNum = 0;
        if (pageNum > maxPage) pageNum = maxPage;

        List<Button> buttonsToUse = new ArrayList<>();
        if (pageNum > 0) {
            buttonsToUse.add(previousPageButton(prefixID, pageNum, maxPage, lang));
        }
        buttonsToUse.addAll(pages.get(pageNum));
        if (pageNum < maxPage) {
            buttonsToUse.add(nextPageButton(prefixID, pageNum, maxPage, lang));
        }
        buttonsToUse.addAll(pinnedButtons);
        return buttonsToUse;
    }

    public static void sendPaginated(
            MessageChannel channel, String message, List<Button> buttons, List<Button> pinned, String navPrefix) {
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                channel,
                message,
                paginateWithPinnedButtons(buttons, pinned, navPrefix, 25, 0, Lang.forChannel(channel)));
    }

    public static boolean turnPage(
            ButtonInteractionEvent event,
            String buttonID,
            String message,
            Supplier<List<Button>> buttons,
            List<Button> pinned,
            String navPrefix) {
        Matcher pageMatch = Pattern.compile(RegexHelper.pageRegex()).matcher(buttonID);
        if (!pageMatch.find()) return false;
        int page = Integer.parseInt(pageMatch.group("page"));
        sendOrEditButtons(
                event,
                event.getChannel(),
                message,
                paginateWithPinnedButtons(buttons.get(), pinned, navPrefix, 25, page));
        return true;
    }

    private static List<List<Button>> splitIntoPagesLeavingRoomForNavButtons(List<Button> allButtons, int capacity) {
        int total = allButtons.size();
        int pageCount = Math.ceilDiv(total - 2, capacity - 2);
        List<List<Button>> pages = new ArrayList<>();
        int index = 0;
        for (int page = 0; page < pageCount; page++) {
            boolean hasOnlyOneNavButton = page == 0 || page == pageCount - 1;
            int contentRoom = capacity - (hasOnlyOneNavButton ? 1 : 2);
            int end = page == pageCount - 1 ? total : Math.min(total, index + contentRoom);
            pages.add(new ArrayList<>(allButtons.subList(index, end)));
            index = end;
        }
        return pages;
    }

    public static boolean checkAndHandlePaginationChange(
            GenericInteractionCreateEvent event,
            MessageChannel channel,
            List<Button> allButtons,
            String message,
            String buttonPrefix,
            String buttonID) {
        return checkAndHandlePaginationChange(event, channel, allButtons, null, message, buttonPrefix, buttonID);
    }

    public static boolean checkAndHandlePaginationChange(
            GenericInteractionCreateEvent event,
            MessageChannel channel,
            List<Button> allButtons,
            List<Button> extraButtons,
            String message,
            String buttonPrefix,
            String buttonID) {
        String pageRegex = RegexHelper.pageRegex();
        Matcher pageMatcher = Pattern.compile(pageRegex).matcher(buttonID);
        if (pageMatcher.find()) {
            int page = Integer.parseInt(pageMatcher.group("page"));
            List<Button> buttons =
                    buttonPagination(allButtons, extraButtons, buttonPrefix, 24, page, true, Lang.forChannel(channel));
            sendOrEditButtons(event, channel, message, buttons);
            return true;
        }
        return false;
    }

    public static void sendOrEditButtons(
            GenericInteractionCreateEvent event, MessageChannel channel, String message, List<Button> buttons) {
        if (event instanceof ButtonInteractionEvent bEvent
                && bEvent.getMessage().getContentRaw().equals(message)) {
            // replace the buttons in the previous message
            List<List<ActionRow>> actionRows = MessageHelper.getPartitionedButtonLists(buttons);
            if (!actionRows.isEmpty()) {
                bEvent.getHook()
                        .editOriginalComponents(actionRows.getFirst())
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
        } else {
            // make a new message
            MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
        }
    }

    @ButtonHandler("garbozia_")
    public static void resolveGarboziaTE(
            GenericInteractionCreateEvent event, Game game, Player player, String buttonID) {
        String buttonPrefix = player.factionButtonChecker() + "garbozia_";
        String message =
                "Use buttons to pick an action card from the discard and put it on _Doc 'N Pic's Salvage Yard_.";
        List<Button> buttons = garboziaButtons(game, player);
        if (checkAndHandlePaginationChange(
                event, player.getCorrectChannel(), buttons, message, buttonPrefix, buttonID)) {
            return; // no further handling necessary
        }

        Matcher pick =
                Pattern.compile("garbozia_pick" + RegexHelper.acRegex(game)).matcher(buttonID);
        if (pick.matches()) {
            String acNum = pick.group("ac");
            ActionCardModel acModel = Mapper.getActionCard(acNum);
            game.getDiscardACStatus().put(acNum, ACStatus.garbozia);

            String msg = player.getRepresentation() + " picked up " + acModel.localizedName(Lang.of(game))
                    + " from the discard and placed it on _Doc 'N Pic's Salvage Yard_.";
            msg +=
                    " You can check the cards on _Doc 'N Pic's Salvage Yard_ at any time by looking at the action card discard pile in the bot map thread.";
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
            ActionCardHelper.sendActionCardInfo(game, player, event);
            ButtonHelper.deleteMessage(event);
        }
    }

    public static List<Button> garboziaButtons(Game game, Player player) {
        List<Button> allButtons = new ArrayList<>();
        Map<String, ACStatus> status = game.getDiscardACStatus();
        String pre = player.factionButtonChecker() + "garbozia_pick";

        // Right now, only a 'null' status allows the card to be picked up. Add more to this list if it changes in the
        // future
        List<ACStatus> allowedStatus = new ArrayList<>(Collections.singleton(null));
        boolean hideUnplayed = ActionCardHelper.hidesUnplayedDiscards(game, player);
        game.getDiscardActionCards().keySet().stream()
                .filter(integer -> allowedStatus.contains(status.getOrDefault(integer, null)))
                .filter(integer -> ActionCardHelper.isDiscardVisible(game, hideUnplayed, integer))
                .map(integer -> Map.entry(integer, Mapper.getActionCard(integer).localizedName(Lang.of(game))))
                .map(e -> Buttons.green(pre + e.getKey(), e.getValue(), CardEmojis.getACEmoji(game)))
                .forEach(allButtons::add);
        return allButtons;
    }
}
