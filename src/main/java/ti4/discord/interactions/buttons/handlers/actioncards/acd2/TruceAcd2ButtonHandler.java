package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class TruceAcd2ButtonHandler {

    @ButtonHandler("resolveTruce")
    public static void resolveTruce(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.truceAcd2.resolved")
                        .withPlayer(player)
                        .with("owner", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game));
    }
}
