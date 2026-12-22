package ti4.service.fow;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.SelectionHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.image.map.CompactOverviewGenerator;
import ti4.message.componentsV2.ComponentPanel;
import ti4.message.componentsV2.PanelView;
import ti4.settings.users.OverviewPlayerArea;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;

@UtilityClass
public class FogViewService {

    static final String GHOSTS_BUTTON = "fogViewGhosts";
    static final String LAYOUT_BUTTON = "fogViewLayout";
    static final String FILTER_SELECT = "fogViewFilter";
    static final String LAYOUT_SELECT = "fogViewAreaLayout";
    static final String OVERVIEW_AREA_SELECT = "fogViewOverviewArea";
    static final String CHOICE_BUTTON = "fogViewPick_";
    private static final String LAYOUT = "layout";
    private static final String LABELS = "labels";
    private static final String ISLANDS = "islands";
    private static final String GHOSTS = "ghosts";
    static final String AREA_STYLE = "area";
    static final String OVERVIEW_AREA = "ovarea";
    private static final Map<String, String> SUFFIX_BY_LABEL = filtersByLabel();
    private static final Map<Integer, String> REACH_LABELS = reachLabels();

    private static Map<Integer, String> reachLabels() {
        Map<Integer, String> labels = new LinkedHashMap<>();
        labels.put(1, "Touching");
        labels.put(2, "1 empty hex");
        labels.put(3, "2 empty hexes");
        labels.put(4, "3 empty hexes");
        labels.put(CompactOverviewGenerator.Options.UNLIMITED_REACH, "Whole segments");
        return labels;
    }

    public static Map<Integer, String> reachChoices() {
        return REACH_LABELS;
    }

    public static List<String> filterLabels() {
        return List.copyOf(SUFFIX_BY_LABEL.keySet());
    }

    @Nullable
    public static String filterSuffixFor(String input) {
        String wanted = input.trim().toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> filter : SUFFIX_BY_LABEL.entrySet()) {
            if (filter.getKey().toLowerCase(Locale.ROOT).equals(wanted)
                    || filter.getValue().equals(wanted)) {
                return filter.getValue();
            }
        }
        return switch (wanted) {
            case "darkgrey", "dark grey", "grey", "gray" -> "default";
            default -> null;
        };
    }

    static String filterLabelFor(String suffix) {
        return SUFFIX_BY_LABEL.entrySet().stream()
                .filter(filter -> filter.getValue().equals(suffix))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(Constants.FOW_FILTER_DARK_GREY);
    }

    private static Map<String, String> filtersByLabel() {
        Map<String, String> filters = new LinkedHashMap<>();
        filters.put(Constants.FOW_FILTER_DARK_GREY, "default");
        filters.put(Constants.FOW_FILTER_SEPIA, "sepia");
        filters.put(Constants.FOW_FILTER_WHITE, "white");
        filters.put(Constants.FOW_FILTER_PINK, "pink");
        filters.put(Constants.FOW_FILTER_PURPLE, "purple");
        filters.put(Constants.FOW_FILTER_FROG, "frog");
        return filters;
    }

    public static void post(Player player, MessageChannel channel, @Nullable String notice) {
        ComponentPanel.post(channel, components(player, notice));
    }

    static List<MessageTopLevelComponent> components(Player player, @Nullable String notice) {
        return ComponentPanel.compose(Msg.of("fow.view.header").build(player), notice, view(player), List.of());
    }

    private static PanelView view(Player player) {
        String owner = player.factionButtonChecker();
        List<ContainerChildComponent> body = new ArrayList<>();
        addChoices(
                body,
                owner,
                Msg.of("fow.view.layout").build(player),
                Msg.of("fow.view.layoutHint").build(player),
                LAYOUT,
                player.isFogOverviewBoxes() ? "boxes" : "hexes",
                choices(
                        "hexes",
                        Msg.of("fow.view.hexes").build(player),
                        "boxes",
                        Msg.of("fow.view.boxes").build(player)));
        addChoices(
                body,
                owner,
                Msg.of("fow.view.labels").build(player),
                Msg.of("fow.view.labelsHint").build(player),
                LABELS,
                player.isFogOverviewCodes() ? "codes" : "names",
                choices(
                        "names",
                        Msg.of("fow.view.names").build(player),
                        "codes",
                        Msg.of("fow.view.codes").build(player)));
        addChoices(
                body,
                owner,
                Msg.of("fow.view.islands").build(player),
                Msg.of("fow.view.islandsHint").build(player),
                ISLANDS,
                String.valueOf(selectedReach(player.getFogOverviewReach())),
                islandChoices(player));
        addChoices(
                body,
                owner,
                Msg.of("fow.view.ghosts").build(player),
                Msg.of("fow.view.ghostsHint").build(player),
                GHOSTS,
                player.isFogGhostHexes() ? "on" : "off",
                choices(
                        "on",
                        Msg.of("fow.view.on").build(player),
                        "off",
                        Msg.of("game.summary.off").build(player)));
        addChoices(
                body,
                owner,
                Msg.of("fow.view.style").build(player),
                Msg.of("fow.view.styleHint").build(player),
                AREA_STYLE,
                player.getFogPlayerAreaStyle().name(),
                enumChoices(
                        PlayerAreaStyle.values(),
                        style -> Msg.of("fow.view.styleChoice")
                                .with("style", style.name())
                                .build(player)));
        body.add(ActionRow.of(layoutMenu(player, owner, player.getFogPlayerAreaLayout())));
        body.add(TextDisplay.of(Msg.of("fow.view.overviewHint").build(player)));
        body.add(ActionRow.of(overviewAreaMenu(player, owner, player.getFogOverviewPlayerArea())));
        body.add(TextDisplay.of(Msg.of("fow.view.filterHint").build(player)));
        body.add(ActionRow.of(filterMenu(player, owner, player.getFogFilter())));
        return PanelView.of(body, List.of());
    }

    private static void addChoices(
            List<ContainerChildComponent> body,
            String owner,
            String title,
            String hint,
            String setting,
            String current,
            Map<String, String> choices) {
        body.add(TextDisplay.of("**" + title + "**\n-# " + hint));
        body.add(ActionRow.of(choices.entrySet().stream()
                .map(choice -> choice.getKey().equals(current)
                        ? Buttons.green(choiceId(owner, setting, choice.getKey()), "✓ " + choice.getValue())
                        : Buttons.gray(choiceId(owner, setting, choice.getKey()), choice.getValue()))
                .toList()));
    }

    private static Map<String, String> choices(String first, String firstLabel, String second, String secondLabel) {
        Map<String, String> choices = new LinkedHashMap<>();
        choices.put(first, firstLabel);
        choices.put(second, secondLabel);
        return choices;
    }

    private static <E extends Enum<E>> Map<String, String> enumChoices(E[] values, Function<E, String> label) {
        Map<String, String> choices = new LinkedHashMap<>();
        for (E value : values) {
            choices.put(value.name(), label.apply(value));
        }
        return choices;
    }

    private static Map<String, String> islandChoices(Player player) {
        Map<String, String> choices = new LinkedHashMap<>();
        REACH_LABELS.forEach((reach, label) -> choices.put(
                String.valueOf(reach),
                Msg.of("fow.view.reach").with("reach", String.valueOf(reach)).build(player)));
        return choices;
    }

    static String choiceId(String owner, String setting, String value) {
        return owner + CHOICE_BUTTON + setting + "_" + value;
    }

    private static int selectedReach(int reach) {
        return REACH_LABELS.containsKey(reach) ? reach : CompactOverviewGenerator.Options.DEFAULT_REACH;
    }

    private static StringSelectMenu filterMenu(Player player, String owner, String current) {
        List<SelectOption> options = SUFFIX_BY_LABEL.entrySet().stream()
                .map(filter -> SelectOption.of(
                                Msg.of("fow.view.color")
                                        .with("color", filter.getValue())
                                        .build(player),
                                filter.getValue())
                        .withDefault(filter.getValue().equals(current)))
                .toList();
        return StringSelectMenu.create(owner + FILTER_SELECT)
                .setPlaceholder(Msg.of("fow.view.filter").build(player))
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    @ButtonHandler(GHOSTS_BUTTON)
    static void toggleGhosts(ButtonInteractionEvent event, Game game, Player player) {
        player.setFogGhostHexes(!player.isFogGhostHexes());
        ComponentPanel.show(event, components(player, null));
    }

    @ButtonHandler(LAYOUT_BUTTON)
    static void toggleLayout(ButtonInteractionEvent event, Game game, Player player) {
        player.setFogOverviewBoxes(!player.isFogOverviewBoxes());
        ComponentPanel.show(event, components(player, null));
    }

    @ButtonHandler(CHOICE_BUTTON)
    static void pickChoice(ButtonInteractionEvent event, Game game, Player player) {
        String choice = StringUtils.substringAfter(event.getButton().getCustomId(), CHOICE_BUTTON);
        apply(player, StringUtils.substringBefore(choice, "_"), StringUtils.substringAfter(choice, "_"));
        ComponentPanel.show(event, components(player, null));
    }

    static void apply(Player player, String setting, String value) {
        switch (setting) {
            case LAYOUT -> player.setFogOverviewBoxes("boxes".equals(value));
            case LABELS -> player.setFogOverviewCodes("codes".equals(value));
            case ISLANDS -> {
                if (value.matches("\\d")) player.setFogOverviewReach(Integer.parseInt(value));
            }
            case GHOSTS -> player.setFogGhostHexes("on".equals(value));
            case AREA_STYLE -> player.setFogPlayerAreaStyle(PlayerAreaStyle.parse(value));
            case OVERVIEW_AREA -> player.setFogOverviewPlayerArea(OverviewPlayerArea.parse(value));
            default -> {}
        }
    }

    private static StringSelectMenu layoutMenu(Player player, String owner, PlayerAreaLayout current) {
        List<SelectOption> options = Arrays.stream(PlayerAreaLayout.values())
                .map(layout -> SelectOption.of(
                                Msg.of("fow.view.layoutChoice")
                                        .with("layout", layout.name())
                                        .build(player),
                                layout.name())
                        .withDefault(layout == current))
                .toList();
        return StringSelectMenu.create(owner + LAYOUT_SELECT)
                .setPlaceholder(Msg.of("fow.view.areaLayout").build(player))
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    private static StringSelectMenu overviewAreaMenu(Player player, String owner, OverviewPlayerArea current) {
        List<SelectOption> options = Arrays.stream(OverviewPlayerArea.values())
                .map(choice -> SelectOption.of(
                                Msg.of("fow.view.overviewChoice")
                                        .with("choice", choice.name())
                                        .build(player),
                                choice.name())
                        .withDefault(choice == current))
                .toList();
        return StringSelectMenu.create(owner + OVERVIEW_AREA_SELECT)
                .setPlaceholder(Msg.of("fow.view.overview").build(player))
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    @SelectionHandler(OVERVIEW_AREA_SELECT)
    static void pickOverviewArea(StringSelectInteractionEvent event, Game game, Player player) {
        if (event.getValues().isEmpty()) return;
        player.setFogOverviewPlayerArea(
                OverviewPlayerArea.parse(event.getValues().getFirst()));
        ComponentPanel.show(event, components(player, null));
    }

    @SelectionHandler(LAYOUT_SELECT)
    static void pickLayout(StringSelectInteractionEvent event, Game game, Player player) {
        if (event.getValues().isEmpty()) return;
        player.setFogPlayerAreaLayout(PlayerAreaLayout.parse(event.getValues().getFirst()));
        ComponentPanel.show(event, components(player, null));
    }

    @SelectionHandler(FILTER_SELECT)
    static void pickFilter(StringSelectInteractionEvent event, Game game, Player player) {
        if (event.getValues().isEmpty()) return;
        String suffix = filterSuffixFor(event.getValues().getFirst());
        if (suffix != null) {
            player.setFogFilter(suffix);
        }
        ComponentPanel.show(event, components(player, null));
    }
}
