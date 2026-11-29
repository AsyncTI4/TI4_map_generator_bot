package ti4.ai.jolnar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import ti4.ai.eval.FlagshipRating;
import ti4.ai.tactical.ProductionPlanner;
import ti4.ai.tactical.ProductionPlanner.BuildPlan;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// J.N.S. Hylarim expects 1.6 hits a round with Fragile (twice a plain 2-dice flagship), so it is rated A tier and the
// production planner wants only 1.5 spare resources before building it.
class HylarimRatingTest extends BaseTi4Test {

    @Test
    void theHylarimIsAnATierFlagship() {
        JolNarTestBoard board = new JolNarTestBoard();

        assertThat(FlagshipRating.of(board.jolnar)).isCloseTo(0.8, within(1e-9));
        assertThat(FlagshipRating.spareResourcesNeeded(board.jolnar)).isCloseTo(1.5, within(1e-9));
    }

    // Mid game with money to spare and a fleet pool to hold it, the home dock builds the flagship.
    @Test
    void aRichHomeDockBuildsTheHylarim() {
        JolNarTestBoard board = new JolNarTestBoard();
        board.test.game.setRound(4);
        board.jolnar.setFleetCC(5);
        board.jolnar.setTg(12);

        BuildPlan plan = ProductionPlanner.plan(board.test.game, board.jolnar, board.home);

        assertThat(plan.units(UnitType.Flagship)).isEqualTo(1);
    }
}
