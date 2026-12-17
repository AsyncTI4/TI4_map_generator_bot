package ti4.discord.interactions.buttons.handlers.faction.base.xxcha;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
class XxchaAgentButtonHandler {

    @ButtonHandler("xxchaAgentRemoveInfantry_")
    public static void resolveXxchaAgentInfantryRemoval(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) return;
        String planet = buttonID.split("_")[2];
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        ButtonHelper.deleteMessage(event);
        RemoveUnitService.removeUnits(
                event, game.getTileFromPlanet(planet), game, p2.getColor(), "1 infantry " + planet);
        ButtonHelper.resolveInfantryRemoval(p2, 1, game.getTileFromPlanet(planet));
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("common.faction.xxcha.agent.removed")
                        .with("player", player.getRepresentationUnfogged())
                        .with("planet", planetRep)
                        .build(player));
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                Msg.of("common.faction.xxcha.agent.removedYours")
                        .with("player", p2.getRepresentationUnfogged())
                        .with("planet", planetRep)
                        .build(p2));
    }
}
