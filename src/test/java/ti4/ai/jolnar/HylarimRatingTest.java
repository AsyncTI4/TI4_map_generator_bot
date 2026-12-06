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

    // 7 TG plus the home planets' 3 resources is 10: enough for the 8-cost flagship plus the A-tier spare of 1.5, but
    // not plus the B-tier spare of 3. So the Hylarim is only built because it is rated A tier.
    private static final int TG_BETWEEN_A_AND_B_TIER_SPARE = 7;

    @Test
    void theHomeDockBuildsTheHylarimOnABudgetOnlyAnATierFlagshipFits() {
        JolNarTestBoard board = midGameBoard();

        BuildPlan plan = ProductionPlanner.plan(board.test.game, board.jolnar, board.home);

        assertThat(plan.units(UnitType.Flagship)).isEqualTo(1);
    }

    // Same board and budget, but the seat owns the Arc Secundus (B tier, also 8 cost) in place of the Hylarim: it
    // wants 3 spare resources, which this budget lacks, so no flagship is built.
    @Test
    void theSameBudgetDoesNotBuildABTierFlagship() {
        JolNarTestBoard board = midGameBoard();
        board.jolnar.removeOwnedUnitByID("jolnar_flagship");
        board.jolnar.addOwnedUnitByID("letnev_flagship");
        assertThat(FlagshipRating.of(board.jolnar)).isCloseTo(0.6, within(1e-9));
        assertThat(board.jolnar.getUnitByType(UnitType.Flagship).getCost()).isEqualTo(8f);

        BuildPlan plan = ProductionPlanner.plan(board.test.game, board.jolnar, board.home);

        assertThat(plan.units(UnitType.Flagship)).isZero();
    }

    private static JolNarTestBoard midGameBoard() {
        JolNarTestBoard board = new JolNarTestBoard();
        board.test.game.setRound(4);
        board.jolnar.setFleetCC(5);
        board.jolnar.setTg(TG_BETWEEN_A_AND_B_TIER_SPARE);
        return board;
    }
}
