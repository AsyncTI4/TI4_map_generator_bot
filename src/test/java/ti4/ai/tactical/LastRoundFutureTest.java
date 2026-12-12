package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.GameHorizon;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// LAST_ROUND_FUTURE: in the likely last round a stage future counts only when its follow-up strike can still happen
// this round, that is when the seat has another tactical action and a staged ship reaches the target from the staging
// system. The board is RiftParkingTest's: Sardakk on nine of ten with Sway the Council ready, a Nekro carrier, a
// dreadnought and four infantry two systems from the Sardakk home.
class LastRoundFutureTest extends BaseTi4Test {

    private DefenseScenario board;
    private Tile launch;
    private Tile next;
    private Tile target;
    private TacticalPlanner.Gathering gathering;

    @BeforeEach
    void setUp() {
        board = RiftParkingTest.nearlyWinningNeighbour();
        String[] approach = RiftParkingTest.approach(board);
        launch = board.test.place("47", approach[0]);
        board.test.units(launch, "space", board.test.nekro, UnitType.Carrier, 1);
        board.test.units(launch, "space", board.test.nekro, UnitType.Dreadnought, 1);
        board.test.units(launch, "space", board.test.nekro, UnitType.Infantry, 4);
        next = board.test.place("48", approach[1]);
        target = board.test.game.getTileByPosition(DefenseScenario.SARDAKK_HOME_POSITION);
        board.test.nekro.setTacticalCC(3);
        gathering = TacticalPlanner.gather(context(), target, next, TacticalPlanner.stageLead(board.sardakk))
                .orElseThrow();
    }

    private TacticalPlanner.Context context() {
        return new TacticalPlanner.Context(board.test.game, board.test.nekro);
    }

    private double future(Tile staging) {
        return TacticalPlanner.futureScore(
                context(), target, board.sardakk, staging, gathering.ships(), gathering.cargo());
    }

    private void gateOff() {
        AiExperiments.disable(board.test.nekro, Set.of(Experiment.LAST_ROUND_FUTURE));
    }

    @Test
    void theBoardIsLikelyTheLastRound() {
        assertThat(GameHorizon.likelyLastRound(board.test.game, board.test.nekro))
                .isTrue();
    }

    // Staged next to the target with three tactic tokens left: the strike can follow this round, so the future stays.
    @Test
    void aFollowUpThisRoundKeepsTheFuture() {
        double gated = future(next);
        gateOff();

        assertThat(gated).isPositive().isEqualTo(future(next));
    }

    // One tactic token left: the stage spends it, so the strike waits for a round that never comes.
    @Test
    void withoutAnotherTacticalActionTheFutureIsZero() {
        board.test.nekro.setTacticalCC(1);

        assertThat(future(next)).isZero();
        gateOff();
        assertThat(future(next)).isPositive();
    }

    // Staged two systems out, no staged ship reaches the target this round, so the future is zero even with tokens.
    @Test
    void aStagingSystemOutOfReachThisRoundHasNoFuture() {
        assertThat(future(launch)).isZero();
        gateOff();
        assertThat(future(launch)).isPositive();
    }

    // Parking in a rift costs a later exit roll; in the likely last round there is no later exit, so the STAGE is
    // priced as is.
    @Test
    void inTheLastRoundParkingInARiftCostsNothing() {
        Tile rift = board.test.place(RiftParkingTest.RIFT, next.getPosition());
        List<UnitMove> moves = List.of(
                new UnitMove(launch.getPosition(), "space", UnitType.Carrier, 1),
                new UnitMove(launch.getPosition(), "space", UnitType.Dreadnought, 1));
        TacticalPlan plan = new TacticalPlan(Kind.STAGE, rift.getPosition(), moves, Map.of(), 5);

        assertThat(TacticalPlanner.riftPriced(context(), plan).score()).isEqualTo(5);
        gateOff();
        assertThat(TacticalPlanner.riftPriced(context(), plan).score()).isLessThan(5);
    }
}
