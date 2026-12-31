package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.TestTable;

// A defender left with only structures on a planet is offered "Remove Structures". Indoctrination can take the last
// defending infantry with no dice rolled, so it now asks the same question; without it the invader's units sat beside
// the defender's space dock and nobody controlled the planet cleanly.
class StructureRemovalOfferTest extends BaseTi4Test {

    private TestTable test;
    private UnitHolder lodor;
    private Tile tile;

    @BeforeEach
    void setUp() {
        test = new TestTable();
        test.nekroHome();
        tile = test.place("26", TestTable.neighbourOf(TestTable.HOME));
        lodor = tile.getUnitHolders().get("lodor");
    }

    @Test
    void aDockWithoutGroundForcesIsOnlyStructures() {
        test.units(tile, "lodor", test.sol, UnitType.Spacedock, 1);

        assertThat(StartCombatService.onlyStructuresLeft(test.sol, lodor)).isTrue();
    }

    @Test
    void groundForcesStillFight() {
        test.units(tile, "lodor", test.sol, UnitType.Spacedock, 1);
        test.units(tile, "lodor", test.sol, UnitType.Infantry, 1);

        assertThat(StartCombatService.onlyStructuresLeft(test.sol, lodor)).isFalse();
    }

    @Test
    void nothingLeftIsNoQuestion() {
        assertThat(StartCombatService.onlyStructuresLeft(test.sol, lodor)).isFalse();
    }
}
