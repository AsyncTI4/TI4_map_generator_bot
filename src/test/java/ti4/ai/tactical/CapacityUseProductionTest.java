package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.ProductionPlanner.BuildPlan;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// CAPACITY_USE in production: every capacity ship's room counts, not the number of carriers. Each case plans the same
// dock with the flag on and off. Mordai II gives the Nekro home dock production 6.
class CapacityUseProductionTest extends BaseTi4Test {

    private AiTestGame test;
    private Tile home;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setRound(4);
        home = test.nekroHome();
        test.nekro.setFleetCC(5);
    }

    private BuildPlan plan() {
        return ProductionPlanner.plan(test.game, test.nekro, home);
    }

    private BuildPlan planWithoutCapacityUse() {
        AiExperiments.disable(test.nekro, Set.of(Experiment.CAPACITY_USE));
        return plan();
    }

    // A war sun at home holds six ground forces, more than the dock can afford to send out. Without the flag no
    // carrier means "build one"; with it, the war sun's room covers the expansion.
    @Test
    void aWarSunsRoomReplacesTheExpansionCarrier() {
        test.claimableSystemsBeside(AiTestGame.HOME, 2);
        test.nekro.addOwnedUnitByID("warsun");
        test.units(home, "space", test.nekro, UnitType.Warsun, 1);

        assertThat(plan().units(UnitType.Carrier)).isZero();
        assertThat(planWithoutCapacityUse().units(UnitType.Carrier)).isPositive();
    }

    // Mordai II's 4 resources leave room for two ground forces beside a new carrier; the carrier at home already holds
    // four, so with the flag no second carrier is bought. The old rule wanted one carrier per ground force.
    @Test
    void aCarrierWithRoomToSpareNeedsNoSecondExpansionCarrier() {
        test.claimableSystemsBeside(AiTestGame.HOME, 2);
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);

        assertThat(plan().units(UnitType.Carrier)).isZero();
        assertThat(planWithoutCapacityUse().units(UnitType.Carrier)).isEqualTo(1);
    }

    // The old rule kept two slots per carrier for ground forces. With the flag every spare ground force at the dock
    // keeps its seat, so with one carrier and seven ground forces only the dock's own three fighters are built.
    @Test
    void fightersLeaveRoomForEveryBoardableGroundForce() {
        test.nekro.setFleetCC(1);
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 5);
        test.units(home, "mordaiii", test.nekro, UnitType.Mech, 2);
        test.nekro.setTg(20);

        assertThat(plan().units(UnitType.Fighter)).isEqualTo(BoardView.DOCK_FIGHTER_ALLOWANCE);
        assertThat(planWithoutCapacityUse().units(UnitType.Fighter))
                .isEqualTo(BoardView.DOCK_FIGHTER_ALLOWANCE + BoardView.capacity(test.nekro, UnitType.Carrier) - 2);
    }

    // Three carriers at home hold twelve and only two mechs wait to board: the spare infantry target grows past four
    // to fill them, so the six slots go to infantry instead of two infantry and four fighters.
    @Test
    void theSpareInfantryTargetGrowsWithTheRoomAtTheDock() {
        test.nekro.setFleetCC(3);
        test.units(home, "space", test.nekro, UnitType.Carrier, 3);
        test.units(home, "mordaiii", test.nekro, UnitType.Mech, 2);
        test.nekro.setTg(6);

        BuildPlan with = plan();
        BuildPlan without = planWithoutCapacityUse();

        assertThat(with.units(UnitType.Infantry)).isGreaterThan(without.units(UnitType.Infantry));
        assertThat(with.units(UnitType.Fighter)).isLessThan(without.units(UnitType.Fighter));
    }
}
