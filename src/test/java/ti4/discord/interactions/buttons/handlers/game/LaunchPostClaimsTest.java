package ti4.discord.interactions.buttons.handlers.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class LaunchPostClaimsTest {

    @Test
    void aPressDuringOrAfterASuccessfulLaunchDoesNotLaunchAgain() {
        AtomicInteger launches = new AtomicInteger();

        boolean first = LaunchPostClaims.launchOnce("post-success", () -> {
            assertTrue(LaunchPostClaims.isClaimed("post-success"));
            assertFalse(LaunchPostClaims.launchOnce("post-success", launches::incrementAndGet));
            launches.incrementAndGet();
            LaunchPostClaims.markLaunched("post-success");
        });

        assertTrue(first);
        assertFalse(LaunchPostClaims.launchOnce("post-success", launches::incrementAndGet));
        assertEquals(1, launches.get());
        assertTrue(LaunchPostClaims.isClaimed("post-success"));
    }

    @Test
    void aRefusedOrFailedLaunchCanBeRetried() {
        assertTrue(LaunchPostClaims.launchOnce("post-refused", () -> {}));
        assertFalse(LaunchPostClaims.isClaimed("post-refused"));

        assertThrows(
                IllegalStateException.class,
                () -> LaunchPostClaims.launchOnce("post-failed", () -> {
                    throw new IllegalStateException("Discord timed out");
                }));
        assertTrue(LaunchPostClaims.launchOnce("post-failed", () -> {}));
    }

    // Something going wrong after the channels exist (e.g. a database error) must not allow a second game.
    @Test
    void anErrorAfterTheGameExistsKeepsThePostClaimed() {
        assertThrows(
                IllegalStateException.class,
                () -> LaunchPostClaims.launchOnce("post-late-error", () -> {
                    LaunchPostClaims.markLaunched("post-late-error");
                    throw new IllegalStateException("Could not clean up");
                }));

        assertFalse(LaunchPostClaims.launchOnce("post-late-error", () -> {}));
    }
}
