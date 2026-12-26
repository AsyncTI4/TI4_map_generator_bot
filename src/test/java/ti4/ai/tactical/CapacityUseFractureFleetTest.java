package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.tactical.ProductionPlanner.BuildPlan;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// CAPACITY_TRANSPORT and CAPACITY_PRODUCTION for the Styx fleet: a war sun at the Fracture dock is strength and room.
// It stands in for a
// dreadnought, and its six seats hold the landing, so no carrier is needed. Without a war sun or flagship at the dock
// the fleet keeps its carrier.
class CapacityUseFractureFleetTest extends BaseTi4Test {

    private FractureScenario fracture;
    private Game game;
    private Player nekro;

    @BeforeEach
    void setUp() {
        fracture = new FractureScenario();
        game = fracture.board.test.game;
        nekro = fracture.nekro();
        nekro.addOwnedUnitByID("warsun");
        game.getRealPlayers()
                .forEach(seat -> AiExperiments.enable(
                        seat, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION)));
    }

    private void warSunAtTheDock() {
        fracture.ships(fracture.board.home, UnitType.Warsun, 1);
    }

    private void capacityUseOff() {
        AiExperiments.disable(nekro, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
    }

    @Test
    void aWarSunAtTheDockStandsInForADreadnoughtAndTheCarrier() {
        int plain = FractureCampaign.dreadnoughts(game, nekro);
        warSunAtTheDock();

        assertThat(FractureCampaign.heavyShips(game, nekro)).isEqualTo(Map.of(UnitType.Warsun, 1));
        assertThat(FractureCampaign.dreadnoughts(game, nekro)).isLessThan(plain);
        assertThat(FractureCampaign.carriers(game, nekro)).isZero();
        assertThat(FractureCampaign.infantry(game, nekro))
                .isEqualTo(StyxFleetOdds.carried(game, nekro, FractureCampaign.dreadnoughts(game, nekro)));
        // The march fleet StyxBreach scores is the war sun, the remaining dreadnoughts and no carrier.
        assertThat(FractureCampaign.fleet(game, nekro))
                .isEqualTo(Map.of(
                        UnitType.Warsun, 1,
                        UnitType.Dreadnought, FractureCampaign.dreadnoughts(game, nekro),
                        UnitType.Carrier, 0));
    }

    @Test
    void withoutAHeavyShipTheFleetKeepsItsCarrier() {
        assertThat(FractureCampaign.heavyShips(game, nekro)).isEmpty();
        assertThat(FractureCampaign.carriers(game, nekro)).isEqualTo(FractureCampaign.CARRIERS);
    }

    @Test
    void flagOffIgnoresTheWarSun() {
        capacityUseOff();
        int plain = FractureCampaign.dreadnoughts(game, nekro);
        warSunAtTheDock();

        assertThat(FractureCampaign.heavyShips(game, nekro)).isEmpty();
        assertThat(FractureCampaign.dreadnoughts(game, nekro)).isEqualTo(plain);
        assertThat(FractureCampaign.carriers(game, nekro)).isEqualTo(FractureCampaign.CARRIERS);
        assertThat(FractureCampaign.fleet(game, nekro))
                .isEqualTo(Map.of(UnitType.Dreadnought, plain, UnitType.Carrier, FractureCampaign.CARRIERS));
    }

    // The dock builds the fleet: with the war sun there it builds fewer dreadnoughts for Styx.
    @Test
    void theDockBuildsFewerStyxDreadnoughtsBesideAWarSun() {
        warSunAtTheDock();
        nekro.setFleetCC(8);
        nekro.setTg(20);

        BuildPlan with = ProductionPlanner.plan(game, nekro, fracture.board.home);
        capacityUseOff();
        BuildPlan without = ProductionPlanner.plan(game, nekro, fracture.board.home);

        assertThat(with.units(UnitType.Dreadnought)).isLessThan(without.units(UnitType.Dreadnought));
    }
}
