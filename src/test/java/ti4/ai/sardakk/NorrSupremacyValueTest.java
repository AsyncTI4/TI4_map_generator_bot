package ti4.ai.sardakk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.eval.GameHorizon;
import ti4.ai.expedition.BreakthroughValue;
import ti4.ai.strategy.CardValueScale;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

// N'orr Supremacy: after Sardakk wins a combat (space or ground), it gains a command token or researches a unit
// upgrade. Sardakk wins about three combats every four rounds, each worth at least a held command token.
class NorrSupremacyValueTest extends BaseTi4Test {

    private AiTestGame test;
    private Player sardakk;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        sardakk = test.addSeat("200000000000000011", "sardakk", "orange");
        sardakk.addBreakthrough(NorrSupremacyValue.BREAKTHROUGH);
    }

    @Test
    void isWorthACommandTokenPerCombatWonForEachRoundLeft() {
        double perRound = NorrSupremacyValue.COMBATS_WON_PER_ROUND * CardValueScale.HELD_TOKEN;

        assertThat(NorrSupremacyValue.value(test.game, sardakk))
                .isCloseTo(perRound * GameHorizon.roundsLeft(test.game), within(1e-9));
    }

    // Early on it is worth more than the floor that makes Hacan, Letnev and Naalu claim theirs, far above what the
    // win-rate table alone gave Sardakk (about 2.3).
    @Test
    void earlyInTheGameItIsWorthClaimingLikeTheOtherFactions() {
        assertThat(BreakthroughValue.of(test.game, sardakk)).isGreaterThan(BreakthroughValue.PRIORITY_FLOOR);
    }

    @Test
    void shrinksAsTheGameNearsItsEnd() {
        double early = NorrSupremacyValue.value(test.game, sardakk);
        test.game.scorePublicObjective(sardakk.getUserID(), test.game.addCustomPO("Test points", 8));

        assertThat(NorrSupremacyValue.value(test.game, sardakk)).isLessThan(early);
    }

    @Test
    void isWorthNothingOnceUnlocked() {
        sardakk.setBreakthroughUnlocked(NorrSupremacyValue.BREAKTHROUGH, true);

        assertThat(NorrSupremacyValue.value(test.game, sardakk)).isZero();
    }
}
