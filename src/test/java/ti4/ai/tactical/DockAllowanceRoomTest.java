package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Fighters resting under the seat's space dock (up to 3) do not fill ship capacity, so the room left for ground
// forces counts only the fighters beyond the dock. With CAPACITY_TRANSPORT and CAPACITY_PRODUCTION off every fighter
// still fills capacity.
class DockAllowanceRoomTest extends BaseTi4Test {

    private final AiTestGame test = new AiTestGame();
    private final Tile home = test.nekroHome();

    @BeforeEach
    void setUp() {
        test.game
                .getRealPlayers()
                .forEach(seat -> AiExperiments.enable(
                        seat, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION)));
    }

    private void carrierWithFighters(int fighters) {
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "space", test.nekro, UnitType.Fighter, fighters);
    }

    private void controlSeat() {
        AiExperiments.disable(test.nekro, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
    }

    // A carrier (4) and 3 fighters at home: the dock holds the fighters, so 4 infantry still fit aboard.
    @Test
    void groundDropStagingCountsTheDock() {
        carrierWithFighters(3);

        assertThat(GroundDrops.transportRoom(test.nekro, home)).isEqualTo(4);

        controlSeat();
        assertThat(GroundDrops.transportRoom(test.nekro, home)).isEqualTo(1);
    }

    // Retreating into a home with a dock: 5 fighters there leave the carrier 2 seats for evacuated ground forces.
    @Test
    void retreatEvacuationCountsTheDock() {
        carrierWithFighters(5);

        assertThat(RetreatRules.spareCapacity(test.nekro, home)).isEqualTo(2);

        controlSeat();
        assertThat(RetreatRules.spareCapacity(test.nekro, home)).isEqualTo(-1);
    }

    // After winning a space combat in a system holding the seat's dock, 3 surviving fighters stay under it; only the
    // fourth needs the carrier, which therefore keeps 3 seats for the infantry it brought.
    @Test
    void strikeSurvivorsRestUnderTheDock() {
        Map<UnitType, Integer> survivors = Map.of(UnitType.Carrier, 1, UnitType.Fighter, 4);

        Map<UnitType, Integer> cargo = new EnumMap<>(Map.of(UnitType.Infantry, 4));
        Map<UnitType, Integer> dropped = StrikeEvaluator.dropExcessCargo(test.nekro, cargo, survivors, false, 0, 3);
        assertThat(dropped).containsEntry(UnitType.Infantry, 1).doesNotContainKey(UnitType.Fighter);
        assertThat(cargo).containsEntry(UnitType.Infantry, 3);

        Map<UnitType, Integer> without = new EnumMap<>(Map.of(UnitType.Infantry, 4));
        Map<UnitType, Integer> droppedWithout =
                StrikeEvaluator.dropExcessCargo(test.nekro, without, survivors, false, 0, 0);
        assertThat(droppedWithout).containsEntry(UnitType.Infantry, 4);
    }
}
