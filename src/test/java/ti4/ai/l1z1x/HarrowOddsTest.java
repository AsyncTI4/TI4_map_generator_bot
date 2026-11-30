package ti4.ai.l1z1x;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.tactical.CombatForecast;
import ti4.game.Planet;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;
import ti4.testUtils.BaseTi4Test;

// Harrow in the planners' ground-combat odds: the L1Z1X seat's bombardment units in the system roll after every round
// of the invasion, so dreadnoughts overhead make a landing more likely to win.
class HarrowOddsTest extends BaseTi4Test {

    private static final String LODOR = "lodor";
    private static final Map<UnitType, Integer> LANDING = Map.of(UnitType.Infantry, 2);

    private AiTestGame test;
    private String position;
    private Tile tile;
    private Planet lodor;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.nekroHome();
        test.nekro.addAbility(HarrowRules.ABILITY);
        position = AiTestGame.neighbourOf(AiTestGame.HOME);
        tile = test.place("26", position);
        lodor = (Planet) tile.getUnitHolders().get(LODOR);
        test.sol.addPlanet(LODOR);
        test.units(tile, LODOR, test.sol, UnitType.Infantry, 3);
        test.units(tile, "space", test.nekro, UnitType.Dreadnought, 2);
    }

    private double landingWin() {
        return CombatForecast.landingWin(test.game, test.nekro, position, LODOR, LANDING, false);
    }

    private boolean harrows() {
        return HarrowOdds.hitsPerRound(test.game, test.nekro, tile, lodor, Map.of(UnitType.Dreadnought, 2)).length > 1;
    }

    private double withoutHarrow() {
        test.nekro.removeAbility(HarrowRules.ABILITY);
        double win = landingWin();
        test.nekro.addAbility(HarrowRules.ABILITY);
        return win;
    }

    @Test
    void dreadnoughtsOverheadRaiseTheLandingWin() {
        double plain = withoutHarrow();

        assertThat(harrows()).isTrue();
        assertThat(landingWin()).isGreaterThan(plain + 0.15);
    }

    @Test
    void flagOffLeavesTheOddsAsBefore() {
        double plain = withoutHarrow();
        AiExperiments.disable(test.nekro, EnumSet.of(Experiment.FACTION_AUDIT_FIXES));

        assertThat(harrows()).isFalse();
        assertThat(landingWin()).isEqualTo(plain);
    }

    // Harrow I: the Planetary Shield of a PDS stops it.
    @Test
    void planetaryShieldBlocksIt() {
        test.units(tile, LODOR, test.sol, UnitType.Pds, 1);

        assertThat(harrows()).isFalse();
        assertThat(landingWin()).isEqualTo(withoutHarrow());
    }

    // An unlocked 2RAM ignores the Planetary Shield for every bombardment of the seat.
    @Test
    void twoRamLiftsTheShield() {
        test.units(tile, LODOR, test.sol, UnitType.Pds, 1);
        test.nekro.addLeader("l1z1xcommander");
        assertThat(harrows()).isFalse();

        test.nekro.getLeader("l1z1xcommander").orElseThrow().setLocked(false);

        assertThat(harrows()).isTrue();
        assertThat(landingWin()).isGreaterThan(withoutHarrow());
    }

    // Harrow IV α: an Annihilator on another planet of the system bombards too.
    @Test
    void mechsOnOtherPlanetsOfTheSystemCount() {
        String other = MapPositionMapper.getAdjacentTilePositions(AiTestGame.HOME).stream()
                .filter(candidate -> !"x".equals(candidate) && !candidate.equals(position))
                .findFirst()
                .orElseThrow();
        Tile system = test.place("27", other);
        test.units(system, "starpoint", test.nekro, UnitType.Mech, 1);
        test.units(system, "newalbion", test.nekro, UnitType.Mech, 1);
        Planet newAlbion = (Planet) system.getUnitHolders().get("newalbion");

        assertThat(HarrowOdds.bombardingUnits(system, test.nekro, newAlbion, Map.of(UnitType.Dreadnought, 1)))
                .containsEntry(UnitType.Dreadnought, 1)
                .containsEntry(UnitType.Mech, 1);
    }

    @Test
    void noBombardmentUnitsNoHarrow() {
        assertThat(HarrowOdds.hitsPerRound(test.game, test.nekro, tile, lodor, Map.of(UnitType.Carrier, 2)))
                .containsExactly(1.0);
    }
}
