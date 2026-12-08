package ti4.discord.interactions.buttons.handlers.agenda;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class DrawAgendaButtonHandler {

    @ButtonHandler("drawAgenda_2")
    public static void drawAgenda2(ButtonInteractionEvent event, Game game, Player player) {
        if (!game.getStoredValue("hasntSetSpeaker").isEmpty() && !game.isHomebrewSCMode()) {
            MessageHelper.sendMessageToCorrectChannel(
                    player, AgendaTexts.withPlayer(Msg.of("agenda.draw.speakerFirst"), player, PlayerForm.UNFOGGED));
            return;
        }
        AgendaHelper.drawAgenda(2, game, player);
        MessageHelper.sendMessageToCorrectChannel(
                player, AgendaTexts.withPlayer(Msg.of("agenda.draw.drew"), player, PlayerForm.UNFOGGED_NO_PING));
        ButtonHelper.deleteMessage(event);
    }
}
