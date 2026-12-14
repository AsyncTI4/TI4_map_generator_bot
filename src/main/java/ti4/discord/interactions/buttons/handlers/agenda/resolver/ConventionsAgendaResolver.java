package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AgendaHelper;
import ti4.i18n.Msg;

public class ConventionsAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "conventions";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        if (!"for".equalsIgnoreCase(winner)) {
            List<Player> winOrLose = AgendaHelper.getWinningVoters(winner, game);
            for (Player playerWL : winOrLose) {
                ActionCardHelper.discardRandomAC(event, game, playerWL, playerWL.getAcCount());
            }
            AgendaTexts.toGame(game, Msg.of("agenda.resolve.conventions.against"));
        }
    }
}
