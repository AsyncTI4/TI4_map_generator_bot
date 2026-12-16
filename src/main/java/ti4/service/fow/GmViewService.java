package ti4.service.fow;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.SelectionHandler;
import ti4.game.Game;
import ti4.helpers.FoWHelper;
import ti4.image.map.CompactOverviewGenerator.Style;
import ti4.message.componentsV2.ComponentPanel;
import ti4.message.componentsV2.PanelView;
import ti4.service.fow.GmViewSettings.Setting;
import ti4.service.option.FOWOptionService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.option.FOWOptionService.FOWOptionCategory;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;

@UtilityClass
public class GmViewService {

    public static final String OPEN_BUTTON = "gmViewOpen";
    static final String CHOICE_BUTTON = "gmViewChoice_";
    static final String MENU = "gmViewMenu_";
    static final String POST_BUTTON = "gmViewPost";
    private static final String HEADER = "### Fog options · Activity log view\n"
            + "-# For this game. Used for the map posted in the GM activity log thread.";
    private static final String ONLY_GM = "Only a GM of this game can change the activity log view.";
    private static final String TURN_MAP_OFF =
            "The GM turn map option is off, so nothing is posted at the end of a turn. You can still post one now.";

    @ButtonHandler(value = OPEN_BUTTON, save = false)
    public static void open(ButtonInteractionEvent event, Game game) {
        if (!isGameMaster(game, event)) {
            ComponentPanel.tell(event, ONLY_GM);
            return;
        }
        ComponentPanel.show(event, components(game, null));
    }

    @ButtonHandler(CHOICE_BUTTON)
    public static void pickChoice(ButtonInteractionEvent event, Game game, String buttonID) {
        if (!isGameMaster(game, event)) {
            ComponentPanel.tell(event, ONLY_GM);
            return;
        }
        String choice = buttonID.substring(CHOICE_BUTTON.length());
        settingOf(StringUtils.substringBefore(choice, "_"))
                .ifPresent(setting -> GmViewSettings.set(game, setting, StringUtils.substringAfter(choice, "_")));
        ComponentPanel.show(event, components(game, null));
    }

    @SelectionHandler(MENU)
    public static void pickMenu(StringSelectInteractionEvent event, Game game, String menuID) {
        if (!isGameMaster(game, event)) {
            ComponentPanel.tell(event, ONLY_GM);
            return;
        }
        if (event.getValues().isEmpty()) return;
        settingOf(menuID.substring(MENU.length()))
                .ifPresent(setting ->
                        GmViewSettings.set(game, setting, event.getValues().getFirst()));
        ComponentPanel.show(event, components(game, null));
    }

    @ButtonHandler(value = POST_BUTTON, save = false)
    public static void postNow(ButtonInteractionEvent event, Game game) {
        if (!isGameMaster(game, event)) {
            ComponentPanel.tell(event, ONLY_GM);
            return;
        }
        GMService.refreshMapInActivityThread(game);
        ComponentPanel.show(event, components(game, "Posting the map to the activity log thread."));
    }

    static List<MessageTopLevelComponent> components(Game game, @Nullable String notice) {
        GmViewSettings settings = GmViewSettings.of(game);
        List<ContainerChildComponent> body = new ArrayList<>();
        addChoices(
                body,
                "Overview layout",
                "How the map overview is packed.",
                Setting.LAYOUT,
                settings.overviewStyle().name(),
                choices(Style.HEXES.name(), "Hexes", Style.BOXES.name(), "Boxes"));
        addChoices(
                body,
                "Overview labels",
                "Full segment names, or short codes (M1, A2, …) with a legend.",
                Setting.LABELS,
                settings.labelsValue(),
                choices("names", "Names", "codes", "Codes + legend"));
        Map<String, String> islands = new LinkedHashMap<>();
        FogViewService.reachChoices().forEach((reach, label) -> islands.put(String.valueOf(reach), label));
        addChoices(
                body,
                "Overview islands",
                "Systems this close stay together as one island.",
                Setting.ISLANDS,
                String.valueOf(settings.reach()),
                islands);
        Map<String, String> playerInfo = new LinkedHashMap<>();
        GmViewSettings.PLAYER_INFO_CHOICES.forEach(choice -> playerInfo.put(choice.name(), choice.label()));
        addMenu(
                body,
                "Player info",
                "Added to the activity log map: a glance row per seat, and optionally the full player areas.",
                Setting.PLAYER_INFO,
                settings.playerInfo().name(),
                playerInfo);
        Map<String, String> styles = new LinkedHashMap<>();
        for (PlayerAreaStyle style : PlayerAreaStyle.values()) {
            styles.put(style.name(), style.label());
        }
        addMenu(
                body,
                "Player area look",
                "How the full player areas are drawn, when they are added.",
                Setting.AREA_STYLE,
                settings.areaStyle().name(),
                styles);
        Map<String, String> layouts = new LinkedHashMap<>();
        for (PlayerAreaLayout layout : PlayerAreaLayout.values()) {
            layouts.put(layout.name(), layout.label());
        }
        addMenu(
                body,
                "Player area layout",
                "",
                Setting.AREA_LAYOUT,
                settings.areaLayout().name(),
                layouts);
        List<ActionRow> controls = List.of(ActionRow.of(
                Buttons.blue(POST_BUTTON, "Post to Activity Log Now"),
                FOWOptionService.backToOptions(game, FOWOptionCategory.FLOW)));
        String shownNotice = notice != null || game.getFowOption(FOWOption.GM_TURN_MAP) ? notice : TURN_MAP_OFF;
        return ComponentPanel.compose(HEADER, shownNotice, PanelView.of(body, controls), List.of());
    }

    static String choiceId(Setting setting, String value) {
        return CHOICE_BUTTON + setting.ordinal() + "_" + value;
    }

    static String menuId(Setting setting) {
        return MENU + setting.ordinal();
    }

    private static Optional<Setting> settingOf(String ordinal) {
        if (!ordinal.matches("\\d+")) {
            return Optional.empty();
        }
        int index = Integer.parseInt(ordinal);
        return index < Setting.values().length ? Optional.of(Setting.values()[index]) : Optional.empty();
    }

    private static void addChoices(
            List<ContainerChildComponent> body,
            String title,
            String hint,
            Setting setting,
            String current,
            Map<String, String> choices) {
        body.add(TextDisplay.of("**" + title + "**\n-# " + hint));
        body.add(ActionRow.of(choices.entrySet().stream()
                .map(choice -> choice.getKey().equals(current)
                        ? Buttons.green(choiceId(setting, choice.getKey()), "✓ " + choice.getValue())
                        : Buttons.gray(choiceId(setting, choice.getKey()), choice.getValue()))
                .toList()));
    }

    private static void addMenu(
            List<ContainerChildComponent> body,
            String title,
            String hint,
            Setting setting,
            String current,
            Map<String, String> choices) {
        body.add(TextDisplay.of(hint.isEmpty() ? "**" + title + "**" : "**" + title + "**\n-# " + hint));
        List<SelectOption> options = choices.entrySet().stream()
                .map(choice -> SelectOption.of(choice.getValue(), choice.getKey())
                        .withDefault(choice.getKey().equals(current)))
                .toList();
        body.add(ActionRow.of(StringSelectMenu.create(menuId(setting))
                .setPlaceholder(title)
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build()));
    }

    private static Map<String, String> choices(String first, String firstLabel, String second, String secondLabel) {
        Map<String, String> choices = new LinkedHashMap<>();
        choices.put(first, firstLabel);
        choices.put(second, secondLabel);
        return choices;
    }

    private static boolean isGameMaster(Game game, GenericInteractionCreateEvent event) {
        if (game == null || !game.isFowMode()) {
            return false;
        }
        return game.getPlayersWithGMRole().isEmpty()
                || FoWHelper.isGameMaster(event.getUser().getId(), game);
    }
}
