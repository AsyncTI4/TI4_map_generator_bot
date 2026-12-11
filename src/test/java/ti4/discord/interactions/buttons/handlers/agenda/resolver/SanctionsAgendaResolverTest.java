package ti4.discord.interactions.buttons.handlers.agenda.resolver;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.interactions.buttons.handlers.agenda.AgendaTexts;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.testUtils.BaseTi4Test;

class SanctionsAgendaResolverTest extends BaseTi4Test {

    @Test
    void againstSkipsPlayersWhoseActionCardsAreImmuneToLaws() {
        Game game = new Game();
        game.setName("sanctions-resolver-test");
        Player sol = game.addPlayer("200000000000000001", "Sol");
        sol.setFaction("sol");
        sol.setColor("blue");
        // Intergalactic Library Loans: laws cannot take or discard the owner's action cards.
        Player xyrix = game.addPlayer("200000000000000002", "Xyrix");
        xyrix.setFaction("xyrix");
        xyrix.setColor("purple");
        xyrix.addTech("frmiscxyrixg");
        ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);

        try (MockedStatic<ActionCardHelper> actionCards = mockStatic(ActionCardHelper.class);
                MockedStatic<AgendaTexts> ignored = mockStatic(AgendaTexts.class)) {
            new SanctionsAgendaResolver().handle(game, event, 1, "against");

            actionCards.verify(() -> ActionCardHelper.discardRandomAC(any(), eq(game), eq(sol), eq(1)));
            actionCards.verify(() -> ActionCardHelper.discardRandomAC(any(), any(), eq(xyrix), anyInt()), never());
        }
    }
}
