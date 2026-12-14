package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

public class ArmsReductionAgendaResolver implements ForAgainstAgendaResolver {
    @Override
    public String agendaId() {
        return "arms_reduction";
    }

    @Override
    public void handleFor(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        for (Player player : game.getRealPlayers()) {
            List<Button> removeButtons = new ArrayList<>();
            int excessCruisers = ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "cruiser", false) - 4;
            if (excessCruisers > 0) {
                removeButtons.addAll(
                        ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(player, game, "cruiser", true));
            }

            int excessDreadnoughts = ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "dreadnought", false) - 2;
            if (excessDreadnoughts > 0) {
                removeButtons.addAll(
                        ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(player, game, "dreadnought", true));
            }
            if (!removeButtons.isEmpty()) {
                MessageHelper.sendMessageToCorrectChannelWithButtons(
                        player,
                        AgendaTexts.withPlayer(
                                        Msg.of("agenda.resolve.armsReduction.remove"),
                                        player,
                                        PlayerForm.REPRESENTATION)
                                .with("cruisers", Arg.count(Math.max(excessCruisers, 0)))
                                .with("dreadnoughts", Arg.count(Math.max(excessDreadnoughts, 0))),
                        removeButtons);
            }
        }
        AgendaTexts.toGame(game, Msg.of("agenda.resolve.armsReduction.sent"));
    }

    @Override
    public void handleAgainst(Game game, ButtonInteractionEvent event, int agendaNumericId) {
        game.setStoredValue("agendaArmsReduction", "true");
        AgendaTexts.toGame(game, Msg.of("agenda.resolve.armsReduction.against"));
    }
}
