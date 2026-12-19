package ti4.discord.interactions.buttons.handlers.actioncards;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.actioncard.DisableService;

@UtilityClass
class DisableButtonHandler {

    @ButtonHandler("resolveDisable")
    public static void resolveDisable(Player player, Game game, ButtonInteractionEvent event) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        if (tile == null || !DisableService.hasOpposingPds(game, tile, player)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("ac.disable.nothingToDisable").with("player", Arg.player(player, PlayerForm.UNFOGGED)),
                    Lang.forCorrectChannel(player),
                    game);
            return;
        }
        DisableService.activate(game, tile, player);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                game.isFowMode() ? player.getCorrectChannel() : event.getChannel(),
                Msg.of("ac.disable.resolved")
                        .with("player", Arg.player(player, PlayerForm.FACTION_EMOJI_OR_COLOR))
                        .with("system", Arg.raw(tile.getRepresentation(Lang.of(game)))),
                Lang.forCorrectChannel(player),
                game);
    }
}
