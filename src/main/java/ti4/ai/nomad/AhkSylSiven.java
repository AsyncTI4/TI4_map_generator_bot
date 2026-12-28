package ti4.ai.nomad;

import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ComponentAbility;
import ti4.ai.eval.FlagshipRelease;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlanner;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
class AhkSylSiven {

    static ComponentAbility ability() {
        return ComponentAbility.hero("Ahk-Syl Siven", "nomadhero", AhkSylSiven::gain);
    }

    static double gain(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        boolean flagshipLocked =
                game.getTileMap().values().stream().anyMatch(tile -> FlagshipRelease.holdsLockedFlagship(seat, tile));
        if (seat.getTacticalCC() < 1 || !flagshipLocked) return 0;
        double now = score(TacticalPlanner.best(game, seat));
        double freed = score(FlagshipRelease.assuming(seat, () -> TacticalPlanner.best(game, seat)));
        return freed - now;
    }

    private static double score(Optional<TacticalPlan> plan) {
        return plan.map(TacticalPlan::score).map(value -> Math.max(0, value)).orElse(0.0);
    }
}
