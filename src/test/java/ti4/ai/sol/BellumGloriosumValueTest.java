package ti4.ai.sol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.eval.GameHorizon;
import ti4.ai.expedition.BreakthroughValue;
import ti4.game.Player;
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
    }

    @Test
    void isWorthTheFreedCarrierSlotsForEachRoundLeft() {
        double perRound = BellumGloriosumValue.CARRIERS_PER_ROUND * 6 * BellumGloriosumValue.PER_FREED_SLOT;

        assertThat(BellumGloriosumValue.value(test.game, sol))
                .isCloseTo(perRound * GameHorizon.roundsLeft(test.game), within(1e-9));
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
