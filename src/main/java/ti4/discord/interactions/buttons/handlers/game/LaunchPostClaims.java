package ti4.discord.interactions.buttons.handlers.game;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import lombok.experimental.UtilityClass;

@UtilityClass
class LaunchPostClaims {

    private enum State {
        LAUNCHING,
        LAUNCHED
    }

    private static final Cache<String, State> CLAIMS =
            Caffeine.newBuilder().expireAfterWrite(Duration.ofDays(1)).build();

    static boolean isClaimed(String postId) {
        return CLAIMS.getIfPresent(postId) != null;
    }

    static boolean launchOnce(String postId, Runnable launch) {
        if (CLAIMS.asMap().putIfAbsent(postId, State.LAUNCHING) != null) return false;
        try {
            launch.run();
        } finally {
            CLAIMS.asMap().remove(postId, State.LAUNCHING);
        }
        return true;
    }

    static void markLaunched(String postId) {
        CLAIMS.put(postId, State.LAUNCHED);
    }
}
