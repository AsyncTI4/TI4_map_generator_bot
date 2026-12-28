package ti4.ai.sol;

import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.GameHorizon;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class BellumGloriosumValue {

    static final String BREAKTHROUGH = "solbt";
    static final double CARRIERS_PER_ROUND = 0.75;
    static final double PER_FREED_SLOT = 0.5;

    public static double value(Game game, Player seat) {
        if (!seat.getBreakthroughIDs().contains(BREAKTHROUGH) || seat.isBreakthroughUnlocked(BREAKTHROUGH)) return 0;
        int roundsLeft = GameHorizon.roundsLeft(game);
        return perRound(seat) * roundsLeft + flagshipBuild(game, seat, roundsLeft);
    }

    static double perRound(Player seat) {
        return CARRIERS_PER_ROUND * BoardView.capacity(seat, UnitType.Carrier) * PER_FREED_SLOT;
    }

    static double flagshipBuild(Game game, Player seat, int roundsLeft) {
        if (roundsLeft <= 0 || !AiExperiments.enabled(seat, AiExperiments.Experiment.CAPACITY_PRODUCTION)) return 0;
        if (flagshipOnBoard(game, seat)) return 0;
        return BoardView.capacity(seat, UnitType.Flagship) * PER_FREED_SLOT;
    }

    private static boolean flagshipOnBoard(Game game, Player seat) {
        return game.getTileMap().values().stream()
                .anyMatch(tile -> BoardView.countInTile(tile, seat, UnitType.Flagship) > 0);
    }
}
