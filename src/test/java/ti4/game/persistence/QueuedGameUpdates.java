package ti4.game.persistence;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import org.mockito.MockedStatic;
import ti4.game.Game;

/**
 * Collects the updates a flow queues on {@link LockedGameUpdates}, so a test can run them by hand on a fresh copy of
 * the game, as the real helper does after the handler saved.
 */
public final class QueuedGameUpdates implements AutoCloseable {

    private final Deque<Consumer<Game>> updates = new ArrayDeque<>();
    private final MockedStatic<LockedGameUpdates> mock = mockStatic(LockedGameUpdates.class);

    public QueuedGameUpdates() {
        mock.when(() -> LockedGameUpdates.queue(anyString(), anyString(), any()))
                .thenAnswer(invocation -> updates.add(invocation.getArgument(2)));
    }

    public int size() {
        return updates.size();
    }

    /** Runs the oldest queued update on a reloaded copy of {@code saved} and returns that copy. */
    public Game runNextOnReloadOf(Game saved) {
        Game reloaded = GameSnapshots.copy(saved);
        updates.remove().accept(reloaded);
        return reloaded;
    }

    @Override
    public void close() {
        mock.close();
    }
}
