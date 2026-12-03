package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// STYX_WALL_BREAK_PLAN. Under STYX_WEAK_WALL a fleet at home behind a weak wall has a Styx march value through that
// wall (pastWeakWall), but "closer to Styx" still used the plain (walled) distance: every step toward the wall looked
// like
// no progress, so the stage onto the ingress was charged the whole home march value as a forfeit and never ranked.
// With the flag, distances to Styx fall back to the route that clears one weak wall (plus one system for the fight), so
// that stage is a march step and the stage against the wall (whose future already carries the breach progress, capped
// at
// Styx's stage prize) ranks. The flag also counts as weak any lone-holder wall without PDS that one of the seat's
// stacks
// beats in space at least 0.7 of the time, such as a lone dreadnought.
class StyxWallBreakPlanTest extends BaseTi4Test {

    private static FractureScenario board(boolean wallBreakPlan, boolean loneDreadnoughts) {
        FractureScenario fracture = new FractureScenario();
        if (!wallBreakPlan) AiExperiments.disable(fracture.nekro(), Set.of(Experiment.STYX_WALL_BREAK_PLAN));
        Tile home = fracture.board.home;
        fracture.ships(home, UnitType.Dreadnought, 3);
        fracture.ships(home, UnitType.Carrier, 1);
        fracture.ships(home, UnitType.Infantry, 4);
        UnitType wall = loneDreadnoughts ? UnitType.Dreadnought : UnitType.Destroyer;
        fracture.board.test.units(fracture.fracture("frac2"), "space", fracture.board.test.sol, wall, 1);
        fracture.board.test.units(
                fracture.fracture("frac6"),
                "space",
                fracture.board.test.sol,
                loneDreadnoughts ? UnitType.Dreadnought : UnitType.Cruiser,
                1);
        return fracture;
    }

    private static TacticalPlanner.Context context(FractureScenario fracture) {
        return new TacticalPlanner.Context(fracture.board.test.game, fracture.nekro());
    }

    private static Optional<TacticalPlan> stageOntoTheIngress(FractureScenario fracture) {
        return TacticalPlanner.ranked(fracture.board.test.game, fracture.nekro()).stream()
                .filter(plan -> plan.kind() == Kind.STAGE)
                .filter(plan -> plan.target().equals(fracture.ingress.getPosition()))
                .filter(plan -> plan.moves().stream().anyMatch(move -> move.type() == UnitType.Dreadnought))
                .findFirst();
    }

    private static TacticalPlan fleetToTheIngress(FractureScenario fracture) {
        String home = fracture.board.home.getPosition();
        return new TacticalPlan(
                Kind.STAGE,
                fracture.ingress.getPosition(),
                List.of(
                        new UnitMove(home, "space", UnitType.Dreadnought, 3),
                        new UnitMove(home, "space", UnitType.Carrier, 1),
                        new UnitMove(home, "space", UnitType.Infantry, 4)),
                java.util.Map.of(),
                4);
    }

    @Test
    void theStageTowardAWeakWallRanksWithTheFlag() {
        FractureScenario fracture = board(true, false);

        assertThat(StyxBreach.weakWalls(context(fracture)).stream().map(Tile::getPosition))
                .containsExactlyInAnyOrder("frac2", "frac6");
        assertThat(stageOntoTheIngress(fracture)).isPresent();
    }

    @Test
    void theStageTowardAWeakWallIsCrowdedOutWithoutTheFlag() {
        FractureScenario fracture = board(false, false);

        // Same weak walls: STYX_WEAK_WALL alone already sees them.
        assertThat(StyxBreach.weakWalls(context(fracture)).stream().map(Tile::getPosition))
                .containsExactlyInAnyOrder("frac2", "frac6");
        assertThat(stageOntoTheIngress(fracture)).isEmpty();
    }

    @Test
    void aStepTowardAWeakWallIsAMarchStepAndForfeitsNothing() {
        FractureScenario on = board(true, false);
        TacticalPlan plan = fleetToTheIngress(on);

        assertThat(TacticalPlanner.isMarchStep(on.board.test.game, on.nekro(), plan))
                .isTrue();
        assertThat(TacticalPlanner.marchForfeitOf(context(on), plan, Optional.empty()))
                .isZero();

        // Without the flag the ingress is no closer than home (both walled), so the stage forfeits the home march.
        FractureScenario off = board(false, false);
        assertThat(TacticalPlanner.isMarchStep(off.board.test.game, off.nekro(), plan))
                .isFalse();
        assertThat(TacticalPlanner.marchForfeitOf(context(off), plan, Optional.empty()))
                .isPositive();
    }

    @Test
    void aLoneDreadnoughtTheFleetBeatsIsAWeakWall() {
        FractureScenario on = board(true, true);
        assertThat(StyxBreach.weakWalls(context(on)).stream().map(Tile::getPosition))
                .containsExactlyInAnyOrder("frac2", "frac6");

        FractureScenario off = board(false, true);
        assertThat(StyxBreach.weakWalls(context(off))).isEmpty();
    }

    @Test
    void aLoneDreadnoughtStaysAWallForAFleetThatCannotBeatIt() {
        FractureScenario fracture = new FractureScenario();
        fracture.ships(fracture.board.home, UnitType.Carrier, 1);
        fracture.ships(fracture.board.home, UnitType.Infantry, 4);
        fracture.board.test.units(
                fracture.fracture("frac2"), "space", fracture.board.test.sol, UnitType.Dreadnought, 1);
        fracture.board.test.units(
                fracture.fracture("frac6"), "space", fracture.board.test.sol, UnitType.Dreadnought, 1);

        assertThat(StyxBreach.weakWalls(context(fracture))).isEmpty();
    }
}
