package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RelicHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;

public class MinisterAntiquitiesAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "minister_antiquities";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        Player player2 = game.getPlayerFromColorOrFaction(winner);
        if (player2 == null) return;
        AgendaTexts.toChannel(
                event.getChannel(),
                game,
                AgendaTexts.withPlayer(
                        Msg.of("agenda.resolve.ministerAntiquities.drawing"), player2, PlayerForm.REPRESENTATION));
        RelicHelper.drawRelicAndNotify(player2, event, game);
    }
}
