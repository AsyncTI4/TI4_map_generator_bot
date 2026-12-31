package ti4.discord.interactions.buttons.handlers.tech.specific;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;

@UtilityClass
class DacxiveButtonHandler {

    @ButtonHandler("dacxive_")
    public static void daxcive(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String planet = buttonID.replace("dacxive_", "");
        Tile tile = game.getTileFromPlanet(planet);
        if (tile == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("common.planetNoLongerMap").build(Lang.of(event, game)));
            return;
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), "infantry " + planet);
        player.setDacxiveCounter(player.getDacxiveCounter() + 1);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("tech.dacxive.placed")
                                .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                                .with("planet", Helper.getPlanetRepresentation(planet, game))
                                .build(game)
                        + "\n"
                        + Msg.of("tech.dacxive.counter")
                                .with("count", player.getDacxiveCounter())
                                .build(game));
        ButtonHelper.deleteMessage(event);
    }
}
