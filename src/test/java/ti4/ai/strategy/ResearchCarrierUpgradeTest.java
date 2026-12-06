package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// CAPACITY_TRANSPORT and CAPACITY_PRODUCTION: the board-aware Carrier II terms (fracture march, ground secret) also
// price a faction's own carrier
// upgrade, such as Sol's Advanced Carrier II, whose base upgrade is Carrier II.
class ResearchCarrierUpgradeTest extends BaseTi4Test {

    private static final String ADVANCED_CARRIER_II = "ac2";

    private AiTestGame test;
    private Player sol;

    @BeforeEach
    void setUp() {
        ResearchPlan.forgetAll();
        test = AiTestGame.withSolAi();
        sol = test.sol;
        test.game
                .getRealPlayers()
                .forEach(seat -> AiExperiments.enable(
                        seat, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION)));
    }

    @AfterEach
    void tearDown() {
        ResearchPlan.forgetAll();
    }

    @Test
    void advancedCarrierTwoIsACarrierUpgradeOnlyWithTheExperiment() {
        assertThat(ResearchPolicy.carrierUpgrade(sol, "cv2")).isTrue();
        assertThat(ResearchPolicy.carrierUpgrade(sol, ADVANCED_CARRIER_II)).isTrue();
        assertThat(ResearchPolicy.carrierUpgrade(sol, "dd2")).isFalse();

        AiExperiments.disable(sol, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));

        assertThat(ResearchPolicy.carrierUpgrade(sol, "cv2")).isTrue();
        assertThat(ResearchPolicy.carrierUpgrade(sol, ADVANCED_CARRIER_II)).isFalse();
    }

    // One Advanced Carrier at Jord and eight infantry to bring to the adjacent stack for Occupy the Fringe: Advanced
    // Carrier II (capacity 8) carries them in one trip instead of two, so it speeds the secret up.
    @Test
    void advancedCarrierTwoEarnsTheGroundSecretTerm() {
        Tile jord = test.place("01", AiTestGame.HOME);
        sol.addPlanet("jord");
        test.units(jord, "jord", sol, UnitType.Spacedock, 1);
        Tile tarmann = test.place("22", AiTestGame.neighbourOf(AiTestGame.HOME));
        sol.addPlanet("tarmann");
        sol.setTacticalCC(3);
        sol.setTg(6);
        sol.setSecret("otf");
        sol.addTech("gd");
        test.units(tarmann, "tarmann", sol, UnitType.Infantry, 1);
        test.units(jord, "jord", sol, UnitType.Infantry, 9);
        test.units(jord, "space", sol, UnitType.Carrier, 1);
        test.game.setPhaseOfGame("action");

        assertThat(ResearchPolicy.groundSecretValue(test.game, sol, Mapper.getTech(ADVANCED_CARRIER_II)))
                .isPositive();

        AiExperiments.disable(sol, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));

        assertThat(ResearchPolicy.groundSecretValue(test.game, sol, Mapper.getTech(ADVANCED_CARRIER_II)))
                .isZero();
    }
}
