package ti4.discord.interactions.buttons.handlers.phases;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.handlers.planet.VanaheimLegendaryButtonHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.turn.EndTurnService;
import ti4.service.turn.TurnMessages;

@UtilityClass
class TurnEndButtonHandler {

    @ButtonHandler("turnEnd")
    public static void turnEnd(ButtonInteractionEvent event, Game game, Player player) {
        if (player.hasAbility("the_starlit_path")
                && game.getStoredValue("pathOf" + player.getFaction()).isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    TurnMessages.setPathBeforeEndingTurn(),
                    Lang.forCorrectChannel(player),
                    game);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player, TurnMessages.chooseNextPath(), ButtonHelper.getPathButtons(game, player));
            return;
        }
        if (game.isFowMode() && !player.isActivePlayer()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    TurnMessages.notActivePlayerToEndTurn(),
                    Lang.forCorrectChannel(player),
                    game);
            return;
        }
        CommanderUnlockCheckService.checkPlayer(player, "naaz", "empyrean", "ghost", "obsidian", "firmament");
        CommanderUnlockCheckService.checkPlayer(
                player,
                "nivyn",
                "ghoti",
                "zelian",
                "gledge",
                "mortheus",
                "hacan",
                "tyris",
                "lunarium",
                "zephyrion",
                "vyserix",
                "deep",
                "jotunn");
        if (VanaheimLegendaryButtonHandler.offerEndTurnRepair(event, game, player)) {
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        EndTurnService.endTurnAndUpdateMap(event, game, player);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
