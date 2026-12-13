package ti4.helpers.settingsFramework.menus;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import lombok.Getter;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.listeners.context.ListenerContext;
import ti4.helpers.settingsFramework.settings.SettingInterface;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.json.JsonMapperManager;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;

/**
 * <h1>Jazzxhands Menu Framework</h1>
 * <p>
 * - Handles
 * <p>
 * <b>Menu Button Layout:</b>
 * <p>
 * - [[navigation buttons]] [[special buttons]] [reset settings button*] [prev
 * page*] [[all settings buttons*]] [next page*]
 * <p>
 * <i>- *no buttons added if there are no settings in this menu</i>
 */
@Getter
public abstract class SettingsMenu {

    // Prefix "Jazz Menu Framework"
    private static final @JsonIgnore String menuNav = "jmfN";
    static final @JsonIgnore String menuAction = "jmfA";

    protected final @JsonIgnore SupportedLanguage menuLanguage;
    protected final @JsonIgnore String menuName;
    protected final @JsonIgnore List<String> description = new ArrayList<>();
    protected final @JsonIgnore SettingsMenu parent;

    protected final String menuId;
    private String messageId;

    SettingsMenu(String menuId, String menuName, String description, SettingsMenu parent) {
        this(menuId, menuName, description, parent, SupportedLanguage.EN);
    }

    SettingsMenu(String menuId, Msg title, Msg description, SettingsMenu parent, SupportedLanguage language) {
        this(
                menuId,
                Texts.getBean().render(title, language, null),
                Texts.getBean().render(description, language, null),
                parent,
                language);
    }

    private SettingsMenu(
            String menuId, String menuName, String description, SettingsMenu parent, SupportedLanguage language) {
        this.menuLanguage = language;
        this.menuId = menuId;
        this.menuName = menuName;
        this.description.add(description);
        this.parent = parent;
    }

    // ---------------------------------------------------------------------------------------------------------------------------------
    // Overridable Methods:
    // - Override these as needed
    // ---------------------------------------------------------------------------------------------------------------------------------
    List<SettingInterface> settings() {
        return Collections.emptyList();
    }

    List<SettingsMenu> categories() {
        return Collections.emptyList();
    }

    boolean showInParentSummary() {
        return true;
    }

    List<Button> specialButtons() {
        return Collections.emptyList();
    }

    /**
     * Action Handler. Returns "success" on a success, returns null if the action
     * was not found
     */
    String handleSpecialButtonAction(GenericInteractionCreateEvent event, String action) {
        return null;
    }

    /** Action Handler. Returns null on a success */
    String resetSettings() {
        if (enabledSettings().isEmpty()) return draftText("setup.navigation.none");
        for (SettingInterface setting : enabledSettings()) setting.reset();
        return null;
    }

    void updateTransientSettings() {}

    // ---------------------------------------------------------------------------------------------------------------------------------
    // "Static" methods:
    // - These methods should only rarely need to be overridden
    // ---------------------------------------------------------------------------------------------------------------------------------
    protected final String factionLabel(FactionModel faction) {
        if (menuLanguage.isEnglish()) return faction.getAlias();
        return Mapper.getLocalizedText()
                .field(ModelType.FACTION, faction.getAlias(), "name", faction.getAlias(), menuLanguage);
    }

    protected final String draftText(String key) {
        return Texts.getBean().render(Msg.of(key), menuLanguage, null);
    }

    List<SettingInterface> enabledSettings() {
        updateTransientSettings();
        List<SettingInterface> enabled =
                settings().stream().filter(x -> !x.isDisabled()).toList();
        enabled.forEach(setting -> setting.setDisplayLanguage(menuLanguage));
        return enabled;
    }

    String menuSummaryString(String lastSettingTouched) {
        StringBuilder sb = new StringBuilder("# **__").append(menuName).append(":__**");
        for (String line : description) sb.append("\n- *").append(line).append("*");
        sb.append('\n');

        int pad = enabledSettings().stream()
                .map(x -> x.getName().length())
                .max(Comparator.comparingInt(x -> x))
                .orElse(15);
        for (SettingInterface setting : enabledSettings()) {
            sb.append("> ");
            sb.append(setting.longSummary(pad, lastSettingTouched));
            sb.append('\n');
        }
        if (!enabledSettings().isEmpty()) sb.append('\n'); // extra line for formatting

        List<SettingsMenu> summarized =
                categories().stream().filter(SettingsMenu::showInParentSummary).toList();
        if (!summarized.isEmpty()) {
            List<String> catStrings = new ArrayList<>();
            for (SettingsMenu cat : summarized) {
                catStrings.add(cat.shortSummaryString(false));
            }
            String catStr = String.join("\n\n", catStrings);
            if (sb.length() + catStr.length() > 1999) {
                List<String> shorterCatStrings = new ArrayList<>();
                for (SettingsMenu cat : summarized) {
                    shorterCatStrings.add(cat.shortSummaryString(true));
                }
                catStr = String.join("\n\n", shorterCatStrings);
                if (sb.length() + catStr.length() > 1999) catStr = ""; // give up
            }
            sb.append(catStr);
        }
        return sb.toString();
    }

    String shortSummaryString(boolean shortDescrOnly) {
        StringBuilder sb = new StringBuilder("**__" + menuName + ":__**");
        for (String line : description) {
            sb.append("\n- *").append(line).append("*");
            if (shortDescrOnly) break;
        }
        if (shortDescrOnly) return sb.toString();

        int maxlength = enabledSettings().stream()
                .filter(s -> s.getId() != null)
                .map(s -> s.summaryLabel().length())
                .max(Comparator.comparingInt(x -> x))
                .orElse(5);
        for (SettingInterface setting : enabledSettings()) {
            sb.append("\n> ").append(setting.shortSummary(maxlength));
        }
        return sb.toString();
    }

    public void postMessageAndButtons(GenericInteractionCreateEvent event) {
        postMessageAndButtons(event.getMessageChannel());
    }

    public void postMessageAndButtons(MessageChannel channel) {
        String newSummary = menuSummaryString(null);
        List<Button> buttons = getPaginatedButtons(0);
        MessageHelper.splitAndSentWithAction(newSummary, channel, buttons, this::setMessageId);
    }

    public void parseButtonInput(ButtonInteractionEvent event) {
        parseInput(event, event.getButton().getCustomId());
    }

    public void parseSelectionInput(StringSelectInteractionEvent event) {
        parseInput(event, event.getComponentId());
    }

    public void parseInput(ListenerContext context) {
        parseInput(context.getEvent(), context.getOrigComponentID());
    }

    public void parseInput(GenericInteractionCreateEvent event, String originalId) {
        // This should only ever be run on the most top-level settings menu
        if (parent != null) {
            parent.parseInput(event, originalId);
            return;
        }

        List<String> parts = Arrays.asList(originalId.split("_"));
        if (parts.size() < 3) {
            buttonFailed(event, "This button is not formatted properly.", true);
        } else {
            String buttonType = parts.get(0);
            String pathString = parts.get(1);
            String action = String.join("_", parts.subList(2, parts.size()));
            List<String> path = new ArrayList<>(Arrays.asList(pathString.split("\\.")));
            handleButtonPress(event, buttonType, action, path);
        }
    }

    String navId() {
        String base = parent != null ? parent.navId() + "." : "";
        return base + menuId;
    }

    private void buttonFailed(GenericInteractionCreateEvent event, String userMsg) {
        buttonFailed(event, userMsg, true);
    }

    private static void buttonFailed(GenericInteractionCreateEvent event, String userMsg, boolean logError) {
        if (logError) {
            BotLogger.error(new LogOrigin(event), userMsg + "\nMenu Framework button has failed.");
        }
        if (event instanceof ButtonInteractionEvent buttonEvent)
            buttonEvent
                    .getHook()
                    .sendMessage(userMsg)
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        else if (event instanceof ModalInteractionEvent modalEvent)
            modalEvent
                    .getHook()
                    .sendMessage(userMsg)
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        else if (event instanceof StringSelectInteractionEvent stringEvent)
            stringEvent
                    .getHook()
                    .sendMessage(userMsg)
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    void setMessageId(String messageId) {
        if (Objects.equals(this.messageId, messageId)) return;
        this.messageId = messageId;
        for (SettingsMenu cat : categories()) {
            if (cat != null) {
                cat.setMessageId(messageId);
            }
        }
        if (parent != null) {
            parent.setMessageId(messageId);
        }
    }

    private void setMessageId(Message msg) {
        setMessageId(msg.getId());
    }

    private boolean handleButtonPress(
            GenericInteractionCreateEvent event, String buttonType, String action, List<String> path) {
        List<String> remainingPath = new ArrayList<>(path); // copy to prevent pointer shenanigans
        if (!remainingPath.isEmpty()) {
            String menu = remainingPath.getFirst();
            if (menu.equals(menuId)) {
                remainingPath.removeFirst();
                if (!remainingPath.isEmpty()) {
                    for (SettingsMenu child : categories()) {
                        if (remainingPath.getFirst().equals(child.menuId)) {
                            // found the path
                            return child.handleButtonPress(event, buttonType, action, remainingPath);
                        }
                    }
                } else { // We have found our button
                    switch (buttonType) {
                        case menuNav -> handleNavigation(event, action);
                        case menuAction -> handleAction(event, action);
                    }
                    return true;
                }
            }
        }
        buttonFailed(event, "Could not complete this button press. [Likely not yet implemented]", true);
        return false;
    }

    private void handleNavigation(GenericInteractionCreateEvent event, String action) {
        int page = 0;
        try {
            page = Integer.parseInt(action);
        } catch (Exception e) {
            buttonFailed(event, "Could not parse page number for nav button. Navigating to page 0 instead.", true);
        }
        refreshMessageAndButtons(event, null, page);
    }

    private void handleAction(GenericInteractionCreateEvent event, String action) {
        String err = null;
        boolean found = false;
        String settingTouched = null;

        // Check the settings buttons
        SettingInterface setting = settingForAction(action);
        if (setting != null) {
            err = setting.modify(event, action);
            settingTouched = setting.getId();
            found = true;
        }

        if ("reset".equals(action)) {
            err = resetSettings();
            found = true;
        }

        // Check the special buttons
        String special = handleSpecialButtonAction(event, action);
        if (special != null && !"success".equals(special)) {
            buttonFailed(event, special, false);
            return;
        }
        if (special != null) {
            found = true;
        }

        if (!found) {
            buttonFailed(event, err + " - This action is not supported [yet].", true);
        } else if (err != null) {
            buttonFailed(event, err);
        } else {
            refreshMessageAndButtons(event, settingTouched, 0);
        }
    }

    SettingInterface settingForAction(String action) {
        String actionId = action.contains("_") ? action.split("_")[0] : null;
        for (SettingInterface setting : enabledSettings()) {
            if (action.endsWith(setting.getId())) return setting;
            if (actionId != null && !actionId.isEmpty() && actionId.endsWith(setting.getId())) return setting;
        }
        return null;
    }

    private void refreshMessageAndButtons(GenericInteractionCreateEvent event, String settingTouched, int page) {
        String newSummary = fitToMessageLimit(menuSummaryString(settingTouched));
        List<MessageTopLevelComponent> actionRows = new ArrayList<>();
        for (List<Button> row : ListUtils.partition(getPaginatedButtons(page), 5)) {
            actionRows.add(ActionRow.of(row));
        }

        // Edit the existing message, if able
        if (event instanceof ButtonInteractionEvent buttonEvent) {
            if (buttonEvent.getMessage().isEphemeral()) {
                if (messageId == null) {
                    return;
                }
                buttonEvent
                        .getGuildChannel()
                        .editMessageById(messageId, newSummary)
                        .setComponents(actionRows)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            } else {
                setMessageId(buttonEvent.getMessage());
                buttonEvent
                        .getHook()
                        .editOriginal(newSummary)
                        .setComponents(actionRows)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }

        } else if (event instanceof ModalInteractionEvent modalEvent) {
            if (modalEvent.getMessage() != null) {
                modalEvent
                        .getMessage()
                        .editMessage(newSummary)
                        .setComponents(actionRows)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            }
        } else if (event instanceof StringSelectInteractionEvent selectEvent) {
            if (messageId == null) {
                return;
            }
            selectEvent
                    .getGuildChannel()
                    .editMessageById(messageId, newSummary)
                    .setComponents(actionRows)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    static String fitToMessageLimit(String content) {
        if (content.length() <= Message.MAX_CONTENT_LENGTH) return content;
        String ellipsis = "...";
        return content.substring(0, Message.MAX_CONTENT_LENGTH - ellipsis.length()) + ellipsis;
    }

    @JsonIgnore
    List<Button> getPaginatedButtons(int settingsButtonPage) {
        List<Button> buttons = new ArrayList<>();
        buttons.addAll(navButtons());
        buttons.addAll(specialButtons());
        int settingsButtonSize = 25 - buttons.size();
        buttons.addAll(settingsButtonsPage(settingsButtonSize, settingsButtonPage));
        return buttons;
    }

    private List<Button> navButtons() {
        List<Button> buttons = new ArrayList<>();
        if (parent != null) {
            buttons.add(parent.getNavButton(true));
        }
        for (SettingsMenu child : categories()) {
            if (child != null) buttons.add(child.getNavButton(false));
        }
        return buttons;
    }

    @JsonIgnore
    private Button getNavButton(boolean fromChild) {
        ButtonStyle style = fromChild ? ButtonStyle.PRIMARY : ButtonStyle.SECONDARY;
        Emoji emoji = Emoji.fromUnicode(fromChild ? "💾" : "✏️");
        String id = menuNav + "_" + navId() + "_0";
        String label = Texts.getBean()
                .render(
                        (fromChild ? Msg.of("setup.navigation.back.button") : Msg.of("setup.navigation.edit.button"))
                                .with("menu", menuName),
                        menuLanguage,
                        null);
        return Button.of(style, id, label, emoji);
    }

    /**
     * @param allottedSpace Number of navigation buttons already included in this
     *                      menu. If there are too many, settings buttons will be
     *                      split into pages
     * @param pageNum
     * @return
     */
    private List<Button> settingsButtonsPage(int allottedSpace, int pageNum) {
        List<Button> allButtons = allSettingsButtons();
        if (allottedSpace < allButtons.size()) {
            if (allottedSpace < 3) {
                // This shouldn't ever happen as I don't really expect to ever see more than 7
                // other buttons,
                // which means allotted space should always be >= 18
                BotLogger.error("NOT ENOUGH SPACE FOR BUTTONS IN MENU: " + navId());
                return Collections.emptyList();
            }
            List<List<Button>> paginated = ListUtils.partition(allButtons, allottedSpace - 2);
            int maxPage = paginated.size() - 1;
            pageNum = Math.clamp(pageNum, 0, maxPage);

            String navString = menuNav + "_" + navId() + "_";
            List<Button> buttonsToUse = new ArrayList<>();
            if (pageNum > 0) {
                Button prevPage = Button.of(
                        ButtonStyle.PRIMARY,
                        navString + (pageNum - 1),
                        draftText("setup.navigation.prev"),
                        Emoji.fromUnicode("⏪"));
                buttonsToUse.add(prevPage);
            }
            buttonsToUse.addAll(paginated.get(pageNum));
            if (pageNum < maxPage) {
                Button nextPage = Button.of(
                        ButtonStyle.PRIMARY,
                        navString + (pageNum + 1),
                        draftText("setup.navigation.next"),
                        Emoji.fromUnicode("⏩"));
                buttonsToUse.add(nextPage);
            }
            return buttonsToUse;
        }
        return allButtons;
    }

    private List<Button> allSettingsButtons() {
        String prefixID = menuAction + "_" + navId() + "_";
        List<SettingInterface> interfaces = new ArrayList<>(enabledSettings());
        List<Button> settingButtons = interfaces.stream()
                .flatMap(setting -> new ArrayList<>(setting.getButtons(prefixID)).stream())
                .toList();
        List<Button> output = new ArrayList<>();
        if (!settingButtons.isEmpty())
            output.add(Button.of(ButtonStyle.DANGER, prefixID + "reset", draftText("setup.navigation.reset")));
        output.addAll(settingButtons);
        return output;
    }

    @JsonIgnore
    public String json() {
        try {
            return JsonMapperManager.basic().writeValueAsString(this);
        } catch (Exception e) {
            BotLogger.error("Error mapping to json:", e);
        }
        return null;
    }
}
