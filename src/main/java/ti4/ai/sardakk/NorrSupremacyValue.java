package ti4.ai.sardakk;

import lombok.experimental.UtilityClass;
import ti4.ai.eval.GameHorizon;
import ti4.ai.strategy.CardValueScale;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class NorrSupremacyValue {

    static final String BREAKTHROUGH = "sardakkbt";
    static final double COMBATS_WON_PER_ROUND = 0.75;
    static final double PER_COMBAT_WON = CardValueScale.HELD_TOKEN;

    public static double value(Game game, Player seat) {
        if (!seat.getBreakthroughIDs().contains(BREAKTHROUGH) || seat.isBreakthroughUnlocked(BREAKTHROUGH)) return 0;
        return COMBATS_WON_PER_ROUND * PER_COMBAT_WON * GameHorizon.roundsLeft(game);
    }
}
