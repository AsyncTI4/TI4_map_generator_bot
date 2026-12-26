package ti4.ai.eval;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.scoring.WinOdds;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

// The leader scores about two points a round, so the rounds left are the leader's distance to the goal over two,
// rounded up, and never fewer than one: the round in which the game ends is still played.
class GameHorizonTest extends BaseTi4Test {

    private AiTestGame test;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
    }

    @Test
    void goalDefaultsToTenPoints() {
        assertThat(GameHorizon.goal(test.game)).isEqualTo(10);

        test.game.setVp(14);

        assertThat(GameHorizon.goal(test.game)).isEqualTo(14);
    }

    @Test
    void roundsLeftFollowTheLeadersDistanceToTheGoal() {
        assertThat(GameHorizon.roundsLeft(test.game)).isEqualTo(5);

        test.points(test.sol, 4);
        assertThat(GameHorizon.roundsLeft(test.game)).isEqualTo(3);

        test.points(test.nekro, 7);
        assertThat(GameHorizon.roundsLeft(test.game)).isEqualTo(2);

        test.points(test.nekro, 2);
        assertThat(GameHorizon.roundsLeft(test.game)).isEqualTo(1);
    }

    @Test
    void atLeastOneRoundIsLeftOnceTheGoalIsReached() {
        test.points(test.nekro, 11);

        assertThat(GameHorizon.roundsLeft(test.game)).isEqualTo(1);
    }

    @Test
    void highestOtherPointsIgnoresTheSeatItself() {
        test.points(test.nekro, 6);
        test.points(test.sol, 3);

        assertThat(GameHorizon.highestOtherPoints(test.game, test.nekro)).isEqualTo(3);
        assertThat(GameHorizon.highestOtherPoints(test.game, test.sol)).isEqualTo(6);
        assertThat(GameHorizon.leaderPoints(test.game)).isEqualTo(6);
    }

    // Human tables usually finish by the status phase of round 5 in a ten point game, so the last round is taken to
    // be half the goal, rounded up.
    @Test
    void theLastRoundIsHalfTheGoalRoundedUp() {
        assertThat(GameHorizon.lateRound(test.game)).isEqualTo(5);

        test.game.setVp(14);
        assertThat(GameHorizon.lateRound(test.game)).isEqualTo(7);

        test.game.setVp(11);
        assertThat(GameHorizon.lateRound(test.game)).isEqualTo(6);
    }

    // The end is in sight from the last round on, or as soon as anyone, the seat or an opponent, is within four of the
    // goal: 6 of 10.
    @Test
    void theEndIsInSightFromTheLastRoundOrWhenAnyoneIsWithinFourOfTheGoal() {
        test.game.setRound(4);
        test.points(test.sol, 5);
        assertThat(GameHorizon.endInSight(test.game)).isFalse();

        test.points(test.nekro, 6);
        assertThat(GameHorizon.endInSight(test.game)).isTrue();

        AiTestGame fresh = new AiTestGame();
        fresh.game.setRound(5);
        assertThat(GameHorizon.endInSight(fresh.game)).isTrue();
        fresh.game.setRound(4);
        assertThat(GameHorizon.endInSight(fresh.game)).isFalse();
        fresh.points(fresh.sol, 6);
        assertThat(GameHorizon.endInSight(fresh.game)).isTrue();
    }

    @Test
    void theEndInSightScalesWithTheGoal() {
        test.game.setVp(14);
        test.game.setRound(6);
        test.points(test.sol, 9);
        assertThat(GameHorizon.endInSight(test.game)).isFalse();

        test.points(test.sol, 1);
        assertThat(GameHorizon.endInSight(test.game)).isTrue();

        AiTestGame fresh = new AiTestGame();
        fresh.game.setVp(14);
        fresh.game.setRound(6);
        assertThat(GameHorizon.endInSight(fresh.game)).isFalse();
        fresh.game.setRound(7);
        assertThat(GameHorizon.endInSight(fresh.game)).isTrue();
    }

    // The rounds after this one before the likely last round: the fewer of the rounds until the last round and the
    // rounds the leader needs, at two a round, to get within four of the goal.
    @Test
    void roundsBeforeTheEndAreTheFewerOfTheRoundsAndThePointsToGo() {
        test.game.setRound(1);
        assertThat(GameHorizon.roundsBeforeEnd(test.game)).isEqualTo(3);

        test.game.setRound(3);
        test.points(test.sol, 4);
        assertThat(GameHorizon.roundsBeforeEnd(test.game)).isEqualTo(1);

        test.game.setRound(4);
        test.points(test.sol, 1);
        assertThat(GameHorizon.roundsBeforeEnd(test.game)).isEqualTo(1);

        test.points(test.sol, 1);
        assertThat(GameHorizon.roundsBeforeEnd(test.game)).isZero();

        test.game.setRound(7);
        assertThat(GameHorizon.roundsBeforeEnd(test.game)).isZero();
    }

    private static final int IMPERIAL = 8;

    private int awards;

    private void lastRoundTable() {
        test.game.setVp(10);
        test.game.setRound(5);
        test.aiIsActive("action");
        test.nekroHome();
        test.solHomeBeside(AiTestGame.neighbourOf(AiTestGame.HOME));
        for (int card = 1; card <= IMPERIAL; card++) test.game.setScTradeGood(card, 0);
        test.nekro.setTacticalCC(3);
        test.nekro.setStrategicCC(3);
    }

    private void score(Player player, int points) {
        test.game.scorePublicObjective(
                player.getUserID(), test.game.addCustomPO("Horizon points " + (++awards), points));
    }

    // Sol sits on eight of ten with six command tokens and Galvanize the People (spend 6 tokens, 2 points) revealed:
    // a ready public that finishes the game at this round's status phase.
    private void solHasAReadyFinishingPublic() {
        test.game.getRevealedPublicObjectives().put("galvanize", 1);
        test.sol.setTacticalCC(3);
        test.sol.setStrategicCC(3);
        score(test.sol, 8);
    }

    @Test
    void aLeaderWithAReadyPublicToTheGoalMakesThisLikelyTheLastRound() {
        lastRoundTable();
        solHasAReadyFinishingPublic();

        assertThat(GameHorizon.lastRoundChance(test.game, test.nekro)).isGreaterThanOrEqualTo(0.5);
        assertThat(GameHorizon.likelyLastRound(test.game, test.nekro)).isTrue();
    }

    // Round 2 and the leader on two of ten: more than seven points short, so the chance is 0 without asking WinOdds.
    @Test
    void earlyInTheGameItIsNotTheLastRound() {
        lastRoundTable();
        test.game.setRound(2);
        score(test.sol, 2);

        assertThat(GameHorizon.lastRoundChance(test.game, test.nekro)).isZero();
        assertThat(GameHorizon.likelyLastRound(test.game, test.nekro)).isFalse();
    }

    // WinOdds is forced to say everyone finishes. Eight points short the cut-off still answers 0, so WinOdds is never
    // asked; seven short is inside the gap and WinOdds decides.
    @Test
    void moreThanSevenPointsShortSkipsWinOdds() {
        lastRoundTable();
        try (MockedStatic<WinOdds> odds = Mockito.mockStatic(WinOdds.class, Mockito.CALLS_REAL_METHODS)) {
            odds.when(() -> WinOdds.reachesGoal(any(), any(), any())).thenReturn(1.0);

            score(test.sol, 2);
            assertThat(GameHorizon.lastRoundChance(test.game, test.nekro)).isZero();

            score(test.sol, 1);
            assertThat(GameHorizon.lastRoundChance(test.game, test.nekro)).isEqualTo(1.0);
        }
    }

    // The A/B runs of 2026-12-02/03 crashed every seat in round 4 (seed 20261127 then LOOPED): win odds priced a Styx
    // take, the strike estimate valued Nekro's copied tech, and its Fracture march value asked applyFutureBonus, which
    // asked lastRoundChance again. Here WinOdds stands in for that whole path by calling back into the future bonus.
    // The nested call must answer without asking WinOdds again, and the outer answer must still come from WinOdds.
    @Test
    void aFutureBonusPricedInsideTheLastRoundCheckDoesNotAskItAgain() {
        lastRoundTable();
        score(test.sol, 8);
        int[] asked = {0};
        try (MockedStatic<WinOdds> odds = Mockito.mockStatic(WinOdds.class, Mockito.CALLS_REAL_METHODS)) {
            odds.when(() -> WinOdds.reachesGoal(any(), any(), any())).thenAnswer(call -> {
                asked[0]++;
                double nested = GameHorizon.applyFutureBonus(test.game, test.nekro, () -> 5);
                assertThat(nested).isEqualTo(5);
                return 1.0;
            });

            assertThat(GameHorizon.lastRoundChance(test.game, test.nekro)).isEqualTo(1.0);
        }

        assertThat(asked[0]).isEqualTo(test.game.getRealPlayers().size());
    }

    // Once this round's status scoring is done (the agenda phase) nobody finished, so another round follows.
    @Test
    void afterStatusScoringAnotherRoundFollows() {
        lastRoundTable();
        solHasAReadyFinishingPublic();
        test.game.setPhaseOfGame("agendawaiting");

        assertThat(GameHorizon.likelyLastRound(test.game, test.nekro)).isFalse();
    }

    @Test
    void inTheLastRoundTheFutureBonusIsZeroAndNeverComputed() {
        lastRoundTable();
        solHasAReadyFinishingPublic();
        AtomicBoolean asked = new AtomicBoolean();

        double bonus = GameHorizon.applyFutureBonus(test.game, test.nekro, () -> {
            asked.set(true);
            return 5;
        });

        assertThat(bonus).isZero();
        assertThat(asked).isFalse();
        assertThat(GameHorizon.applyFutureBonus(test.game, test.nekro, 5.0)).isZero();
    }

    @Test
    void beforeTheLastRoundTheFutureBonusIsPaid() {
        lastRoundTable();
        score(test.sol, 3);

        assertThat(GameHorizon.applyFutureBonus(test.game, test.nekro, () -> 5)).isEqualTo(5);
    }

    @Test
    void withTheExperimentOffTheFutureBonusIsPaidInTheLastRoundToo() {
        lastRoundTable();
        solHasAReadyFinishingPublic();
        AiExperiments.disable(test.nekro, Set.of(Experiment.LAST_ROUND_FUTURE));

        assertThat(GameHorizon.likelyLastRound(test.game, test.nekro)).isTrue();
        assertThat(GameHorizon.applyFutureBonus(test.game, test.nekro, () -> 5)).isEqualTo(5);
    }
}
