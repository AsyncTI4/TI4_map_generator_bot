package ti4.ai.eval;

import java.util.Objects;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class DecidingSeat {

    private static final ThreadLocal<String> DECIDING = new ThreadLocal<>();

    public static boolean knowsHandOf(Player seat) {
        return Objects.equals(DECIDING.get(), seat.getUserID()) && !ImaginedTurn.imagines(seat);
    }

    public static boolean hides(Player seat) {
        return ImaginedTurn.imagines(seat) || (DECIDING.get() != null && !knowsHandOf(seat));
    }

    @Nullable
    public static String currentUserId() {
        return DECIDING.get();
    }

    public static Player orSelf(Game game, Player seat) {
        @Nullable String deciding = DECIDING.get();
        if (deciding == null) return seat;
        @Nullable Player decider = game.getPlayer(deciding);
        return decider == null ? seat : decider;
    }

    public static <T> T of(Player seat, Supplier<T> decision) {
        @Nullable String before = DECIDING.get();
        DECIDING.set(seat.getUserID());
        try {
            return decision.get();
        } finally {
            if (before == null) {
                DECIDING.remove();
            } else {
                DECIDING.set(before);
            }
        }
    }
}
