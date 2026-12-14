package ti4.service.option;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.section.Section;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.componentsV2.ComponentPanel;
import ti4.message.componentsV2.PanelView;
import ti4.service.fow.AnonymousCommsService;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.FogPreset;
import ti4.service.fow.FogPresetService;
import ti4.service.fow.GMService;
import ti4.service.fow.GmViewService;

@UtilityClass
public class FOWOptionService {

    public static final int MAX_OPTIONS_PER_TAB = 9;

    private static final String OPTION_PREFIX = "fowOption_";
    private static final String TAB_PREFIX = "fowOptionCategory_";
    private static final String LOCKED_PREFIX = "fowOptionLocked_";
    private static final String PRESET_MENU = "fowPresetMenu";
    private static final String PRESET_PREVIEW_PREFIX = "fowPresetPreview_";
    private static final String PRESET_APPLY_PREFIX = "fowPresetApply_";
    private static final String FOWPLUS_MENU = "fowPlusMenu";
    private static final String FOWPLUS_SET_PREFIX = "fowPlusSet_";

    public enum FOWOptionCategory {
        // Names must stay underscore-free: changeFOWOptions splits button IDs on "_" with the
        // category as the first token, so an underscore here would break that parse.
        COMMS(Msg.of("fow.tab.comms.button")),
        VISIBILITY(Msg.of("fow.tab.visibility.button")),
        PLAYERSTATS(Msg.of("fow.tab.playerstats.button")),
        MAP(Msg.of("fow.tab.map.button")),
        FLOW(Msg.of("fow.tab.flow.button"));

        private final Msg title;

        public String getTitle() {
            return title(null);
        }

        public String title(Game game) {
            return Texts.getBean().render(title, Lang.of(game), game);
        }

        FOWOptionCategory(Msg title) {
            this.title = title;
        }

        static FOWOptionCategory fromString(String string) {
            String name = switch (string.toUpperCase(Locale.ROOT)) {
                case "GAME" -> COMMS.name();
                case "OTHER" -> FLOW.name();
                default -> string.toUpperCase(Locale.ROOT);
            };
            for (FOWOptionCategory category : values()) {
                if (category.name().equals(name)) {
                    return category;
                }
            }
            throw new IllegalArgumentException("No FOWOptionCategory enum for '" + string + "'");
        }
    }

    public enum FOWOption {
        MANAGED_COMMS(
                FOWOptionCategory.COMMS,
                Msg.of("fow.option.managed_comms.title"),
                Msg.of("fow.option.managed_comms.description")),
        ANONYMOUS_COMMS(
                FOWOptionCategory.COMMS,
                Msg.of("fow.option.anonymous_comms.title"),
                Msg.of("fow.option.anonymous_comms.description")),
        ALLOW_AGENDA_COMMS(
                FOWOptionCategory.COMMS,
                Msg.of("fow.option.allow_agenda_comms.title"),
                Msg.of("fow.option.allow_agenda_comms.description")),
        HIDE_TOTAL_VOTES(
                FOWOptionCategory.COMMS,
                Msg.of("fow.option.hide_total_votes.title"),
                Msg.of("fow.option.hide_total_votes.description")),
        HIDE_VOTE_ORDER(
                FOWOptionCategory.COMMS,
                Msg.of("fow.option.hide_vote_order.title"),
                Msg.of("fow.option.hide_vote_order.description")),

        BRIGHT_NOVAS(
                FOWOptionCategory.VISIBILITY,
                Msg.of("fow.option.bright_novas.title"),
                Msg.of("fow.option.bright_novas.description")),
        HIDE_MAP(
                FOWOptionCategory.VISIBILITY,
                Msg.of("fow.option.hide_map.title"),
                Msg.of("fow.option.hide_map.description")),
        HIDE_UNSEEN_HYPERLANES(
                FOWOptionCategory.VISIBILITY,
                Msg.of("fow.option.hide_unseen_hyperlanes.title"),
                Msg.of("fow.option.hide_unseen_hyperlanes.description")),
        ONE_WAY_LANE_HINTS(
                FOWOptionCategory.VISIBILITY,
                Msg.of("fow.option.one_way_lane_hints.title"),
                Msg.of("fow.option.one_way_lane_hints.description")),
        HIDE_PLAYER_INFOS(
                FOWOptionCategory.VISIBILITY,
                Msg.of("fow.option.hide_player_infos.title"),
                Msg.of("fow.option.hide_player_infos.description")),
        HIDE_PLAYER_NAMES(
                FOWOptionCategory.VISIBILITY,
                Msg.of("fow.option.hide_player_names.title"),
                Msg.of("fow.option.hide_player_names.description")),
        HIDE_EXPLORES(
                FOWOptionCategory.VISIBILITY,
                Msg.of("fow.option.hide_explores.title"),
                Msg.of("fow.option.hide_explores.description")),
        HIDE_AC_DISCARD(
                FOWOptionCategory.VISIBILITY,
                Msg.of("fow.option.hide_ac_discard.title"),
                Msg.of("fow.option.hide_ac_discard.description")),

        STATS_FROM_HS_ONLY(
                FOWOptionCategory.PLAYERSTATS,
                Msg.of("fow.option.stats_from_hs_only.title"),
                Msg.of("fow.option.stats_from_hs_only.description")),
        HIDE_STATS_VIA_FACTION_PN(
                FOWOptionCategory.PLAYERSTATS,
                Msg.of("fow.option.hide_stats_via_faction_pn.title"),
                Msg.of("fow.option.hide_stats_via_faction_pn.description")),
        HIDE_STATS_VIA_ALLIANCE(
                FOWOptionCategory.PLAYERSTATS,
                Msg.of("fow.option.hide_stats_via_alliance.title"),
                Msg.of("fow.option.hide_stats_via_alliance.description")),
        HIDE_STATS_VIA_SFTT(
                FOWOptionCategory.PLAYERSTATS,
                Msg.of("fow.option.hide_stats_via_sftt.title"),
                Msg.of("fow.option.hide_stats_via_sftt.description")),
        HIDE_STATS_VIA_MAHACT_CC(
                FOWOptionCategory.PLAYERSTATS,
                Msg.of("fow.option.hide_stats_via_mahact_cc.title"),
                Msg.of("fow.option.hide_stats_via_mahact_cc.description")),

        CLASSIC_MAP_LAYOUT(
                FOWOptionCategory.MAP,
                Msg.of("fow.option.classic_map_layout.title"),
                Msg.of("fow.option.classic_map_layout.description")),
        FRACTURE_SEPARATE_MAP(
                FOWOptionCategory.MAP,
                Msg.of("fow.option.fracture_separate_map.title"),
                Msg.of("fow.option.fracture_separate_map.description")),
        MAP_CONNECTIONS(
                FOWOptionCategory.MAP,
                Msg.of("fow.option.map_connections.title"),
                Msg.of("fow.option.map_connections.description")),
        GHOST_HEXES(
                FOWOptionCategory.MAP,
                Msg.of("fow.option.ghost_hexes.title"),
                Msg.of("fow.option.ghost_hexes.description")),

        NEW_TRANSACTIONS(
                FOWOptionCategory.FLOW,
                Msg.of("fow.option.new_transactions.title"),
                Msg.of("fow.option.new_transactions.description")),
        FOG_QOL_01(
                FOWOptionCategory.FLOW,
                Msg.of("fow.option.fog_qol_01.title"),
                Msg.of("fow.option.fog_qol_01.description")),
        GM_TURN_MAP(
                FOWOptionCategory.FLOW,
                Msg.of("fow.option.gm_turn_map.title"),
                Msg.of("fow.option.gm_turn_map.description")),
        STATUS_SUMMARY(
                FOWOptionCategory.FLOW,
                Msg.of("fow.option.status_summary.title"),
                Msg.of("fow.option.status_summary.description")),
        OPTIONAL_PILLAGABLE_TG(
                FOWOptionCategory.FLOW,
                Msg.of("fow.option.optional_pillagable_tg.title"),
                Msg.of("fow.option.optional_pillagable_tg.description")),
        DISABLE_FRACTURE(
                FOWOptionCategory.FLOW,
                Msg.of("fow.option.disable_fracture.title"),
                Msg.of("fow.option.disable_fracture.description")),
        BLIND_ACTIVATION(
                FOWOptionCategory.FLOW,
                Msg.of("fow.option.blind_activation.title"),
                Msg.of("fow.option.blind_activation.description")),

        FOW_PLUS(null, Msg.of("fow.option.fow_plus.title"), Msg.of("fow.option.fow_plus.description"), false),
        RIFTSET_MODE(
                null, Msg.of("fow.option.riftset_mode.title"), Msg.of("fow.option.riftset_mode.description"), false);

        private final FOWOptionCategory category;

        private final Msg title;

        public String getTitle() {
            return title(null);
        }

        public String title(Game game) {
            return Texts.getBean().render(title, Lang.of(game), game);
        }

        private final Msg description;

        public String getDescription() {
            return description(null);
        }

        public String description(Game game) {
            return Texts.getBean().render(description, Lang.of(game), game);
        }

        private final boolean visible;

        FOWOption(FOWOptionCategory category, Msg title, Msg description) {
            this(category, title, description, true);
        }

        FOWOption(FOWOptionCategory category, Msg title, Msg description, boolean visible) {
            this.category = category;
            this.title = title;
            this.description = description;
            this.visible = visible;
        }

        public FOWOptionCategory getCategory() {
            return category;
        }

        public boolean isVisible() {
            return visible;
        }

        public static boolean exists(String value) {
            return Arrays.stream(values()).anyMatch(option -> option.name().equalsIgnoreCase(value));
        }

        public static FOWOption fromString(String value) {
            for (FOWOption option : values()) {
                if (option.name().equalsIgnoreCase(value)) {
                    return option;
                }
            }
            throw new IllegalArgumentException("No FOWOption enum for '" + value + "'");
        }

        @Override
        public String toString() {
            return super.toString().toLowerCase();
        }
    }

    public static void offerFOWOptionButtons(Game game) {
        ComponentPanel.post(GMService.getGMChannel(game), optionsPanel(game, FOWOptionCategory.COMMS));
    }

    public static List<FOWOption> optionsIn(FOWOptionCategory tab) {
        return Arrays.stream(FOWOption.values())
                .filter(option -> option.isVisible() && option.getCategory() == tab)
                .toList();
    }

    public static List<MessageTopLevelComponent> optionsPanel(Game game, FOWOptionCategory tab) {
        PanelView view = PanelView.of(optionSections(game, tab, OPTION_PREFIX), List.of());
        List<ActionRow> navigation =
                List.of(ActionRow.of(tabButtons(game, tab, TAB_PREFIX)), ActionRow.of(utilityButtons(game, tab)));
        return ComponentPanel.compose(panelHeader(game, tab), null, view, navigation);
    }

    public static List<ContainerChildComponent> optionSections(Game game, FOWOptionCategory tab, String togglePrefix) {
        List<ContainerChildComponent> sections = new ArrayList<>();
        for (FOWOption option : optionsIn(tab)) {
            sections.add(optionSection(game, tab, option, togglePrefix));
        }
        return sections;
    }

    public static List<Button> tabButtons(Game game, FOWOptionCategory selected, String tabPrefix) {
        return ComponentPanel.tabButtons(
                Arrays.asList(FOWOptionCategory.values()), selected, tab -> tabPrefix + tab, tab -> tab.title(game));
    }

    public static Button backToOptions(Game game, FOWOptionCategory tab) {
        return Buttons.gray(TAB_PREFIX + tab, Msg.of("fow.panel.back.button"), Lang.of(game));
    }

    private static String state(Game game, boolean enabled) {
        return Texts.getBean()
                .render(enabled ? Msg.of("fow.panel.active") : Msg.of("fow.panel.disabled"), Lang.of(game), game);
    }

    public static String status(Game game) {
        return FogPresetService.status(game) + " · FoW+ " + state(game, FOWPlusService.isActive(game));
    }

    public static List<MessageTopLevelComponent> presetMenu(Game game) {
        String text = Texts.getBean()
                .render(
                        Msg.of("fow.panel.choose")
                                .with("status", FogPresetService.status(game))
                                .with("presets", FogPresetService.presetList(game)),
                        Lang.of(game),
                        game);
        FogPreset current = FogPresetService.matching(game).orElse(null);
        List<Button> presets = Arrays.stream(FogPreset.values())
                .map(preset -> preset == current
                        ? Buttons.gray(PRESET_PREVIEW_PREFIX + preset.getId(), preset.title(game))
                        : Buttons.blue(PRESET_PREVIEW_PREFIX + preset.getId(), preset.title(game)))
                .toList();
        return List.of(
                Container.of(TextDisplay.of(text)),
                ActionRow.of(presets),
                ActionRow.of(Buttons.gray(
                        TAB_PREFIX + FOWOptionCategory.COMMS, Msg.of("fow.panel.back.button"), Lang.of(game))));
    }

    public static List<MessageTopLevelComponent> presetPreview(Game game, FogPreset preset) {
        return List.of(
                Container.of(TextDisplay.of(FogPresetService.preview(game, preset))),
                ActionRow.of(
                        Buttons.green(
                                PRESET_APPLY_PREFIX + preset.getId(),
                                Msg.of("fow.panel.apply.button").with("preset", preset.title(game)),
                                Lang.of(game)),
                        Buttons.gray(PRESET_MENU, Msg.of("fow.panel.presetsBack.button"), Lang.of(game))));
    }

    public static List<MessageTopLevelComponent> fowPlusMenu(Game game) {
        boolean active = FOWPlusService.isActive(game);
        Button toggle = active
                ? Buttons.red(FOWPLUS_SET_PREFIX + false, Msg.of("fow.panel.disable.button"), Lang.of(game))
                : Buttons.green(FOWPLUS_SET_PREFIX + true, Msg.of("fow.panel.enable.button"), Lang.of(game));
        return List.of(
                Container.of(TextDisplay.of(fowPlusText(game))),
                ActionRow.of(
                        toggle,
                        Buttons.gray(
                                TAB_PREFIX + FOWOptionCategory.COMMS, Msg.of("fow.panel.back.button"), Lang.of(game))));
    }

    public static String fowPlusText(Game game) {
        boolean active = FOWPlusService.isActive(game);
        StringBuilder text = new StringBuilder(Texts.getBean()
                .render(Msg.of("fow.panel.forced").with("state", state(game, active)), Lang.of(game), game));
        for (var forced : FOWPlusService.FORCED_FOWPLUS_OPTIONS) {
            text.append("- ")
                    .append(forced.getLeft().title(game))
                    .append(": ")
                    .append(state(game, Boolean.TRUE.equals(forced.getRight())))
                    .append('\n');
        }
        text.append(Texts.getBean()
                .render(
                        Msg.of("fow.panel.rules").with("rules", FOWPlusService.playChanges(game)),
                        Lang.of(game),
                        game));
        return text.toString();
    }

    private static String panelHeader(Game game, FOWOptionCategory tab) {
        return Texts.getBean()
                .render(
                        Msg.of("fow.panel.heading").with("tab", tab.title(game)).with("status", status(game)),
                        Lang.of(game),
                        game);
    }

    private static Section optionSection(Game game, FOWOptionCategory tab, FOWOption option, String togglePrefix) {
        return ComponentPanel.toggleSection(
                option.title(game),
                option.description(game),
                isEnabled(game, option),
                accessory(game, tab, option, togglePrefix));
    }

    private static Button accessory(Game game, FOWOptionCategory tab, FOWOption option, String togglePrefix) {
        if (isLockedByFowPlus(game, option)) {
            return Buttons.gray(LOCKED_PREFIX + option, Msg.of("fow.panel.locked.button"), Lang.of(game))
                    .asDisabled();
        }
        if (option == FOWOption.STATUS_SUMMARY && FOWPlusService.isActive(game)) {
            return Buttons.gray(LOCKED_PREFIX + option, Msg.of("fow.panel.inactive.button"), Lang.of(game))
                    .asDisabled();
        }
        boolean enabled = isEnabled(game, option);
        String id = togglePrefix + tab + "_" + !enabled + "_" + option;
        return enabled
                ? Buttons.red(id, Msg.of("fow.panel.off.button"), Lang.of(game))
                : Buttons.green(id, Msg.of("fow.panel.on.button"), Lang.of(game));
    }

    private static List<Button> utilityButtons(Game game, FOWOptionCategory tab) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue(PRESET_MENU, Msg.of("fow.panel.presets.button"), Lang.of(game)));
        buttons.add(Buttons.blue(FOWPLUS_MENU, "FoW+ ..."));
        if (tab == FOWOptionCategory.COMMS && game.getFowOption(FOWOption.ANONYMOUS_COMMS)) {
            buttons.add(Buttons.blue(
                    AnonymousCommsService.SETTINGS_BUTTON, Msg.of("fow.panel.anonymous.button"), Lang.of(game)));
        }
        if (tab == FOWOptionCategory.FLOW) {
            buttons.add(Buttons.blue("gmQolSettings~MDL", Msg.of("fow.panel.qol.button"), Lang.of(game)));
            buttons.add(Buttons.blue(GmViewService.OPEN_BUTTON, Msg.of("fow.panel.activity.button"), Lang.of(game)));
        }
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return buttons;
    }

    private static boolean isLockedByFowPlus(Game game, FOWOption option) {
        return FOWPlusService.isActive(game)
                && FOWPlusService.FORCED_FOWPLUS_OPTIONS.stream().anyMatch(forced -> forced.getLeft() == option);
    }

    @ButtonHandler(OPTION_PREFIX)
    public static void changeFOWOptions(ButtonInteractionEvent event, Game game, String buttonID) {
        FOWOption option = applyToggle(game, buttonID.substring(OPTION_PREFIX.length()));
        ComponentPanel.show(event, optionsPanel(game, option.getCategory()));
    }

    public static FOWOption applyToggle(Game game, String toggle) {
        String[] parts = toggle.split("_", 3);
        FOWOption option = FOWOption.fromString(parts[2]);
        if (!isLockedByFowPlus(game, option)) {
            writeOption(game, option, Boolean.parseBoolean(parts[1]));
        }
        return option;
    }

    @ButtonHandler(TAB_PREFIX)
    public static void changeFOWOptionsCategory(ButtonInteractionEvent event, Game game, String buttonID) {
        FOWOptionCategory tab = FOWOptionCategory.fromString(buttonID.substring(TAB_PREFIX.length()));
        ComponentPanel.show(event, optionsPanel(game, tab));
    }

    @ButtonHandler(value = PRESET_MENU, save = false)
    public static void showPresetMenu(ButtonInteractionEvent event, Game game) {
        ComponentPanel.show(event, presetMenu(game));
    }

    @ButtonHandler(value = PRESET_PREVIEW_PREFIX, save = false)
    public static void showPresetPreview(ButtonInteractionEvent event, Game game, String buttonID) {
        FogPreset preset = FogPreset.fromId(buttonID.substring(PRESET_PREVIEW_PREFIX.length()));
        ComponentPanel.show(event, presetPreview(game, preset));
    }

    @ButtonHandler(PRESET_APPLY_PREFIX)
    public static void applyPreset(ButtonInteractionEvent event, Game game, String buttonID) {
        FogPreset preset = FogPreset.fromId(buttonID.substring(PRESET_APPLY_PREFIX.length()));
        FogPresetService.applyAndAnnounce(game, preset);
        ComponentPanel.show(event, optionsPanel(game, FOWOptionCategory.COMMS));
    }

    @ButtonHandler(value = FOWPLUS_MENU, save = false)
    public static void showFowPlusMenu(ButtonInteractionEvent event, Game game) {
        ComponentPanel.show(event, fowPlusMenu(game));
    }

    @ButtonHandler(FOWPLUS_SET_PREFIX)
    public static void setFowPlus(ButtonInteractionEvent event, Game game, String buttonID) {
        FOWPlusService.setActive(game, Boolean.parseBoolean(buttonID.substring(FOWPLUS_SET_PREFIX.length())));
        ComponentPanel.show(event, optionsPanel(game, FOWOptionCategory.COMMS));
    }

    public static boolean isEnabled(Game game, FOWOption option) {
        if (option == FOWOption.DISABLE_FRACTURE) return game.isNoFractureMode();
        if (option == FOWOption.BLIND_ACTIVATION) return FOWPlusService.blindActivationActive(game);
        return game.getFowOption(option);
    }

    private static void writeOption(Game game, FOWOption option, boolean value) {
        if (option == FOWOption.DISABLE_FRACTURE) {
            game.setNoFractureMode(value);
        } else {
            game.setFowOption(option, value);
        }
        if (value) disableConflictingCommsOption(game, option);
    }

    private static void disableConflictingCommsOption(Game game, FOWOption enabled) {
        if (enabled == FOWOption.ANONYMOUS_COMMS) {
            game.setFowOption(FOWOption.MANAGED_COMMS, false);
            AnonymousCommsService.offerManagedThreadCleanup(game);
        }
        if (enabled == FOWOption.MANAGED_COMMS) game.setFowOption(FOWOption.ANONYMOUS_COMMS, false);
    }

    public static String valueRepresentation(boolean value) {
        return value ? "✅" : "🚫";
    }
}
