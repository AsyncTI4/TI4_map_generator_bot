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
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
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
                String message = Texts.getBean()
                        .render(
                                Msg.of("agenda.ballot.watch")
                                        .with("ping", watchPartyPing)
                                        .with("summary", AgendaSummaryHelper.getSummaryOfVotesWithoutHeader(game))
                                        .with("gameName", game.getName()),
                                Lang.of(game),
                                game);
                MessageHelper.sendMessageWithFile(watchParty, systemWithContext, message, false);
            }
        }
        var ixthianButton =
                Buttons.green("rollIxthian", Msg.of("agenda.ballot.roll.button"), Lang.of(game), PlanetEmojis.Mecatol);
        String msg =
                Texts.getBean().render(Msg.of("agenda.ballot.roll").with("ping", game.getPing()), Lang.of(game), game);
        MessageHelper.sendMessageToChannelWithButton(game.getMainGameChannel(), msg, ixthianButton);
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        MessageHelper.sendMessageToChannel(
                game.getMainGameChannel(),
                Texts.getBean().render(Msg.of("agenda.ballot.against"), Lang.of(game), game));
        Integer poIndex = game.addCustomPO(CustomObjective.IXTHIAN_REX_POINT, 1);
        StringBuilder message = new StringBuilder();
        message.append(Texts.getBean().render(Msg.of("agenda.ballot.added"), Lang.of(game), game));
        for (Player playerWL : game.getRealPlayers()) {
            if (playerWL.getPlanets().contains("mr")) {
                game.scorePublicObjective(playerWL.getUserID(), poIndex);
                message.append(Texts.getBean()
                        .render(
                                Msg.of("agenda.ballot.scored").with("player", playerWL.getRepresentation()),
                                Lang.of(game),
                                game));
                Helper.checkEndGame(game, playerWL);
            }
        }
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message.toString());
    }
}
