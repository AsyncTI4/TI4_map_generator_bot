package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.i18n.Msg;
import ti4.model.Mapper;

public class AbolishmentAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "abolishment";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        AgendaTexts.toGame(
                game,
                AgendaTexts.withRaw(
                        Msg.of("agenda.resolve.abolishment"),
                        "law",
                        String.valueOf(Mapper.getAgendaTitleNoCap(winner))));
        game.removeLaw(winner);
    }
}
