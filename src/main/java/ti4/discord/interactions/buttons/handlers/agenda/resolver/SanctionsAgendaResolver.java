package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Msg;

public class SanctionsAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "sanctions";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        if (!"for".equalsIgnoreCase(winner)) {
            for (Player playerWL : game.getRealPlayers()) {
                if (ButtonHelper.areActionCardsImmuneToLaws(playerWL)) continue;
                ActionCardHelper.discardRandomAC(event, game, playerWL, 1);
            }
            AgendaTexts.toGame(game, Msg.of("agenda.resolve.sanctions.against"));
        } else {
            for (Player playerWL : game.getRealPlayers()) {
                ButtonHelper.checkACLimit(game, playerWL);
            }
        }
    }
}
