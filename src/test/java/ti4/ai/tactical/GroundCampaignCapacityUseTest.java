package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// CAPACITY_TRANSPORT and CAPACITY_PRODUCTION in the ground campaign: any ship with capacity can ferry ground forces (as
// the tactical planner now
// lets it), and the hypothetical upgraded carrier is the seat's own upgrade (Sol's Advanced Carrier II, capacity 8),
// not the generic Carrier II.
class GroundCampaignCapacityUseTest extends BaseTi4Test {

    private static final String OCCUPY = "otf";

    private AiTestGame test;

    @BeforeEach
    void setUp() {
        test = AiTestGame.withSolAi();
        test.game.setPhaseOfGame("action");
        test.game
                .getRealPlayers()
                .forEach(seat -> AiExperiments.enable(
                        seat, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION)));
    }

    private static void capacityUseOff(Player seat) {
        AiExperiments.disable(seat, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
    }

    private int eta(Player seat, boolean carrierTwo) {
        return GroundCampaign.of(test.game, seat).eta(OCCUPY, carrierTwo, false).rounds();
    }

    // Rarron holds 8 of the 9 ground forces Occupy the Fringe needs, and the dock system's only ship is a dreadnought
    // (capacity 1). It can carry the last infantry this round; without the experiment the campaign ignores it and
    // counts a round to build a carrier first.
    private Player nekroWithADreadnoughtBesideAnAlmostFullStack() {
        Player nekro = test.nekro;
        Tile home = test.nekroHome();
        nekro.addPlanet("tarmann");
        Tile tarmann = test.place("22", AiTestGame.neighbourOf(AiTestGame.HOME));
        nekro.setTacticalCC(3);
        nekro.setTg(6);
        nekro.setSecret(OCCUPY);
        test.units(tarmann, "tarmann", nekro, UnitType.Infantry, 8);
        test.units(home, "mordaiii", nekro, UnitType.Infantry, 3);
        test.units(home, "space", nekro, UnitType.Dreadnought, 1);
        return nekro;
    }

    @Test
    void aShipWithCapacityBelowThreeFerriesTheLastGroundForce() {
        Player nekro = nekroWithADreadnoughtBesideAnAlmostFullStack();
        int withCapacityUse = eta(nekro, false);

        capacityUseOff(nekro);

        assertThat(eta(nekro, false)).isGreaterThan(withCapacityUse);
    }

    @Test
    void aLoneDreadnoughtStillLeavesAHaulerWanted() {
        Player nekro = nekroWithADreadnoughtBesideAnAlmostFullStack();
        Tile home = test.game.getTileByPosition(AiTestGame.HOME);

        assertThat(GroundCampaign.of(test.game, nekro).haulerWanted(home)).isTrue();
    }

    // Sol: one Advanced Carrier (capacity 6) at Jord, 8 ground forces to move to the adjacent stack.
    // Advanced Carrier II (capacity 8) moves them in one trip; the generic Carrier II (capacity 6) needs two trips.
    private Player solWithOneCarrierAndEightToHaul() {
        Player sol = test.sol;
        Tile jord = test.place("01", AiTestGame.HOME);
        sol.addPlanet("jord");
        test.units(jord, "jord", sol, UnitType.Spacedock, 1);
        Tile tarmann = test.place("22", AiTestGame.neighbourOf(AiTestGame.HOME));
        sol.addPlanet("tarmann");
        sol.setTacticalCC(3);
        sol.setTg(6);
        sol.setSecret(OCCUPY);
        test.units(tarmann, "tarmann", sol, UnitType.Infantry, 1);
        test.units(jord, "jord", sol, UnitType.Infantry, 9);
        test.units(jord, "space", sol, UnitType.Carrier, 1);
        return sol;
    }

    @Test
    void solsUpgradedCarrierIsAdvancedCarrierTwo() {
        Player sol = solWithOneCarrierAndEightToHaul();

        assertThat(eta(sol, true)).isEqualTo(1);
        assertThat(eta(sol, false)).isGreaterThan(1);
    }

    @Test
    void withoutTheExperimentSolsUpgradeIsTheGenericCarrierTwo() {
        Player sol = solWithOneCarrierAndEightToHaul();

        capacityUseOff(sol);

        assertThat(eta(sol, true)).isEqualTo(eta(sol, false));
    }
}
