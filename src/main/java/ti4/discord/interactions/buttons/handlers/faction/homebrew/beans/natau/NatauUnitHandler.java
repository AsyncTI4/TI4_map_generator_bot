package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.service.tactical.planet.NatauDeployButton;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class NatauUnitHandler {
    private static final String NATAU_DEPLOY = "natauDeploy_";

    @ButtonHandler(NATAU_DEPLOY)
    public static void deployMech(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String planet = buttonID.substring(NATAU_DEPLOY.length());
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        if (tile == null
                || !tile.getUnitHolders().containsKey(planet)
                || !NatauDeployButton.canDeploy(game, player, tile.getPosition())
                || !ButtonHelperFactionSpecific.vortexButtonAvailable(
                        game, Units.getUnitKey(UnitType.Mech, player.getColor()))) {
            return;
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), "1 mech " + planet);
        ButtonHelper.deleteButtonsWithPartialID(event, NATAU_DEPLOY);
        ti4.message.MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.natauUnit.committedASchismNatauMechTo")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));
    }
}
