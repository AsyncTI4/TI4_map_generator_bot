package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// The STYXPROBE line carries the seat's trade goods and tactic tokens, an act flag for strikes the seat cannot
// activate, and leaves the seat's experiment switches as it found them after reading the STYX_REACH_FLEET factor.
class StyxProbeTest extends BaseTi4Test {

    private FractureScenario fracture;
    private Game game;
    private Player nekro;

    @BeforeEach
    void setUp() {
        fracture = new FractureScenario();
        game = fracture.board.test.game;
        nekro = fracture.nekro();
        game.setName("styxProbe");
        FractureMarch.forget(game.getName());
        fracture.board.test.aiIsActive("action");
        fracture.ships(fracture.ingress, UnitType.Dreadnought, 3);
        fracture.ships(fracture.ingress, UnitType.Carrier, 1);
        fracture.board.test.units(fracture.ingress, "space", nekro, UnitType.Infantry, 4);
    }

    @AfterEach
    void tearDown() {
        FractureMarch.forget(game.getName());
    }

    private String report() {
        return StyxProbe.report(game, nekro).orElseThrow();
    }

    // A fleet on the void next to Styx gives the probe a strike to report.
    private void fleetOnTheVoid() {
        Tile voidTile = fracture.fracture("frac3");
        fracture.ships(voidTile, UnitType.Dreadnought, 4);
        fracture.ships(voidTile, UnitType.Carrier, 1);
        fracture.board.test.units(voidTile, "space", nekro, UnitType.Infantry, 4);
    }

    @Test
    void reportsTradeGoodsAndTacticTokens() {
        fleetOnTheVoid();
        nekro.setTg(5);
        nekro.setTacticalCC(2);

        String line = report();

        assertThat(line).contains(" tg=5 tac=2").containsPattern(" atk=(true|false) .* act=1( |$)");
    }

    @Test
    void aStrikeWithoutATacticTokenIsMarkedUnactionable() {
        fleetOnTheVoid();
        nekro.setTacticalCC(0);

        String line = report();

        assertThat(line).contains(" tac=0").containsPattern(" atk=(true|false) .* act=0( |$)");
    }

    @Test
    void stagingFieldsAppearWhenTheSeatGathers() {
        String line = report();

        if (line.contains(" gathers=")) {
            assertThat(line).containsPattern(" closerDrop=\\d+/\\d+");
            if (line.contains(" stageSc=") && !line.contains(" stageSc=-")) {
                assertThat(line).containsPattern(" stationedMarch=-?\\d+\\.\\d{2} laterRoundsShare=\\d+\\.\\d{2}");
            }
        }
    }

    @Test
    void readingTheReachFleetFactorLeavesTheSwitchesAlone() {
        report();
        assertThat(nekro.getStoredValue(AiExperiments.DISABLED_KEY)).isEmpty();
        assertThat(AiExperiments.isControlSeat(nekro)).isFalse();

        AiExperiments.disable(nekro, Set.of(Experiment.STYX_REACH_FLEET, Experiment.STYX_WIN_POINT));
        String disabled = nekro.getStoredValue(AiExperiments.DISABLED_KEY);
        report();
        assertThat(nekro.getStoredValue(AiExperiments.DISABLED_KEY)).isEqualTo(disabled);
        assertThat(AiExperiments.enabled(nekro, Experiment.STYX_REACH_FLEET)).isFalse();
    }
}
