package ti4.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.model.ActionCardNotFoundException;

class ActionCardFailureLoggingTest {
    @Test
    void reportsAMissingCardDuringPlayWithGameContext() {
        var event = mock(SlashCommandInteractionEvent.class, RETURNS_DEEP_STUBS);
        var game = mock(Game.class);
        var player = mock(Player.class);
        when(game.gameJumpLinks()).thenReturn("pbd123");

        try (var logger = mockStatic(BotLogger.class)) {
            var reply = ActionCardHelper.resolveActionCard(event, game, player, "missing_card", 117, null);

            var origin = ArgumentCaptor.forClass(LogOrigin.class);
            var failure = ArgumentCaptor.forClass(ActionCardNotFoundException.class);
            logger.verify(() ->
                    BotLogger.error(origin.capture(), eq("Could not resolve an action card play."), failure.capture()));
            logger.verifyNoMoreInteractions();
            assertEquals("\nGame info: pbd123", origin.getValue().getGameInfo());
            assertEquals("The bot could not find a required action card.", reply);
            assertTrue(failure.getValue().toString().contains("missing_card"));
        }
    }
}
