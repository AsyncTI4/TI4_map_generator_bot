package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// STYX_WEAK_WALL: a lone destroyer, cruiser or carrier parked on an egress (games 9911b, 9914a, 9926a/b) walls the
// fleet on the ingress off Styx. With the flag the wall is a beatable obstacle: Styx stays a feasible stage target
// (the fleet gathered through the wall, less the wall's cost) and the route share through it is weighted by the odds of
// beating the wall and one extra activation. A seat with STYX_FIGHT_THROUGH off also treats such a wall as a breach.
class StyxWeakWallTest extends BaseTi4Test {

    private FractureScenario fracture;

    @BeforeEach
    void setUp() {
        fracture = new FractureScenario();
    }

    private Game game() {
        return fracture.board.test.game;
    }

    private Player nekro() {
        return fracture.nekro();
    }

    private Player sol() {
        return fracture.board.test.sol;
    }

    private Tile styx() {
        return fracture.fracture(FractureScenario.STYX);
    }

    private TacticalPlanner.Context context() {
        return new TacticalPlanner.Context(game(), nekro());
    }

    private void fleetAt(Tile tile) {
        fracture.ships(tile, UnitType.Dreadnought, 3);
        fracture.ships(tile, UnitType.Carrier, 1);
        fracture.ships(tile, UnitType.Infantry, 4);
    }

    private List<UnitMove> fleetMoves(Tile tile) {
        return List.of(
                new UnitMove(tile.getPosition(), "space", UnitType.Dreadnought, 3),
                new UnitMove(tile.getPosition(), "space", UnitType.Carrier, 1));
    }

    // A pirate destroyer on frac2 and a Sol cruiser on frac6: both lanes closed by one weak ship each.
    private void weakWalls() {
        fracture.board.test.units(fracture.fracture("frac2"), "space", game().getNeutral(), UnitType.Destroyer, 1);
        fracture.board.test.units(fracture.fracture("frac6"), "space", sol(), UnitType.Cruiser, 1);
    }

    // Two pirate destroyers and a Sol dreadnought: neither wall is a lone weak ship.
    private void strongWalls() {
        fracture.board.test.units(fracture.fracture("frac2"), "space", game().getNeutral(), UnitType.Destroyer, 2);
        fracture.board.test.units(fracture.fracture("frac6"), "space", sol(), UnitType.Dreadnought, 1);
    }

    private double feasibility() {
        return TacticalPlanner.stageFeasibility(context(), styx(), game().getNeutral());
    }

    private double shareFromIngress() {
        return TacticalPlanner.styxShare(context(), fracture.ingress, styx(), fleetMoves(fracture.ingress), false);
    }

    @Test
    void aWeakWallLeavesStyxFeasibleAndReachable() {
        fleetAt(fracture.ingress);
        weakWalls();

        assertThat(StyxBreach.weakWalls(context()).stream().map(Tile::getPosition))
                .containsExactlyInAnyOrder("frac2", "frac6");
        assertThat(feasibility()).isPositive();
        double share = shareFromIngress();
        assertThat(share).isPositive();
        // The extra activation for the fight costs at least one step share.
        assertThat(share).isLessThanOrEqualTo(TacticalPlanner.FRACTURE_STEP_SHARE + 1e-9);

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_WEAK_WALL));
        assertThat(StyxBreach.weakWalls(context())).isEmpty();
        assertThat(feasibility()).isZero();
        assertThat(shareFromIngress()).isZero();
    }

    // STYX_WALL_BREAK_PLAN also counts a wall the fleet beats at least 0.7 of the time as weak (StyxWallBreakPlanTest),
    // and 3 dreadnoughts beat both of these walls, so the strong-wall cases below run with it off.
    @Test
    void aStrongWallStillWallsStyxOff() {
        fleetAt(fracture.ingress);
        strongWalls();
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_WALL_BREAK_PLAN));

        assertThat(StyxBreach.weakWalls(context())).isEmpty();
        assertThat(feasibility()).isZero();
        assertThat(shareFromIngress()).isZero();
    }

    // With STYX_FIGHT_THROUGH off a lone weak wall is still a one-fight breach under STYX_WEAK_WALL; strong walls are
    // not. With both flags off nothing is a breach, as before.
    @Test
    void aSeatThatDoesNotFightThroughStillBreaksAWeakWall() {
        fleetAt(fracture.ingress);
        weakWalls();
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH));

        assertThat(context().breaches())
                .containsEntry("frac2", StyxBreach.FIRST_FIGHT)
                .containsEntry("frac6", StyxBreach.FIRST_FIGHT);

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH, Experiment.STYX_WEAK_WALL));
        assertThat(context().breaches()).isEmpty();
        assertThat(StyxBreach.describe(game(), nekro())).isEqualTo("off");
    }

    @Test
    void aSeatThatDoesNotFightThroughLeavesStrongWallsAlone() {
        fleetAt(fracture.ingress);
        strongWalls();
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH, Experiment.STYX_WALL_BREAK_PLAN));

        assertThat(context().breaches()).isEmpty();
    }

    // The fleet waits at home behind weak walls: Styx itself joins the stage targets only with the flag.
    @Test
    void styxStaysAStageTargetBehindAWeakWall() {
        fleetAt(fracture.board.home);
        weakWalls();

        assertThat(TacticalPlanner.stageTargets(context()).stream().map(Tile::getPosition))
                .contains(FractureScenario.STYX);

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_WEAK_WALL));
        assertThat(TacticalPlanner.stageTargets(context()).stream().map(Tile::getPosition))
                .doesNotContain(FractureScenario.STYX);
    }

    // With STYX_FIGHT_THROUGH on and the weak-wall flag off the breach map is the one STYX_FIGHT_THROUGH built before.
    @Test
    void theBreachMapOfAFightThroughSeatIsUnchanged() {
        fleetAt(fracture.ingress);
        weakWalls();
        var with = context().breaches();

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_WEAK_WALL));
        assertThat(context().breaches()).isEqualTo(with);
    }
}
