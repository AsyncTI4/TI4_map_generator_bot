package ti4.discord.interactions.buttons.handlers.tech.specific;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class IntegratedEconomyButtonHandler {

    @ButtonHandler("integratedBuild_")
    public static void integratedBuild(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String planet = buttonID.split("_")[1];
        Tile tile = game.getTileFromPlanet(planet);
        UnitHolder uH = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
        int resources = 0;
        if (uH instanceof Planet plan) {
            resources = plan.getResources();
        }
        List<Button> buttons = Helper.getPlaceUnitButtons(event, player, game, tile, "integrated" + planet, "place");
        String message = Msg.of("tactical.production.integrated")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("tech", Arg.model(ModelType.TECHNOLOGY, "ie"))
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .with("resources", resources)
                        .build(game)
                + "\n"
                + ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile);
        MessageHelper.sendSpendSummaryToChannel(player.getCorrectChannel(), message);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), Msg.of("common.produceUnits").build(game), buttons);
        ButtonHelper.deleteMessage(event);
    }
}
