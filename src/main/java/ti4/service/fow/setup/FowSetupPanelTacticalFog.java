package ti4.service.fow.setup;

import java.util.List;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.GuardedBy;
import ti4.game.Game;
import ti4.message.componentsV2.PanelView;
import ti4.service.fow.TacticalFogPanel;
import ti4.service.fow.TacticalFogService;

@GuardedBy(FowSetupPanelGuard.class)
final class FowSetupPanelTacticalFog {

    static final String SUBVIEW = "type:tactical";

    private static final String PREFIX = "fowWizTactical";
    private static final String OPEN = PREFIX + "Open";
    private static final String SET_PREFIX = PREFIX + TacticalFogPanel.SET;
    private static final String HOMES_PREFIX = PREFIX + TacticalFogPanel.HOMES;
    private static final String REMAP_PREFIX = PREFIX + TacticalFogPanel.REMAP;
    private static final String CHART = PREFIX + TacticalFogPanel.CHART;

    private FowSetupPanelTacticalFog() {}

    static Button openButton() {
        return Buttons.green(OPEN, "Tactical Fog");
    }

    static PanelView view(Game game) {
        List<ContainerChildComponent> body = List.of(TextDisplay.of(TacticalFogPanel.text(game)));
        List<Button> buttons = TacticalFogPanel.settingsButtons(game, PREFIX, true);
        buttons.add(FowSetupPanel.backButton(game));
        return PanelView.subView(body, List.of(ActionRow.of(buttons)), false);
    }

    @ButtonHandler(OPEN)
    static void open(ButtonInteractionEvent event, Game game) {
        FowSetupPanel.openSubView(event, game, SUBVIEW, null);
    }

    @ButtonHandler(SET_PREFIX)
    static void setActive(ButtonInteractionEvent event, Game game, String buttonID) {
        boolean active = Boolean.parseBoolean(buttonID.substring(SET_PREFIX.length()));
        TacticalFogService.setActive(game, active);
        FowSetupPanel.openSubView(event, game, SUBVIEW, "Tactical Fog turned " + (active ? "on" : "off") + ".");
    }

    @ButtonHandler(HOMES_PREFIX)
    static void setChartHomes(ButtonInteractionEvent event, Game game, String buttonID) {
        boolean chartHomes = Boolean.parseBoolean(buttonID.substring(HOMES_PREFIX.length()));
        TacticalFogService.setChartsHomeSystems(game, chartHomes);
        FowSetupPanel.openSubView(
                event, game, SUBVIEW, "Home systems are now " + (chartHomes ? "charted" : "hidden") + ".");
    }

    @ButtonHandler(REMAP_PREFIX)
    static void setRemap(ButtonInteractionEvent event, Game game, String buttonID) {
        boolean remap = Boolean.parseBoolean(buttonID.substring(REMAP_PREFIX.length()));
        TacticalFogService.setRemapsChangedTiles(game, remap);
        FowSetupPanel.openSubView(
                event, game, SUBVIEW, "Changed tiles are " + (remap ? "now remapped" : "no longer remapped") + ".");
    }

    @ButtonHandler(CHART)
    static void chart(ButtonInteractionEvent event, Game game) {
        TacticalFogService.chartAndAnnounce(game);
        FowSetupPanel.openSubView(event, game, SUBVIEW, "Map charted.");
    }
}
