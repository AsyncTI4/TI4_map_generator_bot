package ti4.ai.l1z1x;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlanner;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// A rival's space dock and PDS stand on Lodor, next to the L1Z1X home, with no ground forces. Landing there takes the
// planet without a ground combat, and Assimilate (tirules2 Assimilate I) turns both structures into L1Z1X's own. The
// planner used to value the strike as if the structures were only destroyed (the rival's loss, at the kill share),
// so a dreadnought escort scored below an ordinary planet grab.
class AssimilateTargetTest extends BaseTi4Test {

    private static final String L1Z1X_ID = "300000000000000003";
    private static final double DOCK_AND_PDS = 7.0;

    private AiTestGame test;
    private Player l1z1x;
    private Tile home;
    private Tile lodor;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        l1z1x = test.addSeat(L1Z1X_ID, "l1z1x", "red");
        home = test.place("06", AiTestGame.HOME);
        l1z1x.addPlanet("0.0.0");
        test.units(home, "0.0.0", l1z1x, UnitType.Spacedock, 1);
        test.units(home, "0.0.0", l1z1x, UnitType.Pds, 1);
        test.units(home, "0.0.0", l1z1x, UnitType.Infantry, 2);
        lodor = test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.solHomeBeside(lodor.getPosition());
        test.sol.addPlanet("lodor");
        test.units(lodor, "lodor", test.sol, UnitType.Pds, 1);
        test.units(lodor, "lodor", test.sol, UnitType.Spacedock, 1);
        test.units(home, "space", l1z1x, UnitType.Carrier, 1);
        test.units(home, "space", l1z1x, UnitType.Infantry, 3);
        l1z1x.setTacticalCC(3);
        test.game.setPhaseOfGame("action");
    }

    private Optional<TacticalPlan> strikeOnLodor() {
        return TacticalPlanner.ranked(test.game, l1z1x).stream()
                .filter(plan -> plan.target().equals(lodor.getPosition()))
                .filter(plan -> plan.landings().containsKey("lodor"))
                .findFirst();
    }

    private void withoutAuditFixes() {
        AiExperiments.disable(l1z1x, Set.of(Experiment.FACTION_AUDIT_FIXES));
    }

    private String freeNeighbourOfHome() {
        return ti4.model.MapPositionMapper.getAdjacentTilePositions(AiTestGame.HOME).stream()
                .filter(position -> !"x".equals(position) && test.game.getTileByPosition(position) == null)
                .findFirst()
                .orElseThrow();
    }

    private String topTarget() {
        return TacticalPlanner.ranked(test.game, l1z1x).getFirst().target();
    }

    // The self-play scenario in round 1: the strike on the dock and PDS (about 6.5) lost to claiming two free planets
    // (about 8.5), and the next turns had other plans. With the structures counted the strike comes first.
    @Test
    void theInvasionOutranksClaimingFreePlanets() {
        test.units(home, "space", l1z1x, UnitType.Dreadnought, 1);
        Tile free = test.place("27", freeNeighbourOfHome());

        assertThat(topTarget()).isEqualTo(lodor.getPosition());

        withoutAuditFixes();
        assertThat(topTarget()).isEqualTo(free.getPosition());
    }

    @Test
    void theAssimilatedStructuresAreCountedOnTopOfTheirLoss() {
        test.units(home, "space", l1z1x, UnitType.Dreadnought, 1);
        double with = strikeOnLodor().orElseThrow().score();
        withoutAuditFixes();
        double without = strikeOnLodor().orElseThrow().score();

        // The dreadnought soaks the PDS shot, so the landing always succeeds and the full dock and PDS are gained.
        assertThat(with - without).isCloseTo(DOCK_AND_PDS, org.assertj.core.data.Offset.offset(0.5));
    }

    @Test
    void noStructuresAreCountedWhenReinforcementsAreShort() {
        // Three space docks are the cap and all three are on the board. By the rules L1Z1X could still take the dock by
        // moving one of its own from a system without its command token (tirules2 Assimilate III), and the PDS either
        // way. The engine's Assimilate button swaps every structure at once from reinforcements and offers no such
        // move, so the AI leaves the button rather than overfill its reinforcements, and the planner counts nothing.
        test.units(home, "space", l1z1x, UnitType.Dreadnought, 1);
        Tile spare = test.place("27", freeNeighbourOfHome());
        l1z1x.addPlanet("newalbion");
        l1z1x.addPlanet("starpoint");
        test.units(spare, "newalbion", l1z1x, UnitType.Spacedock, 1);
        test.units(spare, "starpoint", l1z1x, UnitType.Spacedock, 1);
        double with = strikeOnLodor().orElseThrow().score();
        withoutAuditFixes();
        double without = strikeOnLodor().orElseThrow().score();

        assertThat(with).isCloseTo(without, org.assertj.core.data.Offset.offset(0.5));
    }
}
