package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.abilities.MahactTokenService;

public class ClandestineAgendaResolver implements ForAgainstAgendaResolver {
    @Override
    public String agendaId() {
        return "cladenstine";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        for (Player player : game.getRealPlayers()) {
            List<Button> buttons = ButtonHelper.getLoseCCButtons(player);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    player,
                    AgendaTexts.withRaw(
                            AgendaTexts.withPlayer(
                                    Msg.of("agenda.resolve.loseCommandTokens"), player, PlayerForm.UNFOGGED),
                            "tokens",
                            player.getCCRepresentation()),
                    buttons);
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        }
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        for (Player player : game.getRealPlayers()) {
            MahactTokenService.removeFleetCC(game, player, "due to _Clandestine Operations_.");
        }
    }
}
