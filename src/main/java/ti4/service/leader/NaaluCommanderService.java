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
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.AgendaModel;
import ti4.model.Mapper;

@UtilityClass
public class NaaluCommanderService {

    public static void secondHalfOfNaaluCommander(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "naalucommander")) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("leader.onlyPlayersAccessMabanNaalu").build(game));
            return;
        }

        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player, Msg.of("leader.naaluCommander.using").withPlayer(player, PlayerForm.UNFOGGED));

        // Top Agenda
        AgendaHelper.sendTopAgendaToCardsInfoSkipCovert(game, player);

        // Bottom Agenda
        MessageEmbed embed = null;
        StringBuilder sb = new StringBuilder(Msg.of("agenda.look.bottomHeader").build(player)).append('\n');
        String agendaID = game.lookAtBottomAgenda(0);
        if (game.getSentAgendas().get(agendaID) != null) {
            embed = AgendaModel.agendaIsInSomeonesHandEmbed(Lang.of(player));
        } else if (agendaID != null) {
            embed = Mapper.getAgenda(agendaID).getRepresentationEmbed(Lang.of(player));
        } else {
            sb.append(Msg.of("agenda.look.notFound").build(player));
        }
        if (embed != null) {
            MessageHelper.sendMessageToChannelWithEmbed(player.getCardsInfoThread(), sb.toString(), embed);
        } else {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), sb.toString());
        }

        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Msg.of("leader.naaluCommander.looked").withPlayer(player).build(game));
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue("naaluCPN", Msg.of("leader.viewPromissoryNotes.button"), Lang.of(game)));
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToEventChannelWithButtons(
                event, Msg.of("leader.naaluCommander.canPressButtonIfWish").build(game), buttons);
    }

    public static void naaluCommanderPN(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "naalucommander")) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("leader.onlyPlayersAccessMabanNaalu").build(game));
            return;
        }

        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Player player_ : player.getAbilityNeighbours()) {
            if (!first) sb.append("\n\n");
            first = false;
            sb.append(Msg.of("leader.naaluCommander.neighborNotes")
                    .withPlayer(player_, PlayerForm.REPRESENTATION_NO_PING)
                    .with(
                            "notes",
                            PromissoryNoteHelper.getPromissoryNoteCardInfo(game, player_, false, true, Lang.of(player)))
                    .build(player));
        }

        MessageHelper.sendMessageToPlayerCardsInfoThread(player, sb.toString());
        ButtonHelper.deleteMessage(event);
    }
}
