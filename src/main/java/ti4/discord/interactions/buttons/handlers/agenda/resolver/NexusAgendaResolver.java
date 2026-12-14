package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.model.Mapper;

public class NexusAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "nexus";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        if (!"for".equalsIgnoreCase(winner)) {
            Tile tile = game.getMecatolTile();
            if (tile != null) {
                String tokenFilename = Mapper.getTokenID("gamma");
                tile.addToken(tokenFilename, Constants.SPACE);
                AgendaTexts.toGame(game, Msg.of("agenda.resolve.nexus.against"));
            }
        }
    }
}
