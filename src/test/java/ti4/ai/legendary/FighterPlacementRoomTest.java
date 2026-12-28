package ti4.ai.legendary;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Mirage Flight Academy and the Nucleus place fighters with the seat's ships; a space dock in that system holds up
// to 3 of them without capacity, so a destroyer at home still has room for 2.
class FighterPlacementRoomTest extends BaseTi4Test {

    @Test
    void theDockHoldsPlacedFighters() {
        AiTestGame test = new AiTestGame();
        AiExperiments.enable(test.nekro, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        Tile home = test.nekroHome();
        test.units(home, "space", test.nekro, UnitType.Destroyer, 1);
        test.units(home, "space", test.nekro, UnitType.Fighter, 1);

        assertThat(LegendaryOutlook.capacityRoom(test.nekro, home)).isEqualTo(2);

        AiExperiments.disable(test.nekro, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        assertThat(LegendaryOutlook.capacityRoom(test.nekro, home)).isEqualTo(-1);
    }
}
