package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AgendaSummaryHelper;
import ti4.helpers.Helper;
import ti4.image.tile.SystemContextImage;
import ti4.message.MessageHelper;
import ti4.service.agenda.IxthianArtifactService;
import ti4.service.emoji.PlanetEmojis;
import ti4.service.objectives.CustomObjective;

public class AbsolArtifactAgendaResolver implements ForAgainstAgendaResolver {
    @Override
    public String agendaId() {
        return "absol_artifact";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        TextChannel watchParty = IxthianArtifactService.watchPartyChannel(game);
        String watchPartyPing = IxthianArtifactService.watchPartyPing(game);
        if (watchParty != null && !game.isFowMode()) {
            Tile tile = game.getMecatolTile();
            if (tile != null) {
                FileUpload systemWithContext = SystemContextImage.upload(game, event, 1, tile.getPosition());
                String message = "# _Ixthian Artifact_ has resolved! " + watchPartyPing + "\n"
                        + AgendaSummaryHelper.getSummaryOfVotes(game, true).replace("# _Ixthian Artifact_\n", "")
                        + "\nSurrounding Mecatol Rex in " + game.getName() + ".";
                MessageHelper.sendMessageWithFile(watchParty, systemWithContext, message, false);
            }
        }
        var ixthianButton = Buttons.green("rollIxthian", "Roll Ixthian Artifact", PlanetEmojis.Mecatol);
        String msg = game.getPing() + "Click this button to roll for _Ixthian Artifact_! 🥁";
        MessageHelper.sendMessageToChannelWithButton(game.getMainGameChannel(), msg, ixthianButton);
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), "Against on _Ixthian Artifact_‽ Disgraceful.");
        Integer poIndex = game.addCustomPO(CustomObjective.IXTHIAN_REX_POINT, 1);
        StringBuilder message = new StringBuilder();
        message.append("Custom objective _Ixthian Rex Point_ has been added.\n");
        for (Player playerWL : game.getRealPlayers()) {
            if (playerWL.getPlanets().contains("mr")) {
                game.scorePublicObjective(playerWL.getUserID(), poIndex);
                message.append(playerWL.getRepresentation()).append(" scored _Ixthian Rex Point_.\n");
                Helper.checkEndGame(game, playerWL);
            }
        }
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message.toString());
    }
}
