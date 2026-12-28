package ti4.ai.tactical;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.BoardView;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
class StyxLandingFollowup {

    static final double MIN_GROUND_WIN = 0.6;

    static boolean enabled(Player seat) {
        return AiExperiments.enabled(seat, Experiment.STYX_LANDING_FOLLOWUP);
    }

    static boolean landsLater(Game game, Player seat, Strike strike, Map<UnitType, Integer> survivors, int ground) {
        return ground > 0 && groundWin(game, seat, strike, survivors, ground) >= MIN_GROUND_WIN;
    }

    static boolean spaceHeld(Game game, Player seat, Tile styx, Player keeper) {
        return keeper.isNeutral()
                && BoardView.nonFighterShips(BoardView.space(styx), seat) > 0
                && !BoardView.hasEnemyShips(game, seat, styx)
                && styx.getPlanetUnitHolders().stream().anyMatch(planet -> BoardView.groundForces(planet, keeper) > 0);
    }

    static double groundWin(Game game, Player seat, Strike strike, Map<UnitType, Integer> survivors, int ground) {
        if (ground <= 0) return 0;
        Map<UnitType, Integer> landing = new EnumMap<>(UnitType.class);
        landing.put(UnitType.Infantry, ground);
        Strike followup = new Strike(
                strike.target(),
                strike.opponent(),
                List.of(),
                List.of(),
                survivors,
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                strike.rules(),
                landing);
        return StrikeEvaluator.afterSpaceWon(game, seat, followup, 1).groundWins().values().stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0);
    }
}
