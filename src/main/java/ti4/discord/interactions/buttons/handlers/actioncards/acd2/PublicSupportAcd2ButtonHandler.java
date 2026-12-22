package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.AgendaRiderHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class PublicSupportAcd2ButtonHandler {

    @ButtonHandler("resolvePublicSupport")
    public static void resolvePublicSupport(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        if (isPlanetElectAgenda(game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + ", choose an outcome of this elect-planet agenda aloud for _Public Support_. Each player"
                            + " who casts votes for that outcome casts 3 additional votes and draws 1 action card"
                            + " (resolve manually).");
            return;
        }
        List<Button> buttons;
        try {
            buttons = AgendaRiderHelper.getAgendaButtons(
                    null, game, player.factionButtonChecker() + "publicSupportChoose");
        } catch (Exception e) {
            buttons = new ArrayList<>();
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged()
                            + ", could not generate outcome buttons for _Public Support_. Choose an outcome aloud and"
                            + " resolve manually.");
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", choose 1 outcome of this agenda for _Public Support_.",
                buttons);
    }

    @ButtonHandler("publicSupportChoose_")
    public static void resolvePublicSupportChoose(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String outcome = buttonID.replace("publicSupportChoose_", "");
        if (outcome.startsWith("_")) {
            outcome = outcome.substring(1);
        }
        game.recordPublicSupport(outcome, game.isFowMode() ? player.getColor() : player.getFaction());
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("agenda.publicSupport.chosen")
                        .with(
                                "player",
                                Arg.raw(FoWHelper.actorOrAnon(
                                        game,
                                        player,
                                        Msg.of(Arg.FOG_SOMEONE_CAPITAL).build(game))))
                        .with("outcome", Arg.raw(AgendaHelper.getAgendaOutcomeName(game, outcome, true)))
                        .build(game));
    }

    private static boolean isPlanetElectAgenda(Game game) {
        try {
            String details = game.getCurrentAgendaInfo().split("_")[1];
            return details.toLowerCase().contains("planet");
        } catch (Exception e) {
            return false;
        }
    }
}
