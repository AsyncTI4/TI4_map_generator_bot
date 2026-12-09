package ti4.service.agenda;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.MessageEmbed;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;

@UtilityClass
public class LookAgendaService {

    public static void lookAtAgendas(Game game, Player player, int count, boolean lookFromBottom) {
        SupportedLanguage language = Lang.of(player);
        String sb = Texts.getBean()
                .render(
                        Msg.of("agenda.look.header")
                                .with("player", Arg.player(player, PlayerForm.UNFOGGED))
                                .with("count", Arg.count(count)),
                        language,
                        game);
        List<MessageEmbed> agendaEmbeds = getAgendaEmbeds(count, lookFromBottom, game, language);
        MessageHelper.sendMessageEmbedsToCardsInfoThread(player, sb, agendaEmbeds);
    }

    private static List<MessageEmbed> getAgendaEmbeds(
            int count, boolean fromBottom, Game game, SupportedLanguage language) {
        List<MessageEmbed> agendaEmbeds = new ArrayList<>();
        if (count > game.getAgendas().size()) {
            count = game.getAgendas().size();
        }
        for (int i = 0; i < count; i++) {
            String agendaID = fromBottom ? game.lookAtBottomAgenda(i) : game.lookAtTopAgenda(i);
            if (agendaID != null) {
                AgendaModel agenda = Mapper.getAgenda(agendaID);
                if (game.getSentAgendas().get(agendaID) != null) {
                    agendaEmbeds.add(AgendaModel.agendaIsInSomeonesHandEmbed(language));
                } else {
                    agendaEmbeds.add(agenda.getRepresentationEmbed(language));
                }
            }
        }
        return agendaEmbeds;
    }
}
