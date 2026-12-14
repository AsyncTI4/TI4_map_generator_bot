package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

public class ExecutionDirectiveAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "execution";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        Player player2 = game.getPlayerFromColorOrFaction(winner);
        if (player2 == null) return;
        String message = AgendaTexts.text(Msg.of("agenda.resolve.execution.discarded"), game);
        ActionCardHelper.discardRandomAC(event, game, player2, player2.getAcCount());
        game.setStoredValue("PublicExecution", player2.getFaction());
        if (game.getSpeakerUserID().equalsIgnoreCase(player2.getUserID())) {
            for (Player p4 : Helper.getSpeakerOrFullPriorityOrderFromPlayer(player2, game)) {
                if (p4 != player2) {
                    game.setSpeakerUserID(p4.getUserID());
                    message += " " + speakerPassed(game, p4);
                    break;
                }
            }
        }
        if (game.getStoredValue("oldSpeakerExecutiveOrder").equalsIgnoreCase(player2.getUserID())) {
            for (Player p4 : Helper.getSpeakerOrFullPriorityOrderFromPlayer(player2, game)) {
                if (p4 != player2) {
                    game.setStoredValue("oldSpeakerExecutiveOrder", p4.getUserID());
                    message += " " + speakerPassed(game, p4);
                    break;
                }
            }
        }
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
    }

    private static String speakerPassed(Game game, Player newSpeaker) {
        return AgendaTexts.text(
                AgendaTexts.withPlayer(
                        Msg.of("agenda.resolve.execution.speakerPassed"), newSpeaker, PlayerForm.REPRESENTATION),
                game);
    }
}
