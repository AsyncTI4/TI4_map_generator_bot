package ti4.ai.yin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.FracturePrize;
import ti4.ai.yin.DannelPlan.Landing;
import ti4.ai.yin.DannelPlan.Plan;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.service.map.FractureService;
import ti4.testUtils.BaseTi4Test;

// What a Dannel of the Tenth landing is worth when a point changes hands. Taking Styx from a rival is a two-point
// swing (the holder loses A Song Like Marrow), and a landing that reaches the goal is worth the game, not one point.
// Under DANNEL_STRUCTURE_LANDINGS a planet held only by structures is a target too: the landing takes it and the
// defender removes the structures.
class DannelPointStakesTest extends BaseTi4Test {

    private YinTestBoard board;
    private Tile styxTile;

    @BeforeEach
    void setUp() {
        board = new YinTestBoard();
        board.yin.unsafeGetLeader(DannelPlan.HERO).setLocked(false);
        FractureService.spawnFracture(null, board.test.game);
        board.yin.setTg(3);
        styxTile = board.test.game.getTileFromPlanet(FracturePrize.STYX);
        // Sol needs a home of its own, or the bot takes the system of its only planet (Styx) for its home.
        board.test.solHomeBeside(board.position);
    }

    private void points(Player player, int points) {
        board.test.game.scorePublicObjective(
                player.getUserID(), board.test.game.addCustomPO("Test points " + player.getFaction(), points));
    }

    private Planet styx() {
        return (Planet) styxTile.getUnitHolders().get(FracturePrize.STYX);
    }

    private void solHoldsStyx() {
        styx().removeAllUnits(board.test.game.getNeutral().getColor());
        board.test.units(styxTile, FracturePrize.STYX, board.sol, UnitType.Infantry, 1);
        board.sol.addPlanet(FracturePrize.STYX);
    }

    private static double styxValue(Plan plan) {
        return plan.landings().stream()
                .filter(landing -> FracturePrize.STYX.equals(landing.planet()))
                .mapToDouble(Landing::value)
                .sum();
    }

    private static int styxInfantry(Plan plan) {
        return plan.landings().stream()
                .filter(landing -> FracturePrize.STYX.equals(landing.planet()))
                .mapToInt(Landing::infantry)
                .sum();
    }

    private void withoutPointStakes() {
        AiExperiments.disable(board.yin, Set.of(Experiment.DANNEL_POINT_STAKES));
    }

    @Test
    void takingStyxFromARivalCountsThePointTheyLose() {
        solHoldsStyx();
        points(board.sol, 8);
        double swing = styxValue(DannelPlan.best(board.test.game, board.yin).orElseThrow());
        withoutPointStakes();
        double plain = styxValue(DannelPlan.best(board.test.game, board.yin).orElseThrow());

        assertThat(swing).isGreaterThan(plain);
    }

    @Test
    void aWinningStyxLandingIsWorthTheGameAndGetsMoreInfantry() {
        points(board.yin, 9);
        Plan winning = DannelPlan.best(board.test.game, board.yin).orElseThrow();
        withoutPointStakes();
        Plan plain = DannelPlan.best(board.test.game, board.yin).orElseThrow();

        assertThat(styxValue(winning)).isGreaterThan(styxValue(plain));
        assertThat(styxInfantry(winning)).isGreaterThanOrEqualTo(styxInfantry(plain));
    }

    @Test
    void aStyxHeldOnlyByARivalDockIsATarget() {
        styx().removeAllUnits(board.test.game.getNeutral().getColor());
        board.test.units(styxTile, FracturePrize.STYX, board.sol, UnitType.Spacedock, 1);
        board.sol.addPlanet(FracturePrize.STYX);

        assertThat(DannelPlan.best(board.test.game, board.yin).orElseThrow().landings())
                .extracting(Landing::planet)
                .contains(FracturePrize.STYX);
    }

    @Test
    void withoutTheFlagAStructureOnlyStyxIsSkipped() {
        styx().removeAllUnits(board.test.game.getNeutral().getColor());
        board.test.units(styxTile, FracturePrize.STYX, board.sol, UnitType.Spacedock, 1);
        board.sol.addPlanet(FracturePrize.STYX);
        AiExperiments.disable(board.yin, Set.of(Experiment.DANNEL_STRUCTURE_LANDINGS));

        assertThat(DannelPlan.best(board.test.game, board.yin)
                        .map(Plan::landings)
                        .orElseThrow())
                .extracting(Landing::planet)
                .doesNotContain(FracturePrize.STYX);
    }
}
