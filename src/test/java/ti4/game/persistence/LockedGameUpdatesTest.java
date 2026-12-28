package ti4.game.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import ti4.executors.ExecutionLockManager;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

@Timeout(60)
class LockedGameUpdatesTest extends BaseTi4Test {

    private TestGameHarness harness;
    private String gameName;

    @BeforeEach
    void setUp() {
        harness = TestGameHarness.forDefaultMap();
        gameName = harness.getGameName();
        GameManager.save(harness.load(), "test setup");
    }

    @AfterEach
    void tearDown() {
        harness.close();
    }

    @Test
    void waitsForTheHandlerAndKeepsItsChange() {
        AtomicBoolean updateRan = new AtomicBoolean();

        // The handler queues the update while it still holds the lock, and saves its own change afterwards.
        withLock(ExecutionLockType.WRITE, () -> {
            Game handlerGame = reload();
            LockedGameUpdates.queue(gameName, "test update", current -> {
                updateRan.set(true);
                current.setStoredValue("fromUpdate", current.getStoredValue("fromHandler") + "-seen");
            });
            pause();
            assertThat(updateRan).isFalse();
            handlerGame.setStoredValue("fromHandler", "handler");
            GameManager.save(handlerGame, "test handler");
        });

        awaitQueuedUpdates();
        assertThat(reload().getStoredValue("fromHandler")).isEqualTo("handler");
        assertThat(reload().getStoredValue("fromUpdate")).isEqualTo("handler-seen");
    }

    // Taking the write lock on a thread that holds the read lock is refused, so the update needs its own thread.
    @Test
    void canBeQueuedByACallerThatHoldsTheReadLock() {
        withLock(
                ExecutionLockType.READ,
                () -> LockedGameUpdates.queue(
                        gameName, "test update", current -> current.setStoredValue("fromUpdate", "done")));

        awaitQueuedUpdates();
        assertThat(reload().getStoredValue("fromUpdate")).isEqualTo("done");
    }

    @Test
    void aMissingGameIsSkipped() throws Exception {
        String missingGame = "missing-" + UUID.randomUUID();
        AtomicBoolean updateRan = new AtomicBoolean();

        LockedGameUpdates.queue(missingGame, "test update", _ -> updateRan.set(true));

        Thread.sleep(500);
        assertThat(updateRan).isFalse();
        assertThat(GameManager.isValid(missingGame)).isFalse();
    }

    @Test
    void aFailingUpdateSavesNothingAndReleasesTheLock() {
        CountDownLatch failing = new CountDownLatch(1);
        LockedGameUpdates.queue(gameName, "test update", current -> {
            current.setStoredValue("fromUpdate", "half done");
            failing.countDown();
            throw new IllegalStateException("expected by the test");
        });
        await(failing);

        LockedGameUpdates.queue(gameName, "test update", current -> current.setStoredValue("next", "done"));

        awaitQueuedUpdates("next");
        assertThat(reload().getStoredValue("fromUpdate")).isEmpty();
    }

    private Game reload() {
        return GameManager.getManagedGame(gameName).getGame();
    }

    private void withLock(ExecutionLockType type, Runnable task) {
        ExecutionLockManager.wrapWithLockAndRelease(gameName, type, task).run();
    }

    private void awaitQueuedUpdates() {
        awaitQueuedUpdates("fromUpdate");
    }

    private void awaitQueuedUpdates(String key) {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        AtomicBoolean arrived = new AtomicBoolean();
        while (!arrived.get() && System.nanoTime() < deadline) {
            withLock(
                    ExecutionLockType.READ,
                    () -> arrived.set(!reload().getStoredValue(key).isEmpty()));
            if (!arrived.get()) pause();
        }
    }

    private static void pause() {
        CompletableFuture.runAsync(() -> {}, CompletableFuture.delayedExecutor(200, TimeUnit.MILLISECONDS))
                .join();
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(20, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
