package ti4.ai.sol;

import lombok.experimental.UtilityClass;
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
        return perRound(seat) * GameHorizon.roundsLeft(game);
    }

    static double perRound(Player seat) {
        return CARRIERS_PER_ROUND * BoardView.capacity(seat, UnitType.Carrier) * PER_FREED_SLOT;
    }
}
