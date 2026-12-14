package ti4.service.leader;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;

@UtilityClass
public class NaaluCommanderService {

    public static void secondHalfOfNaaluCommander(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "naalucommander")) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.naaluOnly"), Lang.of(game), game));
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append(player.getRepresentationUnfogged()).append(" you are using the M'aban, the Naalu Commander:");
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, sb.toString());

        // Top Agenda
        AgendaHelper.sendTopAgendaToCardsInfoSkipCovert(game, player);

        // Bottom Agenda
        MessageEmbed embed = null;
        sb.setLength(0);
        sb.append("__**Bottom Agenda:**__\n");
        String agendaID = game.lookAtBottomAgenda(0);
        if (game.getSentAgendas().get(agendaID) != null) {
            embed = AgendaModel.agendaIsInSomeonesHandEmbed(Lang.of(player));
        } else if (agendaID != null) {
            embed = Mapper.getAgenda(agendaID).getRepresentationEmbed(Lang.of(player));
        } else {
            sb.append("Could not find agenda");
        }
        if (embed != null) {
            MessageHelper.sendMessageToChannelWithEmbed(player.getCardsInfoThread(), sb.toString(), embed);
        } else {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), sb.toString());
        }

        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    player.getRepresentation()
                            + " is using M'aban, the Naalu Commander, to look at the top & bottom agenda, and their neighbour's promissory notes.");
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue("naaluCPN", Msg.of("common.game.notes.button"), Lang.of(game)));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToEventChannelWithButtons(
                event,
                Texts.getBean().render(Msg.of("common.naaluCommander.canPressButtonIfWish"), Lang.of(game), game),
                buttons);
    }

    public static void naaluCommanderPN(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "naalucommander")) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.naaluOnly"), Lang.of(game), game));
            return;
        }

        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Player player_ : player.getAbilityNeighbours()) {
            if (!first) sb.append("\n\n");
            first = false;
            sb.append("## ").append(player_.getRepresentation(false, false)).append("'s ");
            sb.append(PromissoryNoteHelper.getPromissoryNoteCardInfo(game, player_, false, true));
        }

        MessageHelper.sendMessageToPlayerCardsInfoThread(player, sb.toString());
        ButtonHelper.deleteMessage(event);
    }
}
