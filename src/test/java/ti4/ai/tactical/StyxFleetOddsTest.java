package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.scoring.WinOdds;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// STYX_FLEET_BY_ODDS sizes the Styx strike fleet to the fewest dreadnoughts (plus one carrier) whose space fight
// against the neutral garrison (two dreadnoughts and a destroyer) times the landing of the infantry they carry against
// three neutral infantry reaches an even chance. Off, the fleet is the fixed three dreadnoughts and a carrier.
class StyxFleetOddsTest extends BaseTi4Test {

    private static final String LETNEV_ID = "200000000000000003";
    private static final String HACAN_ID = "200000000000000004";

    private FractureScenario fracture;
    private Player letnev;
    private Player hacan;

    @BeforeEach
    void setUp() {
        fracture = new FractureScenario();
        letnev = fracture.board.test.addSeat(LETNEV_ID, "letnev", "green");
        hacan = fracture.board.test.addSeat(HACAN_ID, "hacan", "yellow");
        // A Letnev at war: Dreadnought II, Non-Euclidean Shielding and trade goods for Munitions Reserves.
        letnev.addTech("dn2");
        letnev.addTech("nes");
        letnev.setTg(6);
    }

    private int dreadnoughts(Player seat) {
        return StyxFleetOdds.dreadnoughts(fracture.board.test.game, seat);
    }

    @Test
    void aStrongSeatNeedsFewerDreadnoughtsThanAWeakSeat() {
        // Measured: the Letnev take chance is 0.12 with one dreadnought and 0.95 with two; Hacan is 0.40 with two
        // and 0.93 with three. So Letnev sends two dreadnoughts and Hacan three.
        assertThat(dreadnoughts(letnev)).isEqualTo(2);
        assertThat(dreadnoughts(hacan)).isEqualTo(3);
        assertThat(dreadnoughts(letnev)).isLessThan(dreadnoughts(hacan));
    }

    @Test
    void theChosenFleetReachesAnEvenChanceAndOneFewerDoesNot() {
        int needed = dreadnoughts(hacan);
        assertThat(needed).isBetween(1, StyxFleetOdds.MAX_DREADNOUGHTS);
        if (needed < StyxFleetOdds.MAX_DREADNOUGHTS) {
            assertThat(StyxFleetOdds.takeChance(fracture.board.test.game, hacan, needed))
                    .isGreaterThanOrEqualTo(WinOdds.MAJORITY);
        }
        if (needed > 1) {
            assertThat(StyxFleetOdds.takeChance(fracture.board.test.game, hacan, needed - 1))
                    .isLessThan(WinOdds.MAJORITY);
        }
    }

    // The fleet plan reads the odds: dreadnoughts follow the seat's odds and the infantry fill what they carry.
    @Test
    void theFleetPlanFollowsTheOdds() {
        int needed = dreadnoughts(letnev);

        assertThat(FractureCampaign.dreadnoughts(fracture.board.test.game, letnev))
                .isEqualTo(needed);
        assertThat(FractureCampaign.infantry(fracture.board.test.game, letnev))
                .isEqualTo(StyxFleetOdds.carried(letnev, needed));
    }

    // A rival stack bigger than the odds fleet still sets the floor, as before.
    @Test
    void aBiggerRivalStackIsStillTheFloor() {
        fracture.board.test.units(fracture.board.staging, "space", fracture.board.sardakk, UnitType.Dreadnought, 7);

        assertThat(FractureCampaign.fleetShips(fracture.board.test.game, letnev))
                .isEqualTo(7);
    }

    @Test
    void flagOffKeepsTheFixedFleet() {
        AiExperiments.disable(letnev, Set.of(Experiment.STYX_FLEET_BY_ODDS));
        AiExperiments.disable(hacan, Set.of(Experiment.STYX_FLEET_BY_ODDS));

        for (Player seat : new Player[] {letnev, hacan}) {
            assertThat(FractureCampaign.fleetShips(fracture.board.test.game, seat))
                    .isEqualTo(FractureCampaign.TAKING_SHIPS);
            assertThat(FractureCampaign.dreadnoughts(fracture.board.test.game, seat))
                    .isEqualTo(FractureCampaign.DREADNOUGHTS);
            assertThat(FractureCampaign.infantry(fracture.board.test.game, seat))
                    .isEqualTo(Math.max(
                            FractureCampaign.INFANTRY, StyxFleetOdds.carried(seat, FractureCampaign.DREADNOUGHTS)));
        }
    }
}
