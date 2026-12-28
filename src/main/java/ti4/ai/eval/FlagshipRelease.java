package ti4.ai.eval;

import java.util.function.Supplier;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class FlagshipRelease {

    private static final String AHK_SYL_SIVEN = "nomadhero";
    private static final ThreadLocal<String> ASSUMED = new ThreadLocal<>();

    public static <T> T assuming(Player seat, Supplier<T> evaluation) {
        @Nullable String before = ASSUMED.get();
        ASSUMED.set(seat.getFaction());
        try {
            return evaluation.get();
        } finally {
            if (before == null) {
                ASSUMED.remove();
            } else {
                ASSUMED.set(before);
            }
        }
    }

    public static boolean isAssumed(Player seat) {
        return seat.getFaction().equals(ASSUMED.get());
    }

    public static boolean frees(Player seat, Tile origin) {
        return (isAssumed(seat) || isActive(seat)) && holdsLockedFlagship(seat, origin);
    }

    public static boolean holdsLockedFlagship(Player seat, Tile origin) {
        return origin.hasPlayerCC(seat) && BoardView.count(BoardView.space(origin), seat, UnitType.Flagship) > 0;
    }

    static boolean leavesBehind(Player seat, Tile origin, UnitType type) {
        return type != UnitType.Flagship
                && seat.getUserID() != null
                && seat.getUserID().equals(DecidingSeat.currentUserId())
                && frees(seat, origin);
    }

    static String key() {
        @Nullable String assumed = ASSUMED.get();
        return assumed == null ? "" : assumed;
    }

    private static boolean isActive(Player seat) {
        return seat.getLeader(AHK_SYL_SIVEN).map(Leader::isActive).orElse(false);
    }
}
