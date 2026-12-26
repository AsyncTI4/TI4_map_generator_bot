package ti4.ai.scoring;

import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ScoringWindowsShadow {

    private static final ThreadLocal<Boolean> FORCED = new ThreadLocal<>();
    private static final ThreadLocal<Watch> WATCH = new ThreadLocal<>();

    public static final class Watch {

        private final Set<String> sites = new TreeSet<>();
        private int calls;

        public Set<String> sites() {
            return sites;
        }

        public int calls() {
            return calls;
        }

        public boolean diverged() {
            return !sites.isEmpty();
        }
    }

    static boolean rule(boolean natural) {
        Boolean forced = FORCED.get();
        return forced != null ? forced : natural;
    }

    public static Watch watch() {
        Watch watch = new Watch();
        WATCH.set(watch);
        return watch;
    }

    public static void stopWatching() {
        WATCH.remove();
    }

    public static <T> T forced(boolean byWindow, Supplier<T> work) {
        Boolean before = FORCED.get();
        FORCED.set(byWindow);
        try {
            return work.get();
        } finally {
            if (before == null) FORCED.remove();
            else FORCED.set(before);
        }
    }

    static boolean watching() {
        return WATCH.get() != null;
    }

    static void compared(String site, boolean differs) {
        Watch watch = WATCH.get();
        if (watch == null) return;
        watch.calls++;
        if (differs) watch.sites.add(site);
    }
}
