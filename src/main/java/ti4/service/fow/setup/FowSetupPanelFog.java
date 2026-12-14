package ti4.service.fow.setup;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.GuardedBy;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.componentsV2.PanelView;
import ti4.service.fow.AnonymousCommsService;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.FogPreset;
import ti4.service.fow.FogPresetService;
import ti4.service.option.FOWOptionService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.option.FOWOptionService.FOWOptionCategory;

@GuardedBy(FowSetupPanelGuard.class)
final class FowSetupPanelFog {

    private static final String PRESET_PREFIX = "fowWizFogPreset_";
    private static final String APPLY_PREFIX = "fowWizFogApply_";
    private static final String TAB_PREFIX = "fowWizFogTab_";
    private static final String TOGGLE_PREFIX = "fowWizFogOpt_";
    private static final String FOWPLUS = "fowWizFogPlusMenu";
    private static final String FOWPLUS_SET_PREFIX = "fowWizFowPlusTurn_";
    private static final String PRESET_SUBVIEW = "fog:preset:";
    private static final String OPTIONS_SUBVIEW = "fog:options:";
    private static final String FOWPLUS_SUBVIEW = "fog:plus";

    private FowSetupPanelFog() {}

    static PanelView view(Game game, FowSetupWizardState state) {
        String subView = StringUtils.defaultString(state.getSubView());
        if (subView.startsWith(PRESET_SUBVIEW)) {
            return presetPreview(game, FogPreset.fromId(subView.substring(PRESET_SUBVIEW.length())));
        }
        if (subView.startsWith(OPTIONS_SUBVIEW)) {
            return options(game, FOWOptionCategory.valueOf(subView.substring(OPTIONS_SUBVIEW.length())));
        }
        if (FOWPLUS_SUBVIEW.equals(subView)) {
            return fowPlus(game);
        }
        return overview(game);
    }

    private static PanelView overview(Game game) {
        StringBuilder text = new StringBuilder("**")
                .append(FOWOptionService.status(game))
                .append(Texts.getBean().render(Msg.of("fow.panel.explain"), Lang.of(game), game))
                .append(FogPresetService.presetList(game))
                .append("\n\n");
        for (FOWOptionCategory category : FOWOptionCategory.values()) {
            List<String> on = FOWOptionService.optionsIn(category).stream()
                    .filter(option -> FOWOptionService.isEnabled(game, option))
                    .map(option -> option.title(game))
                    .toList();
            text.append("**")
                    .append(category.title(game))
                    .append(":** ")
                    .append(
                            on.isEmpty()
                                    ? Texts.getBean().render(Msg.of("fow.panel.allOff"), Lang.of(game), game)
                                    : String.join(", ", on))
                    .append('\n');
        }
        FogPreset current = FogPresetService.matching(game).orElse(null);
        List<Button> presets = new ArrayList<>();
        for (FogPreset preset : FogPreset.values()) {
            presets.add(
                    preset == current
                            ? Buttons.gray(PRESET_PREFIX + preset.getId(), preset.title(game))
                            : Buttons.blue(PRESET_PREFIX + preset.getId(), preset.title(game)));
        }
        List<Button> tools = List.of(
                Buttons.blue(TAB_PREFIX + FOWOptionCategory.COMMS, Msg.of("fow.panel.fine.button"), Lang.of(game)),
                Buttons.blue(FOWPLUS, "FoW+ ..."));
        List<ContainerChildComponent> body = List.of(TextDisplay.of(text.toString()));
        return PanelView.of(body, List.of(ActionRow.of(presets), ActionRow.of(tools)));
    }

    private static PanelView presetPreview(Game game, FogPreset preset) {
        List<ContainerChildComponent> body = List.of(TextDisplay.of(FogPresetService.preview(game, preset)));
        List<Button> buttons = List.of(
                Buttons.green(
                        APPLY_PREFIX + preset.getId(),
                        Msg.of("fow.panel.apply.button").with("preset", preset.title(game)),
                        Lang.of(game)),
                FowSetupPanel.backButton(game));
        return PanelView.subView(body, List.of(ActionRow.of(buttons)), false);
    }

    private static PanelView options(Game game, FOWOptionCategory tab) {
        List<ContainerChildComponent> body = new ArrayList<>();
        body.add(TextDisplay.of(Texts.getBean()
                .render(Msg.of("fow.panel.wizardHeading").with("tab", tab.title(game)), Lang.of(game), game)));
        body.addAll(FOWOptionService.optionSections(game, tab, TOGGLE_PREFIX));
        List<Button> tools = new ArrayList<>();
        tools.add(Buttons.blue(FOWPLUS, "FoW+ ..."));
        if (tab == FOWOptionCategory.COMMS && game.getFowOption(FOWOption.ANONYMOUS_COMMS)) {
            tools.add(Buttons.blue(
                    AnonymousCommsService.SETTINGS_BUTTON, Msg.of("fow.panel.anonymous.button"), Lang.of(game)));
        }
        if (tab == FOWOptionCategory.FLOW) {
            tools.add(Buttons.blue("gmQolSettings~MDL", Msg.of("fow.panel.qol.button"), Lang.of(game)));
        }
        tools.add(FowSetupPanel.backButton(game));
        return PanelView.subView(
                body,
                List.of(ActionRow.of(FOWOptionService.tabButtons(game, tab, TAB_PREFIX)), ActionRow.of(tools)),
                false);
    }

    private static PanelView fowPlus(Game game) {
        boolean active = FOWPlusService.isActive(game);
        Button toggle = active
                ? Buttons.red(FOWPLUS_SET_PREFIX + false, Msg.of("fow.panel.disable.button"), Lang.of(game))
                : Buttons.green(FOWPLUS_SET_PREFIX + true, Msg.of("fow.panel.enable.button"), Lang.of(game));
        List<ContainerChildComponent> body = List.of(TextDisplay.of(FOWOptionService.fowPlusText(game)));
        return PanelView.subView(body, List.of(ActionRow.of(toggle, FowSetupPanel.backButton(game))), false);
    }

    @ButtonHandler(value = PRESET_PREFIX)
    static void previewPreset(ButtonInteractionEvent event, Game game, String buttonID) {
        FogPreset preset = FogPreset.fromId(buttonID.substring(PRESET_PREFIX.length()));
        FowSetupPanel.openSubView(event, game, PRESET_SUBVIEW + preset.getId(), null);
    }

    @ButtonHandler(APPLY_PREFIX)
    static void applyPreset(ButtonInteractionEvent event, Game game, String buttonID) {
        FogPreset preset = FogPreset.fromId(buttonID.substring(APPLY_PREFIX.length()));
        FogPresetService.applyAndAnnounce(game, preset);
        FowSetupPanel.openSubView(event, game, null, "Applied the " + preset.title(game) + " preset.");
    }

    @ButtonHandler(TAB_PREFIX)
    static void openOptionsTab(ButtonInteractionEvent event, Game game, String buttonID) {
        FOWOptionCategory tab = FOWOptionCategory.valueOf(buttonID.substring(TAB_PREFIX.length()));
        FowSetupPanel.openSubView(event, game, OPTIONS_SUBVIEW + tab.name(), null);
    }

    @ButtonHandler(TOGGLE_PREFIX)
    static void toggleOption(ButtonInteractionEvent event, Game game, String buttonID) {
        FOWOption option = FOWOptionService.applyToggle(game, buttonID.substring(TOGGLE_PREFIX.length()));
        FowSetupPanel.openSubView(
                event, game, OPTIONS_SUBVIEW + option.getCategory().name(), null);
    }

    @ButtonHandler(FOWPLUS)
    static void openFowPlus(ButtonInteractionEvent event, Game game) {
        FowSetupPanel.openSubView(event, game, FOWPLUS_SUBVIEW, null);
    }

    @ButtonHandler(FOWPLUS_SET_PREFIX)
    static void setFowPlus(ButtonInteractionEvent event, Game game, String buttonID) {
        boolean active = Boolean.parseBoolean(buttonID.substring(FOWPLUS_SET_PREFIX.length()));
        FOWPlusService.setActive(game, active);
        FowSetupPanel.openSubView(event, game, null, "FoW+ turned " + (active ? "on" : "off") + ".");
    }
}
