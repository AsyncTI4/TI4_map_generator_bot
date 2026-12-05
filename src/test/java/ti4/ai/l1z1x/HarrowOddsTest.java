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

// Harrow in the ground-combat odds: the L1Z1X seat's bombardment units in the system roll after every round of the
// invasion. The planner paths (strike planning, shield, 2RAM) are covered in StrikeHarrowTest; this covers the hit
// distribution itself and the live odds of a ground combat already under way.
class HarrowOddsTest extends BaseTi4Test {

    private static final String LODOR = "lodor";
    private static final Map<UnitType, Integer> DREADNOUGHTS = Map.of(UnitType.Dreadnought, 2);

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

    private boolean harrows() {
        return HarrowOdds.hitsPerRound(test.game, test.nekro, tile, lodor, DREADNOUGHTS).length > 1;
    }

    private void groundCombatUnderWay() {
        test.units(tile, LODOR, test.nekro, UnitType.Infantry, 2);
        test.game.setActivePlayerID(test.nekro.getUserID());
    }

    private double liveLoss() {
        return CombatForecast.lossChance(test.game, test.nekro, position, LODOR).orElseThrow();
    }

    private double liveLossWithoutHarrow() {
        test.nekro.removeAbility(HarrowRules.ABILITY);
        double loss = liveLoss();
        test.nekro.addAbility(HarrowRules.ABILITY);
        return loss;
    }

    @Test
    void dreadnoughtsGiveAHitDistribution() {
        assertThat(harrows()).isTrue();
    }

    @Test
    void flagOffGivesNoHits() {
        AiExperiments.disable(test.nekro, EnumSet.of(Experiment.FACTION_AUDIT_FIXES));

        assertThat(harrows()).isFalse();
    }

    @Test
    void noBombardmentUnitsNoHarrow() {
        assertThat(HarrowOdds.hitsPerRound(test.game, test.nekro, tile, lodor, Map.of(UnitType.Carrier, 2)))
                .containsExactly(1.0);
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

    // The odds read while the ground combat is under way (extra die, first-round swings) count Harrow too.
    @Test
    void liveGroundCombatOddsCountHarrowForTheActiveInvader() {
        groundCombatUnderWay();

        assertThat(liveLoss()).isLessThan(liveLossWithoutHarrow() - 0.1);
    }

    // The defender reads the same duel: an active L1Z1X overhead makes it more likely to lose the planet.
    @Test
    void liveGroundCombatOddsCountHarrowForTheDefender() {
        groundCombatUnderWay();
        double defenderLoss =
                CombatForecast.lossChance(test.game, test.sol, position, LODOR).orElseThrow();
        test.nekro.removeAbility(HarrowRules.ABILITY);
        double withoutHarrow =
                CombatForecast.lossChance(test.game, test.sol, position, LODOR).orElseThrow();

        assertThat(defenderLoss).isGreaterThan(withoutHarrow + 0.1);
    }

    // Harrow is the active player's ability: an L1Z1X that is not active gets no extra hits.
    @Test
    void liveOddsIgnoreHarrowWhenTheSeatIsNotActive() {
        groundCombatUnderWay();
        test.game.setActivePlayerID(test.sol.getUserID());

        assertThat(liveLoss()).isEqualTo(liveLossWithoutHarrow());
    }
}
