package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.game.Game;
import ti4.helpers.AgendaHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;

public class AbsolConstitutionAgendaResolver implements ForAgainstAgendaResolver {
    @Override
    public String agendaId() {
        return "absol_constitution";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        List<String> laws = new ArrayList<>(game.getLaws().keySet());
        for (String law : laws) {
            game.removeLaw(law);
        }
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(), Texts.getBean().render(Msg.of("agenda.ballot.laws"), Lang.of(game), game));
        int counter = 40;
        boolean lawFound = false;
        var discardedAgendas = new ArrayList<String>();
        while (counter > 0 && !lawFound) {
            counter--;
            String id2 = game.revealAgenda(true);
            AgendaModel agendaDetails = Mapper.getAgenda(id2);
            if ("law".equalsIgnoreCase(agendaDetails.getType())) {
                lawFound = true;
                game.putAgendaBackIntoDeckOnTop(id2);
                AgendaHelper.revealAgenda(event, false, game, game.getMainGameChannel());
                // MessageHelper.sendMessageToChannel(game.getMainGameChannel(), "Shuffled the found agendas back in.");
                for (String id3 : discardedAgendas) {
                    game.putAgendaBackIntoDeckOnTop(id3);
                }
                if (!discardedAgendas.isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            game.getMainGameChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("agenda.ballot.shuffled")
                                                    .with("agendas", String.join(", ", discardedAgendas)),
                                            Lang.of(game),
                                            game));
                    game.shuffleAgendas();
                }

            } else {
                discardedAgendas.add(id2);
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("agenda.ballot.found").with("agenda", agendaDetails.getName()),
                                        Lang.of(game),
                                        game));
            }
        }
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {}
}
