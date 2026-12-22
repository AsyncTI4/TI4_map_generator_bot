package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

public class GrantReallocationAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "grant_reallocation";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        Player player2 = game.getPlayerFromColorOrFaction(winner);
        if (player2 == null) return;
        MessageHelper.sendMessageToCorrectChannelWithButtons(
                player2,
                AgendaTexts.withPlayer(
                        Msg.of("agenda.resolve.grantReallocation.gainTech"), player2, PlayerForm.REPRESENTATION),
                List.of(Buttons.getATech(Lang.of(game))));

        List<Button> buttons = ButtonHelper.getLoseFleetCCButtons(player2);
        MessageHelper.sendMessageToCorrectChannelWithButtons(
                player2,
                AgendaTexts.withPlayer(
                        Msg.of("agenda.resolve.grantReallocation.loseTokens"), player2, PlayerForm.REPRESENTATION),
                buttons);
    }
}
