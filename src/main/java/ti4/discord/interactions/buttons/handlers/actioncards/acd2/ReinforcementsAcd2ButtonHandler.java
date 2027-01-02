package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;

@UtilityClass
class ReinforcementsAcd2ButtonHandler {

    @ButtonHandler("resolveReinforcements")
    public static void resolveReinforcements(Player player, Game game, ButtonInteractionEvent event) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        if (tile == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.reinforcementsAcd2.noActiveSystem")
                            .withPlayer(player)
                            .build(game));
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        AddUnitService.addUnits(event, tile, game, player.getColor(), "2 fighter");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.reinforcementsAcd2.placed")
                        .withFaction(player)
                        .with("system", tile.getRepresentation(Lang.of(game)))
                        .build(game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
