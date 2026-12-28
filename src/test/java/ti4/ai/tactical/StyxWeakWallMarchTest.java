package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// STYX_WEAK_WALL gives an origin walled off Styx by weak walls a march share (pastWeakWall). A strike into one of those
// walls is already priced by the breach term (StyxBreach.value), so styxMarchForfeit must not also credit it the march
// gain from the walled origin to the wall: that counted the same progress twice (a -2.2 forfeit, a bonus, here).
class StyxWeakWallMarchTest extends BaseTi4Test {

    private static final String EGRESS = "frac2";
    private static final String VOID = "frac3";

    private FractureScenario fracture;

    @BeforeEach
    void setUp() {
        fracture = new FractureScenario();
        Tile egress = fracture.fracture(EGRESS);
        egress.getSpaceUnitHolder().getUnitsByState().clear();
        fracture.ships(egress, UnitType.Dreadnought, 3);
        fracture.ships(egress, UnitType.Carrier, 1);
        // Every other lane to Styx is held by one pirate destroyer: the fleet on the egress is walled by weak walls.
        for (String wall : List.of("frac3", "frac5", "frac6")) {
            Tile tile = fracture.fracture(wall);
            tile.getSpaceUnitHolder().getUnitsByState().clear();
            fracture.board.test.units(tile, "space", fracture.board.test.game.getNeutral(), UnitType.Destroyer, 1);
        }
    }

    private TacticalPlanner.Context context() {
        return new TacticalPlanner.Context(fracture.board.test.game, fracture.nekro());
    }

    private static TacticalPlan strikeOnTheVoid() {
        return new TacticalPlan(
                Kind.ATTACK,
                VOID,
                List.of(
                        new UnitMove(EGRESS, "space", UnitType.Dreadnought, 3),
                        new UnitMove(EGRESS, "space", UnitType.Carrier, 1)),
                Map.of(),
                10);
    }

    @Test
    void aStrikeIntoAWeakWallGetsNoMarchGainOnTopOfItsBreachValue() {
        TacticalPlanner.Context context = context();
        Tile egress = fracture.fracture(EGRESS);
        Tile styx = fracture.fracture(FractureScenario.STYX);
        assertThat(context.breaches()).containsEntry(VOID, StyxBreach.FIRST_FIGHT);
        // The walled egress does have a march share through the weak wall, so a zero below is the gate, not a lack of
        // share.
        assertThat(TacticalPlanner.styxShare(context, egress, styx, context.stageGroup(egress), true))
                .isPositive();

        assertThat(TacticalPlanner.marchForfeitOf(context, strikeOnTheVoid(), Optional.empty()))
                .isZero();

        AiExperiments.disable(fracture.nekro(), Set.of(Experiment.STYX_WEAK_WALL));
        assertThat(TacticalPlanner.marchForfeitOf(context(), strikeOnTheVoid(), Optional.empty()))
                .isZero();
    }
}
