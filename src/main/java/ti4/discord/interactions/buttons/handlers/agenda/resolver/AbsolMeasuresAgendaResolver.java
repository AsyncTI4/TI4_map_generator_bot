package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AgendaHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

public class AbsolMeasuresAgendaResolver implements ForAgainstAgendaResolver {
    @Override
    public String agendaId() {
        return "absol_measures";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        for (Player playerWL : AgendaHelper.getWinningVoters("for", game)) {
            ActionCardHelper.drawActionCards(playerWL, 2);
        }
        for (Player p2 : AgendaHelper.getLosingVoters("for", game)) {
            p2.setStrategicCC(p2.getStrategicCC());
        }
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                Texts.getBean().render(Msg.of("agenda.ballot.measures"), Lang.of(game), game));
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {}
}
