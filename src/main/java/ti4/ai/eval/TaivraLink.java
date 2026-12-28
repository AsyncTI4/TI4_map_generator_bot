package ti4.ai.eval;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.model.WormholeModel.Wormhole;

@UtilityClass
public class TaivraLink {

    private static final ThreadLocal<String> AIMED_AT = new ThreadLocal<>();

    public static <T> T aimedAt(String target, Supplier<T> evaluation) {
        @Nullable String before = AIMED_AT.get();
        AIMED_AT.set(target);
        try {
            return evaluation.get();
        } finally {
            if (before == null) {
                AIMED_AT.remove();
            } else {
                AIMED_AT.set(before);
            }
        }
    }

    public static boolean canAimAt(Game game, String target) {
        Set<Wormhole> wormholes = FoWHelper.getTileWHs(game, target);
        return wormholes.stream().anyMatch(wormhole -> wormhole != Wormhole.DELTA);
    }

    public static Set<String> links(Game game, Player seat, String position) {
        if (!MoveEnablers.active(game, seat, MoveEnablers.Enabler.TAIVRA)) return Set.of();
        String target = target(game, seat);
        Set<String> wormholes = Adjacency.wormholeSystems(game);
        if (target.isEmpty() || !wormholes.contains(target)) return Set.of();
        if (!position.equals(target)) return wormholes.contains(position) ? Set.of(target) : Set.of();
        Set<String> linked = new HashSet<>(wormholes);
        linked.remove(target);
        return linked;
    }

    static String aim() {
        @Nullable String aimed = AIMED_AT.get();
        return aimed == null ? "" : aimed;
    }

    private static String target(Game game, Player seat) {
        return MoveEnablers.played(game, seat, MoveEnablers.Enabler.TAIVRA) ? game.getActiveSystem() : aim();
    }
}
