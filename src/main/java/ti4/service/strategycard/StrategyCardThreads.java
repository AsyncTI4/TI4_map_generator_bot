package ti4.service.strategycard;

import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.model.StrategyCardModel;

@UtilityClass
public class StrategyCardThreads {

    private static final String ROUND_MARKER = "-round-";

    public static String roundMarker(int round) {
        return ROUND_MARKER + round;
    }

    public static String roundPrefix(String gameName, int round) {
        return gameName + roundMarker(round) + "-";
    }

    public static String roundPrefix(Game game) {
        return roundPrefix(game.getName(), game.getRound());
    }

    public static String threadName(String gameName, int round, StrategyCardModel scModel) {
        return threadName(gameName, round, englishThreadKey(scModel));
    }

    public static String threadName(Game game, StrategyCardModel scModel) {
        return threadName(game.getName(), game.getRound(), scModel);
    }

    public static String threadName(String gameName, int round, String englishScKey) {
        return roundPrefix(gameName, round) + englishScKey;
    }

    public static String threadName(Game game, String englishScKey) {
        return threadName(game.getName(), game.getRound(), englishScKey);
    }

    public static String englishThreadKey(StrategyCardModel scModel) {
        return scModel.getName();
    }
}
