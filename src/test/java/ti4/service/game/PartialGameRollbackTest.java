package ti4.service.game;

import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.game.Game;
import ti4.game.persistence.GameManager;

class PartialGameRollbackTest {

    private final Role role = mock(Role.class, RETURNS_DEEP_STUBS);
    private final TextChannel tableTalk = mock(TextChannel.class, RETURNS_DEEP_STUBS);
    private final TextChannel actions = mock(TextChannel.class, RETURNS_DEEP_STUBS);
    private final Game game = mock(Game.class);

    private PartialGameRollback halfBuilt() {
        when(game.getName()).thenReturn("hstprelim07");
        PartialGameRollback rollback = new PartialGameRollback();
        rollback.role(role);
        rollback.game(game);
        rollback.channel(tableTalk);
        rollback.channel(actions);
        return rollback;
    }

    @Test
    void undoRemovesEverythingMadeSoFar() {
        // A Discord timeout mid-creation used to leave the role, channels and save behind,
        // and the taken name then made the tournament skip that group for good.
        PartialGameRollback rollback = halfBuilt();
        try (MockedStatic<GameManager> manager = mockStatic(GameManager.class)) {
            manager.when(() -> GameManager.delete("hstprelim07")).thenReturn(true);
            rollback.undoUnlessKept();
            manager.verify(() -> GameManager.delete("hstprelim07"));
        }
        verify(tableTalk).delete();
        verify(actions).delete();
        verify(role).delete();
    }

    @Test
    void keptGameIsNeverUndone() {
        PartialGameRollback rollback = halfBuilt();
        rollback.keep();
        try (MockedStatic<GameManager> manager = mockStatic(GameManager.class)) {
            rollback.undoUnlessKept();
            manager.verifyNoInteractions();
        }
        verify(actions, never()).delete();
        verify(role, never()).delete();
    }
}
