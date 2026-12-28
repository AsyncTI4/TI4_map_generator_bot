package ti4.game.persistence;

import java.util.function.Consumer;
import lombok.experimental.UtilityClass;
import ti4.executors.CircuitBreaker;
import ti4.executors.ExecutionLockManager;
import ti4.executors.ExecutionLockType;
import ti4.executors.ExecutorServiceManager;
import ti4.game.Game;
import ti4.logging.BotLogger;

@UtilityClass
public class LockedGameUpdates {

    public static void queue(String gameName, String reason, Consumer<Game> update) {
        if (CircuitBreaker.isOpen()) {
            BotLogger.warning("Dropped game update for " + gameName + " while the circuit breaker is open: " + reason);
            return;
        }
        ExecutorServiceManager.runAsync(
                reason + " for " + gameName,
                ExecutionLockManager.wrapWithLockAndRelease(
                        gameName, ExecutionLockType.WRITE, () -> reloadUpdateAndSave(gameName, reason, update)));
    }

    private static void reloadUpdateAndSave(String gameName, String reason, Consumer<Game> update) {
        ManagedGame managedGame = GameManager.getManagedGame(gameName);
        Game game = managedGame == null ? null : managedGame.getGame();
        if (game == null) {
            BotLogger.warning("Skipped game update because " + gameName + " could not be loaded: " + reason);
            return;
        }
        update.accept(game);
        GameManager.save(game, reason);
    }
}
