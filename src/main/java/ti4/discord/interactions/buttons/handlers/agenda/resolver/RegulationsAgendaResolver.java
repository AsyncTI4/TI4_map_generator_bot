package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

public class RegulationsAgendaResolver implements ForAgainstAgendaResolver {
    @Override
    public String agendaId() {
        return "regulations";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        for (Player p : game.getRealPlayers()) {
            if (p.getFleetCC() > 4) {
                p.setFleetCC(4);
                ButtonHelper.checkFleetInEveryTile(p, game);
            }
            if (p.getEffectiveFleetCC() > 4) {
                var buttons = ButtonHelper.getLoseFleetCCButtons(p);
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        p,
                        AgendaTexts.withRaw(
                                AgendaTexts.withPlayer(
                                        Msg.of("agenda.resolve.loseFleetTokensTo"), p, PlayerForm.REPRESENTATION),
                                "limit",
                                "4"),
                        buttons);
            }
        }

        AgendaTexts.toGame(
                game, AgendaTexts.withRaw(Msg.of("agenda.resolve.regulations.for"), "gamePing", game.getPing()));
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        for (Player playerB : game.getRealPlayers()) {
            playerB.setFleetCC(playerB.getFleetCC() + 1);
        }
        AgendaTexts.toGame(
                game, AgendaTexts.withRaw(Msg.of("agenda.resolve.regulations.against"), "gamePing", game.getPing()));
    }
}
