package ti4.ai.runtime;

import java.util.Locale;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.ai.AiSettings;
import ti4.game.Game;

@UtilityClass
class PressCap {

    private static final int STATUS_PHASE_RESERVE = 20;
    private static final Set<String> STATUS_PHASES = Set.of("statusscoring", "statushomework");

    static boolean isReached(Game game, AiSeatState state, long now) {
        return state.actionsInLastHour(now) >= AiSettings.runawayPressCapPerHour(game) + reserve(game);
    }

    private static int reserve(Game game) {
        return isStatusPhase(game) ? STATUS_PHASE_RESERVE : 0;
    }

    private static boolean isStatusPhase(Game game) {
        String phase = game.getPhaseOfGame();
        return phase != null && STATUS_PHASES.contains(phase.toLowerCase(Locale.ROOT));
    }
}
