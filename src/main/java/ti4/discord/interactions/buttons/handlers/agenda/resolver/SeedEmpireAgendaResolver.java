package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AgendaHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.objectives.CustomObjective;

public class SeedEmpireAgendaResolver implements ForAgainstAgendaResolver {
    private static final String SEED_OF_AN_EMPIRE = "Seed of an Empire";

    @Override
    public String agendaId() {
        return "seed_empire";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        Integer poIndex = game.addCustomPO(CustomObjective.SEED_OF_AN_EMPIRE, 1);
        List<Player> winOrLose = AgendaHelper.getPlayersWithMostPoints(game);
        AgendaTexts.toGame(
                game,
                AgendaTexts.withRaw(Msg.of("agenda.resolve.customObjective.added"), "objective", SEED_OF_AN_EMPIRE));
        for (Player playerWL : winOrLose) {
            game.scorePublicObjective(playerWL.getUserID(), poIndex);
            MessageHelper.sendMessageToCorrectChannel(
                    playerWL,
                    AgendaTexts.withRaw(
                            AgendaTexts.withPlayer(
                                    Msg.of("agenda.resolve.customObjective.scored"),
                                    playerWL,
                                    PlayerForm.REPRESENTATION),
                            "objective",
                            SEED_OF_AN_EMPIRE));
            Helper.checkEndGame(game, playerWL);
            if (playerWL.getTotalVictoryPoints() >= game.getVp()) {
                break;
            }
        }
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        Integer poIndex = game.addCustomPO(CustomObjective.SEED_OF_AN_EMPIRE, 1);
        List<Player> winOrLose = AgendaHelper.getPlayersWithLeastPoints(game);
        AgendaTexts.toGame(
                game,
                AgendaTexts.withRaw(Msg.of("agenda.resolve.customObjective.added"), "objective", SEED_OF_AN_EMPIRE));
        for (Player playerWL : winOrLose) {
            game.scorePublicObjective(playerWL.getUserID(), poIndex);
            MessageHelper.sendMessageToCorrectChannel(
                    playerWL,
                    AgendaTexts.withRaw(
                            AgendaTexts.withPlayer(
                                    Msg.of("agenda.resolve.customObjective.scored"),
                                    playerWL,
                                    PlayerForm.REPRESENTATION),
                            "objective",
                            SEED_OF_AN_EMPIRE));
            Helper.checkEndGame(game, playerWL);
            if (playerWL.getTotalVictoryPoints() >= game.getVp()) {
                break;
            }
        }
    }
}
