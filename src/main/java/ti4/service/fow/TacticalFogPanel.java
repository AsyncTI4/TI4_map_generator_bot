package ti4.service.fow;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.message.componentsV2.ComponentPanel;

@UtilityClass
public class TacticalFogPanel {

    public static final String SET = "Set_";
    public static final String HOMES = "Homes_";
    public static final String REMAP = "Remap_";
    public static final String CHART = "Chart";

    private static final String PREFIX = "tacticalFog";
    private static final String HOMES_PREFIX = PREFIX + HOMES;
    private static final String REMAP_PREFIX = PREFIX + REMAP;
    private static final String CHART_ID = PREFIX + CHART;

    public static void post(Game game) {
        ComponentPanel.post(GMService.getGMChannel(game), panel(game));
    }

    static List<MessageTopLevelComponent> panel(Game game) {
        List<Button> buttons = settingsButtons(game, PREFIX, false);
        buttons.add(Buttons.doneDeleteButtons(Lang.of(game)));
        return List.of(Container.of(TextDisplay.of(text(game))), ActionRow.of(buttons));
    }

    public static List<Button> settingsButtons(Game game, String prefix, boolean withOnOff) {
        List<Button> buttons = new ArrayList<>();
        if (withOnOff) {
            buttons.add(onOffButton(
                    prefix + SET, game.isTacticalFogMode(), "Turn Tactical Fog off", "Turn Tactical Fog on"));
        }
        buttons.add(onOffButton(
                prefix + HOMES, TacticalFogService.chartsHomeSystems(game), "Hide home systems", "Chart home systems"));
        buttons.add(onOffButton(
                prefix + REMAP,
                TacticalFogService.remapsChangedTiles(game),
                "Stop remapping changed tiles",
                "Remap changed tiles"));
        if (game.isTacticalFogMode()) {
            buttons.add(Buttons.blue(
                    prefix + CHART, TacticalFogService.isCharted(game) ? "Chart map again" : "Chart map now"));
        }
        return buttons;
    }

    private static Button onOffButton(String prefix, boolean on, String turnOffLabel, String turnOnLabel) {
        return on ? Buttons.red(prefix + false, turnOffLabel) : Buttons.green(prefix + true, turnOnLabel);
    }

    public static String text(Game game) {
        StringBuilder text = new StringBuilder("### Tactical Fog is ")
                .append(game.isTacticalFogMode() ? "on" : "off")
                .append('\n')
                .append(TacticalFogService.PLAY_CHANGES)
                .append("\n\n**Home systems:** ")
                .append(TacticalFogService.chartsHomeSystems(game) ? "charted" : "hidden")
                .append("\n**Changed tiles:** ")
                .append(TacticalFogService.remapsChangedTiles(game) ? "remapped" : "players keep the old chart")
                .append("\n**Chart:** ");
        if (TacticalFogService.isCharted(game)) {
            text.append(TacticalFogService.chartedSystems(game).size())
                    .append(" systems charted. Charting again replaces the chart with the current map,")
                    .append(" so systems added since then become charted too.");
        } else {
            text.append("the map is charted automatically when setup ends.")
                    .append(" Chart it now only once the map is final.");
        }
        return text.toString();
    }

    @ButtonHandler(HOMES_PREFIX)
    public static void setChartHomes(ButtonInteractionEvent event, Game game, String buttonID) {
        TacticalFogService.setChartsHomeSystems(game, Boolean.parseBoolean(buttonID.substring(HOMES_PREFIX.length())));
        ComponentPanel.show(event, panel(game));
    }

    @ButtonHandler(REMAP_PREFIX)
    public static void setRemap(ButtonInteractionEvent event, Game game, String buttonID) {
        TacticalFogService.setRemapsChangedTiles(game, Boolean.parseBoolean(buttonID.substring(REMAP_PREFIX.length())));
        ComponentPanel.show(event, panel(game));
    }

    @ButtonHandler(CHART_ID)
    public static void chart(ButtonInteractionEvent event, Game game) {
        TacticalFogService.chartAndAnnounce(game);
        ComponentPanel.show(event, panel(game));
    }
}
