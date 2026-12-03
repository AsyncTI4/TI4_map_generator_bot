package ti4.ai.sol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.eval.GameHorizon;
import ti4.ai.expedition.BreakthroughValue;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Bellum Gloriosum: each ship with capacity Sol produces also produces ground forces or fighters up to that capacity,
// free of the PRODUCTION limit. Sol builds an Advanced Carrier in about three rounds of four, and each freed slot is
// worth half a trade good, so the breakthrough is worth 2.25 trade goods a round (3 with Advanced Carrier II).
class BellumGloriosumValueTest extends BaseTi4Test {

    private AiTestGame test;
    private Player sol;

    @BeforeEach
    void setUp() {
        test = AiTestGame.withSolAi();
        sol = test.sol;
        sol.addBreakthrough(BellumGloriosumValue.BREAKTHROUGH);
        test.game
                .getRealPlayers()
                .forEach(seat -> AiExperiments.enable(
                        seat, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION)));
    }

    // CAPACITY_TRANSPORT and CAPACITY_PRODUCTION adds the Genesis flagship (capacity 12), built once, on top of the
    // carriers.
    @Test
    void isWorthTheFreedCarrierSlotsForEachRoundLeftPlusTheFlagshipNotYetBuilt() {
        double perRound = BellumGloriosumValue.CARRIERS_PER_ROUND * 6 * BellumGloriosumValue.PER_FREED_SLOT;
        double flagship = 12 * BellumGloriosumValue.PER_FREED_SLOT;

        assertThat(BellumGloriosumValue.value(test.game, sol))
                .isCloseTo(perRound * GameHorizon.roundsLeft(test.game) + flagship, within(1e-9));
    }

    @Test
    void withoutTheExperimentOnlyTheCarriersCount() {
        AiExperiments.disable(sol, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        double perRound = BellumGloriosumValue.CARRIERS_PER_ROUND * 6 * BellumGloriosumValue.PER_FREED_SLOT;

        assertThat(BellumGloriosumValue.value(test.game, sol))
                .isCloseTo(perRound * GameHorizon.roundsLeft(test.game), within(1e-9));
    }

    @Test
    void aGenesisAlreadyOnTheBoardAddsNothing() {
        double unbuilt = BellumGloriosumValue.value(test.game, sol);
        Tile jord = test.place("01", AiTestGame.HOME);
        test.units(jord, "space", sol, UnitType.Flagship, 1);

        assertThat(BellumGloriosumValue.flagshipBuild(test.game, sol, GameHorizon.roundsLeft(test.game)))
                .isZero();
        assertThat(BellumGloriosumValue.value(test.game, sol))
                .isCloseTo(unbuilt - 12 * BellumGloriosumValue.PER_FREED_SLOT, within(1e-9));
    }

    @Test
    void theFlagshipIsWorthNothingWithNoRoundsLeft() {
        assertThat(BellumGloriosumValue.flagshipBuild(test.game, sol, 0)).isZero();
    }

    @Test
    void advancedCarrierTwoFreesMoreSlots() {
        double before = BellumGloriosumValue.perRound(sol);
        sol.addOwnedUnitByID("sol_carrier2");
        sol.removeOwnedUnitByID("sol_carrier");

        assertThat(BellumGloriosumValue.perRound(sol)).isGreaterThan(before);
    }

    // Early on the breakthrough is worth about as much as the floor that makes Hacan, Letnev and Naalu claim theirs,
    // far above what the win-rate table alone gave Sol (about 2.5).
    @Test
    void earlyInTheGameItIsWorthClaimingLikeTheOtherFactions() {
        assertThat(BreakthroughValue.of(test.game, sol)).isGreaterThan(BreakthroughValue.PRIORITY_FLOOR * 0.9);
    }

    @Test
    void isWorthNothingOnceUnlocked() {
        sol.setBreakthroughUnlocked(BellumGloriosumValue.BREAKTHROUGH, true);

        assertThat(BellumGloriosumValue.value(test.game, sol)).isZero();
    }

    @Test
    void isWorthNothingToAnotherFaction() {
        assertThat(BellumGloriosumValue.value(test.game, test.nekro)).isZero();
    }
}
