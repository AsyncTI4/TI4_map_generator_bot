package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AgendaHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.message.MessageHelper;
import ti4.service.objectives.CustomObjective;

public class AbsolSeedsAgendaResolver implements ForAgainstAgendaResolver {
    @Override
    public String agendaId() {
        return "absol_seeds";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        var winOrLose = AgendaHelper.getPlayersWithMostPoints(game);
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(), "Custom public objective _Seed of an Empire_ has been added.");
        if (winOrLose.size() == 1) {
            Player playerWL = winOrLose.getFirst();
            Integer poIndex = game.addCustomPO(CustomObjective.SEED_OF_AN_EMPIRE, 1);
            game.scorePublicObjective(playerWL.getUserID(), poIndex);
            MessageHelper.sendMessageToChannel(
                    playerWL.getCorrectChannel(), playerWL.getRepresentation() + " scored _Seed of an Empire_.");
            Helper.checkEndGame(game, playerWL);
            game.setSpeakerUserID(playerWL.getUserID());
            MessageHelper.sendMessageToChannel(
                    playerWL.getCorrectChannel(),
                    playerWL.getRepresentation()
                            + " was made speaker and so must give each other player that voted \"for\" a promissory note.");
            for (Player p2 : AgendaHelper.getWinningVoters("for", game)) {
                if (p2 != playerWL) {
                    MessageHelper.sendMessageToChannelWithButtons(
                            playerWL.getCardsInfoThread(),
                            "You owe " + p2.getRepresentationNoPing() + "a promissory note.",
                            ButtonHelper.getForcedPNSendButtons(game, p2, playerWL));
                }
            }
        }
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        var winOrLose = AgendaHelper.getPlayersWithLeastPoints(game);
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(), "Custom public objective _Seed of an Empire_ has been added.");
        if (winOrLose.size() == 1) {
            Player playerWL = winOrLose.getFirst();
            Integer poIndex = game.addCustomPO(CustomObjective.SEED_OF_AN_EMPIRE, 1);
            game.scorePublicObjective(playerWL.getUserID(), poIndex);
            MessageHelper.sendMessageToChannel(
                    playerWL.getCorrectChannel(), playerWL.getRepresentation() + " scored _Seed of an Empire_.");
            Helper.checkEndGame(game, playerWL);
            ActionCardHelper.drawActionCards(playerWL, 3);
            playerWL.setFleetCC(playerWL.getFleetCC() + 1);
            playerWL.setTacticalCC(playerWL.getTacticalCC() + 1);
            playerWL.setStrategicCC(playerWL.getStrategicCC() + 1);
            MessageHelper.sendMessageToChannel(
                    playerWL.getCorrectChannel(),
                    playerWL.getRepresentation()
                            + " drew some action cards and has had a command token placed in each command pool.");
        }
    }
}
