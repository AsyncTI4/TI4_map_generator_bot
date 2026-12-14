package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.unit.CheckUnitContainmentService;

public class DefenseActAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "defense_act";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        if (!"for".equalsIgnoreCase(winner)) {
            for (Player player : game.getRealPlayers()) {
                if (!CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Pds)
                        .isEmpty()) {
                    MessageHelper.sendMessageToCorrectChannelWithButtons(
                            player,
                            AgendaTexts.withPlayer(
                                    Msg.of("agenda.resolve.defenseAct.destroyPds"), player, PlayerForm.REPRESENTATION),
                            ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(player, game, "pds", true));
                }
            }
            AgendaTexts.toGame(game, Msg.of("agenda.resolve.defenseAct.sent"));
        }
    }
}
