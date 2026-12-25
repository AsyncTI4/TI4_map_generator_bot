package ti4.discord.interactions.buttons.handlers.planet;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.commodities.CommodityConversionService;

@UtilityClass
class TradeStationButtonHandler {

    @ButtonHandler("startTradeStationConvert")
    public static void startTradeStationConvert(ButtonInteractionEvent event, Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        String onlyPlanet = null;
        for (String planet : player.getReadiedPlanets()) {
            Planet station = game.getPlanetsInfo().get(planet);
            if (station == null || !station.isSpaceStation(game)) {
                continue;
            }
            onlyPlanet = planet;
            buttons.add(Buttons.gray("useTradeStation_" + planet, Helper.getPlanetRepresentation(planet, game)));
        }
        if (buttons.size() == 1) {
            useTradeStation(event, player, game, "useTradeStation_" + onlyPlanet);
            return;
        } else if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("planet.tradeStation.none")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .build(game));
            return;
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("planet.tradeStation.choose")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("count", player.getCommodities())
                        .build(game),
                buttons);
    }

    @ButtonHandler("useTradeStation")
    private static void useTradeStation(ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        String planet = buttonID.split("_")[1];
        player.exhaustPlanet(planet);
        CommodityConversionService.convertAllComm(event, player, game);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("planet.tradeStation.used")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("station", Helper.getPlanetRepresentation(planet, game))
                        .with("count", player.getCommodities())
                        .build(game));
    }
}
