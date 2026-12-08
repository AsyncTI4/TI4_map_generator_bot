package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.AgendaSummaryHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.image.tile.SystemContextImage;
import ti4.message.MessageHelper;
import ti4.service.agenda.IxthianArtifactService;
import ti4.service.emoji.PlanetEmojis;

public record ArtifactAgendaResolver(String agendaId) implements ForAgainstAgendaResolver {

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
        var ixthianButton = Buttons.green(
                "rollIxthian", Msg.of("agenda.resolve.artifact.roll.button"), Lang.of(game), PlanetEmojis.Mecatol);
        String msg = AgendaTexts.text(
                AgendaTexts.withRaw(Msg.of("agenda.resolve.artifact.roll"), "gamePing", game.getPing()), game);
        MessageHelper.sendMessageToChannelWithButton(game.getMainGameChannel(), msg, ixthianButton);
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        AgendaTexts.toGame(game, Msg.of("agenda.resolve.artifact.against"));
    }
}
