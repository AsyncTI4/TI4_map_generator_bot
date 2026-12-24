package ti4.service.leader;

import lombok.experimental.UtilityClass;
import ti4.game.Player;

@UtilityClass
public class CrimsonHeroFighters {

    private static final String COUNT_KEY = "crimsonHeroFF";

    public static void recordCapturedFighter(Player player) {
        player.setStoredValue(COUNT_KEY, String.valueOf(count(player) + 1));
    }

    public static int count(Player player) {
        String stored = player.getStoredValue(COUNT_KEY);
        return stored.isEmpty() ? 0 : Integer.parseInt(stored);
    }

    public static int amountToRelease(Player player, int capturedFighters) {
        int onHero = count(player);
        return capturesFightersOutsideHero(player) && onHero > 0 ? onHero : capturedFighters;
    }

    public static void clear(Player player) {
        if (player.hasStoredValue(COUNT_KEY)) {
            player.removeStoredValue(COUNT_KEY);
        }
    }

    private static boolean capturesFightersOutsideHero(Player player) {
        return player.hasUnit("tf-vortexer") || player.hasTech("amalgamation");
    }
}
