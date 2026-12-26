package ti4.ai.tactical;

import java.util.List;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.FracturePrize;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;

@UtilityClass
public class ReadyStyxStrike {

    public static final double MIN_SPACE_WIN = 0.9;

    public static boolean heldFor(Game game, Player seat, List<TacticalPlan> ranked) {
        if (!AiExperiments.enabled(seat, Experiment.STYX_STRIKE_FIRST)) return false;
        if (seat.getTacticalCC() < 1 || ranked.isEmpty()) return false;
        return isReady(game, seat, ranked.getFirst());
    }

    public static boolean isReady(Game game, Player seat, TacticalPlan plan) {
        if (plan.kind() != Kind.ATTACK) return false;
        Tile tile = game.getTileByPosition(plan.target());
        if (tile == null || !untakenStyx(seat, tile)) return false;
        Player opponent = TacticalPlanner.singleOpponent(game, seat, tile);
        if (opponent == null) return false;
        return spaceWin(game, seat, tile, opponent, plan) >= MIN_SPACE_WIN;
    }

    private static boolean untakenStyx(Player seat, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .anyMatch(planet ->
                        FracturePrize.isStyx(planet) && !seat.getPlanets().contains(planet.getName()));
    }

    private static double spaceWin(Game game, Player seat, Tile tile, Player opponent, TacticalPlan plan) {
        List<Tile> origins = plan.moves().stream()
                .map(UnitMove::origin)
                .distinct()
                .map(game::getTileByPosition)
                .filter(Objects::nonNull)
                .toList();
        Strike strike = Strike.of(seat, tile, opponent, origins, plan.moves(), PlanetTake.RULES);
        return StrikeEvaluator.estimate(game, seat, strike).spaceWin();
    }
}
