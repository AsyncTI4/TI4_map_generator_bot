package ti4.ai.sol;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.tactical.ProductionPlanner;
import ti4.ai.tactical.ProductionPlanner.BuildOrder;
import ti4.ai.tactical.ProductionPlanner.BuildPlan;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// CAPACITY_TRANSPORT and CAPACITY_PRODUCTION for Sol: Genesis (capacity 12) places an infantry in its system at the end
// of every status phase, and
// Bellum Gloriosum lets every ship built bring as many ground forces and fighters as it holds.
class CapacityUseSolTest extends BaseTi4Test {

    private AiTestGame test;
    private Player sol;
    private Tile home;

    @BeforeEach
    void setUp() {
        test = AiTestGame.withSolAi();
        sol = test.sol;
        test.game.setRound(4);
        home = test.place("01", AiTestGame.HOME);
        sol.addPlanet("jord");
        test.units(home, "jord", sol, UnitType.Spacedock, 1);
        test.units(home, "jord", sol, UnitType.Infantry, 4);
        sol.setFleetCC(5);
        test.game
                .getRealPlayers()
                .forEach(seat -> AiExperiments.enable(
                        seat, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION)));
    }

    private void genesisAtHome() {
        test.units(home, "space", sol, UnitType.Flagship, 1);
    }

    private void unlockBellumGloriosum() {
        sol.addBreakthrough("solbt");
        sol.setBreakthroughUnlocked("solbt", true);
    }

    private void capacityUseOff() {
        AiExperiments.disable(sol, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
    }

    // Early in the game Genesis has many status phases left to place infantry, so the dock buys fewer of them than
    // when the game is about to end (a rival on 9 of 10 points leaves one round). Genesis's ground share is six of its
    // twelve seats; four infantry already sit on Jord, so the early plan expects Genesis to fill the rest and buys
    // none.
    @Test
    void genesisInfantryStillToComeLowerTheInfantryBought() {
        genesisAtHome();
        sol.setTg(2);
        int early = ProductionPlanner.plan(test.game, sol, home).units(UnitType.Infantry);

        test.points(test.nekro, 9);
        int late = ProductionPlanner.plan(test.game, sol, home).units(UnitType.Infantry);

        assertThat(early).isLessThan(late);
    }

    // The Bellum Gloriosum build after Genesis is placed. Without the flag every free slot went to fighters. With it,
    // half of Genesis's twelve seats stay for ground forces (the infantry on Jord and those Genesis still places), so
    // fighters stop at the dock's three plus the other six seats and the last free slots become infantry.
    @Test
    void theBellumBuildBalancesFightersAndGroundForces() {
        unlockBellumGloriosum();
        genesisAtHome();
        sol.setTg(20);

        BuildPlan with = BellumGloriosumRules.plan(test.game, sol, home, 12);
        capacityUseOff();
        BuildPlan without = BellumGloriosumRules.plan(test.game, sol, home, 12);

        assertThat(without.units(UnitType.Fighter)).isEqualTo(12);
        assertThat(with.units(UnitType.Fighter)).isEqualTo(9);
        assertThat(with.units(UnitType.Infantry)).isEqualTo(3);
    }

    // With the breakthrough, Genesis's twelve seats are twelve extra production slots for ground forces and fighters,
    // so the planner values building it above its fight and cargo alone, and fills the extra slots with infantry.
    @Test
    void bellumMakesGenesisWorthItsFreeSlots() {
        unlockBellumGloriosum();
        sol.addTech("ac2");
        test.units(home, "space", sol, UnitType.Carrier, 1);
        sol.setTg(20);

        BuildPlan with = ProductionPlanner.plan(test.game, sol, home);
        capacityUseOff();
        BuildPlan without = ProductionPlanner.plan(test.game, sol, home);

        assertThat(flagshipValue(with)).isGreaterThan(flagshipValue(without));
        assertThat(with.units(UnitType.Infantry)).isGreaterThan(without.units(UnitType.Infantry));
    }

    private static double flagshipValue(BuildPlan plan) {
        return plan.orders().stream()
                .filter(order -> order.type() == UnitType.Flagship)
                .mapToDouble(BuildOrder::value)
                .findFirst()
                .orElseThrow();
    }
}
