package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperAgents;
import ti4.i18n.Msg;

public class ArticlesOfWarAgendaResolver implements ForAgainstAgendaResolver {
    @Override
    public String agendaId() {
        return "articles_war";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {}

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        List<Player> winOrLose = AgendaHelper.getLosingVoters("against", game);
        for (Player playerWL : winOrLose) {
            playerWL.setTg(playerWL.getTg() + 3);
            ButtonHelperAbilities.pillageCheck(playerWL, game);
            ButtonHelperAgents.resolveArtunoCheck(playerWL, 3);
        }
        AgendaTexts.toGame(game, Msg.of("agenda.resolve.articlesOfWar.against"));
    }
}
