package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.objectives.CustomObjective;

public record PoliticalCensureAgendaResolver(String agendaId) implements AgendaResolver {

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        Player player2 = game.getPlayerFromColorOrFaction(winner);
        if (player2 == null) {
            return;
        }
        StringBuilder message = new StringBuilder();
        Integer poIndex = game.addCustomPO(CustomObjective.POLITICAL_CENSURE, 1);
        message.append(Msg.of("agenda.resolve.customObjective.added")
                        .with("objective", "Political Censure")
                        .build(game))
                .append("\n");
        game.scorePublicObjective(player2.getUserID(), poIndex);
        if (!game.isFowMode()) {
            message.append(Msg.of("agenda.resolve.customObjective.scored")
                            .withPlayer(player2, PlayerForm.REPRESENTATION)
                            .with("objective", "Political Censure")
                            .build(game))
                    .append("\n");
        }
        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message.toString());
        Helper.checkEndGame(game, player2);
    }
}
