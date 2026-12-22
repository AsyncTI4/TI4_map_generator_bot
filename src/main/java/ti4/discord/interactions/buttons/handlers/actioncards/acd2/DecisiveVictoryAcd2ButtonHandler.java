package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.RemoveCommandCounterService;

@UtilityClass
class DecisiveVictoryAcd2ButtonHandler {

    @ButtonHandler("resolveDecisiveVictory")
    public static void resolveDecisiveVictory(Player player, Game game, ButtonInteractionEvent event) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        if (tile == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + " could not resolve _Decisive Victory_ because there is no active system.");
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }

        RemoveCommandCounterService.fromTile(player.getColor(), tile, game);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.decisiveVictoryAcd2.resolvedDecisiveVictoryAndRemovedTheir")
                        .with("faction", Arg.player(player, PlayerForm.FACTION_EMOJI_OR_COLOR))
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
