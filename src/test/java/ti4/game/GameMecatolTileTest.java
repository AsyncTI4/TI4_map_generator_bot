package ti4.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.TestTable;

// getMecatolTile finds the board's Mecatol Rex system in one pass over the map. When a board holds more than one of
// the Mecatol systems, the one listed first in Constants.MECATOL_SYSTEMS wins, as it did when each was looked up in
// turn.
class GameMecatolTileTest extends BaseTi4Test {

    private TestTable test;

    @BeforeEach
    void setUp() {
        test = new TestTable();
    }

    @Test
    void findsTheStandardMecatolRex() {
        test.place("18", "000");
        test.place("26", "101");

        assertThat(test.game.getMecatolTile().getPosition()).isEqualTo("000");
        assertThat(test.game.mecatols()).containsExactly("mr");
    }

    @Test
    void findsAMecatolSystemListedLater() {
        test.place("26", "101");
        test.place("112", "000");

        assertThat(test.game.getMecatolTile().getTileID()).isEqualTo("112");
    }

    @Test
    void theSystemListedFirstWinsWhenTheBoardHoldsTwo() {
        test.place("112", "101");
        test.place("18", "000");

        assertThat(test.game.getMecatolTile().getTileID()).isEqualTo("18");
    }

    @Test
    void aBoardWithoutMecatolRexHasNone() {
        test.place("26", "101");

        assertThat(test.game.getMecatolTile()).isNull();
    }
}
