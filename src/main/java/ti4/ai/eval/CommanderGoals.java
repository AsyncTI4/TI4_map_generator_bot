package ti4.ai.eval;

import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;

@UtilityClass
public class CommanderGoals {

    private static final String ROWL_SARRIG = "saarcommander";
    private static final String TUNGSTANTUS = "titanscommander";
    private static final String SAI_SERAVUS = "ghostcommander";
    private static final int DOCKS = 3;
    private static final int STRUCTURES = 5;
    private static final int WORMHOLE_SYSTEMS = 3;
    private static final double ROWL_SARRIG_PER_ROUND = 1.0;
    private static final double TUNGSTANTUS_PER_ROUND = 2.0;
    private static final double SAI_SERAVUS_PER_ROUND = 0.8;

    public static boolean on(Player seat) {
        return AiExperiments.enabled(seat, Experiment.FACTION_GOALS);
    }

    public static double dockValue(Game game, Player seat) {
        double value = structureValue(game, seat);
        if (!wants(seat, ROWL_SARRIG)) return value;
        return value + share(game, ROWL_SARRIG_PER_ROUND, DOCKS - onBoard(game, seat, "sd"));
    }

    public static double structureValue(Game game, Player seat) {
        if (!wants(seat, TUNGSTANTUS)) return 0;
        return share(game, TUNGSTANTUS_PER_ROUND, STRUCTURES - onBoard(game, seat, "sd") - onBoard(game, seat, "pds"));
    }

    public static double enteringValue(Game game, Player seat, Tile tile) {
        if (!wants(seat, SAI_SERAVUS)
                || !FoWHelper.doesTileHaveAlphaOrBeta(game, tile.getPosition())
                || FoWHelper.playerHasUnitsInSystem(seat, tile)) {
            return 0;
        }
        int missing = WORMHOLE_SYSTEMS - ButtonHelper.getAllTilesWithAlphaNBetaNUnits(seat, game);
        return share(game, SAI_SERAVUS_PER_ROUND, missing);
    }

    private static boolean wants(Player seat, String commander) {
        return on(seat) && seat.hasLeader(commander) && !seat.hasLeaderUnlocked(commander);
    }

    private static double share(Game game, double perRound, int missing) {
        return missing <= 0 ? 0 : perRound * GameHorizon.roundsBeforeEnd(game) / missing;
    }

    private static int onBoard(Game game, Player seat, String unit) {
        return ButtonHelper.getNumberOfUnitsOnTheBoard(game, seat, unit);
    }
}
