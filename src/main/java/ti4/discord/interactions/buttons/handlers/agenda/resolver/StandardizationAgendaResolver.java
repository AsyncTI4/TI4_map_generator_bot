package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

public class StandardizationAgendaResolver implements AgendaResolver {
    @Override
    public String agendaId() {
        return "standardization";
    }

    @Override
    public void handle(Game game, ButtonInteractionEvent event, int agendaNumericId, String winner) {
        Player p2 = game.getPlayerFromColorOrFaction(winner);
        if (p2 == null) return;
        p2.setTacticalCC(3);
        p2.setStrategicCC(2);
        int amountToGain = Math.clamp(3 - p2.getEffectiveFleetCC(), 0, 3);
        p2.gainFleetCC(amountToGain);

        if (p2.getEffectiveFleetCC() > 3 && !p2.getMahactCC().isEmpty()) {
            var buttons = ButtonHelper.getLoseFleetCCButtons(p2);
            MessageHelper.sendMessageToCorrectChannelWithButtons(
                    p2,
                    AgendaTexts.withRaw(
                            AgendaTexts.withPlayer(
                                    Msg.of("agenda.resolve.loseFleetTokensTo"), p2, PlayerForm.REPRESENTATION),
                            "limit",
                            "3"),
                    buttons);
        } else {
            p2.setFleetCC(3);
        }
        AgendaTexts.toChannel(
                event.getChannel(),
                game,
                AgendaTexts.withRaw(
                        AgendaTexts.withPlayer(
                                Msg.of("agenda.resolve.standardization.set"), p2, PlayerForm.FACTION_EMOJI_OR_COLOR),
                        "fleet",
                        String.valueOf(p2.getFleetCC())));
        ButtonHelper.checkFleetInEveryTile(p2, game);
    }
}
