package ti4.ai.scoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiTestGame;
import ti4.ai.eval.DecidingSeat;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

// The user's probe: Nekro at 7 of 10, home held, Imperial unplayed, with Negotiate Trade Routes (spend 5 trade goods,
// 1 point) and Centralize Galactic Trade (spend 10, 2 points) revealed. Imperial scores Centralize in the action phase
// (LRR 45.1) and status scoring takes Trade Routes (LRR 81.1), so 15 trade goods are a finish and 14 are not. The
// planners used to keep only the best spend objective, so the race saw 2 points where ScoringPaths saw 3.
class ScoringWindowsTest extends BaseTi4Test {

    private static final int IMPERIAL = 8;

    private AiTestGame test;
    private int awards;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setVp(10);
        test.game.setRound(4);
        test.aiIsActive("action");
        test.nekroHome();
        for (int card = 1; card <= IMPERIAL; card++) test.game.setScTradeGood(card, 0);
        test.game.getRevealedPublicObjectives().put("trade_routes", 1);
        test.game.getRevealedPublicObjectives().put("centralize_trade", 2);
        test.nekro.addSC(IMPERIAL);
        test.nekro.setTacticalCC(0);
        test.nekro.setStrategicCC(0);
        test.sol.setTacticalCC(3);
        points(test.nekro, 7);
    }

    private void points(Player player, int points) {
        test.game.scorePublicObjective(player.getUserID(), test.game.addCustomPO("Test points " + (++awards), points));
    }

    private WinOdds.Odds oddsSeenBy(Player viewer) {
        return DecidingSeat.of(viewer, () -> WinOdds.of(test.game, viewer, test.nekro));
    }

    @Test
    void fourteenTradeGoodsPayForOnlyOneSpendObjective() {
        test.nekro.setTg(14);

        assertThat(ScoringPaths.readyPoints(test.game, test.nekro)).isEqualTo(2);
        assertThat(WinRace.finish(test.game, test.nekro, WinRace.Boost.NONE)).isEmpty();
        assertThat(oddsSeenBy(test.nekro).byStatusScoring()).isZero();
        assertThat(oddsSeenBy(test.sol).byStatusScoring()).isZero();
    }

    @Test
    void fifteenTradeGoodsFinishAtStatusThroughImperialAndStatusScoring() {
        test.nekro.setTg(15);

        assertThat(ScoringPaths.readyPoints(test.game, test.nekro)).isEqualTo(3);
        assertThat(WinRace.finish(test.game, test.nekro, WinRace.Boost.NONE))
                .hasValue(WinRace.statusFinish(test.nekro));
        assertThat(oddsSeenBy(test.nekro).duringAction()).isZero();
        assertThat(oddsSeenBy(test.nekro).byStatusScoring()).isCloseTo(1, within(1e-9));
        assertThat(oddsSeenBy(test.sol).byStatusScoring()).isCloseTo(1, within(1e-9));
    }

    @Test
    void sixteenTradeGoodsAreTheSameFinish() {
        test.nekro.setTg(16);

        assertThat(ScoringPaths.readyPoints(test.game, test.nekro)).isEqualTo(3);
        assertThat(WinRace.finish(test.game, test.nekro, WinRace.Boost.NONE))
                .hasValue(WinRace.statusFinish(test.nekro));
        assertThat(oddsSeenBy(test.sol).byStatusScoring()).isCloseTo(1, within(1e-9));
    }

    // At 8 points Imperial's Centralize alone reaches 10, so the game ends in the action phase, before status.
    @Test
    void imperialSpendsTheBiggerObjectiveFirstToFinishInTheActionPhase() {
        points(test.nekro, 1);
        test.nekro.setTg(10);

        assertThat(WinRace.finish(test.game, test.nekro, WinRace.Boost.NONE)).hasValue(WinRace.DURING_ACTION_PHASE);
        assertThat(oddsSeenBy(test.sol).duringAction()).isCloseTo(1, within(1e-9));
    }

    // Without Imperial there is one scoring window, so 15 trade goods still buy only 2 points.
    @Test
    void withImperialPlayedOnlyOneSpendObjectiveScores() {
        test.game.setSCPlayed(IMPERIAL, true);
        test.nekro.setTg(15);

        assertThat(ScoringPaths.readyPoints(test.game, test.nekro)).isEqualTo(2);
        assertThat(WinRace.finish(test.game, test.nekro, WinRace.Boost.NONE)).isEmpty();
        assertThat(oddsSeenBy(test.sol).byStatusScoring()).isZero();
    }

    // Control seats in the A/B keep the old view: only the most valuable spend objective counts, so 15 trade goods
    // look like 2 points.
    @Test
    void withoutTheExperimentOnlyTheBestSpendObjectiveCounts() {
        test.nekro.setTg(15);
        AiExperiments.disable(test.nekro, Set.of(AiExperiments.Experiment.SCORING_WINDOWS));
        AiExperiments.disable(test.sol, Set.of(AiExperiments.Experiment.SCORING_WINDOWS));

        assertThat(WinRace.finish(test.game, test.nekro, WinRace.Boost.NONE)).isEmpty();
        assertThat(oddsSeenBy(test.sol).byStatusScoring()).isZero();
    }

    // The self-play log (-Dai.selfplay.windowsflips) works each forecast out under both rules and notes where they
    // part.
    @Test
    void aWatchedForecastNotesWhereTheRulesDisagree() {
        test.nekro.setTg(15);
        ScoringWindowsShadow.Watch watch = ScoringWindowsShadow.watch();
        try {
            WinRace.finish(test.game, test.nekro, WinRace.Boost.NONE);
            oddsSeenBy(test.sol);
        } finally {
            ScoringWindowsShadow.stopWatching();
        }
        assertThat(watch.sites()).containsExactly("WinOdds.publics", "WinRace.finish");
    }

    @Test
    void forcingTheOldRuleGivesTheOldForecast() {
        test.nekro.setTg(15);

        var finish =
                ScoringWindowsShadow.forced(false, () -> WinRace.finish(test.game, test.nekro, WinRace.Boost.NONE));
        assertThat(finish).isEmpty();
    }

    // With one spend objective the rules agree, so nothing is noted.
    @Test
    void oneSpendObjectiveIsNoDisagreement() {
        test.game.getRevealedPublicObjectives().remove("trade_routes");
        test.nekro.setTg(15);
        ScoringWindowsShadow.Watch watch = ScoringWindowsShadow.watch();
        try {
            WinRace.finish(test.game, test.nekro, WinRace.Boost.NONE);
            oddsSeenBy(test.sol);
        } finally {
            ScoringWindowsShadow.stopWatching();
        }
        assertThat(watch.diverged()).isFalse();
        assertThat(watch.calls()).isEqualTo(2);
    }

    @Test
    void searchKeepsTheFastestFinishForTheMissingPoints() {
        var finishes = PublicScoringPlan.finishes(
                new Wallet(List.of(), 15, 0, 0, 1),
                new PublicScoringPlan.Ready(
                        List.of(1),
                        List.of(
                                new PublicScoringPlan.Spend(1, SpendCost.tradeGoods(5)),
                                new PublicScoringPlan.Spend(2, SpendCost.tradeGoods(10)))),
                new PublicScoringPlan.Windows(1, 1));

        assertThat(PublicScoringPlan.fastest(finishes, 2)).isEqualTo(new PublicScoringPlan.Finish(2, 1));
        assertThat(PublicScoringPlan.fastest(finishes, 4)).isEqualTo(new PublicScoringPlan.Finish(2, 1));
    }
}
