package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.CommandCounterHelper;
import ti4.i18n.Msg;

public class SharedResearchAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "shared_research";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        if (!"for".equalsIgnoreCase(winner)) {
            for (Player player : game.getRealPlayers()) {
                Tile tile = player.getHomeSystemTile();
                if (tile != null) {
                    CommandCounterHelper.addCC(event, player, tile);
                }
            }
            AgendaTexts.toGame(game, Msg.of("agenda.resolve.sharedResearch.against"));
        }
    }
}
