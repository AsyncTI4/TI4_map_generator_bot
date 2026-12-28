package ti4.ai.trade;

import lombok.experimental.UtilityClass;
import ti4.ai.eval.GameHorizon;
import ti4.game.Game;

@UtilityClass
class CyberneticEnhancements {

    static final String ALIAS = "ce";
    static final double WORTH = 3.0;
    static final double GIVE_COST = 1.0;
    static final double LAST_ROUND_WORTH = 0;
    private static final int LAST_ROUND_LEFT = 1;

    static boolean isCyberneticEnhancements(String alias) {
        return ALIAS.equals(alias);
    }

    static boolean lastRoundLikely(Game game) {
        return GameHorizon.roundsLeft(game) <= LAST_ROUND_LEFT;
    }

    static double received(Game game) {
        return lastRoundLikely(game) ? LAST_ROUND_WORTH : WORTH;
    }

    static boolean forSale(Game game) {
        return !lastRoundLikely(game);
    }
}
