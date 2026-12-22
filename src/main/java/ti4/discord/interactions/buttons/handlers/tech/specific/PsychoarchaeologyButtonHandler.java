package ti4.discord.interactions.buttons.handlers.tech.specific;

import lombok.experimental.UtilityClass;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class PsychoarchaeologyButtonHandler {

    @ButtonHandler("getPsychoButtons")
    public static void offerPsychoButtons(Player player, Game game) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("tech.psychoarchaeology.choose")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                ButtonHelper.getPsychoTechPlanets(game, player));
    }
}
