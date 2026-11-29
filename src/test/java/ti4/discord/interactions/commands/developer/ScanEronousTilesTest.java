package ti4.discord.interactions.commands.developer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.testUtils.BaseTi4Test;

class ScanEronousTilesTest extends BaseTi4Test {

    @Test
    void findsOnlyEronousTilesOnTheMap() {
        Game game = new Game();
        game.setTile(new Tile("er01", "101"));
        game.setTile(new Tile("er116b", "203"));
        game.setTile(new Tile("26", "102"));

        assertThat(ScanEronousTiles.eronousTiles(game)).containsExactly("101:er01", "203:er116b");
    }

    @Test
    void tableCountsGamesPerTileCountAndCsvListsEveryGame() {
        Map<String, List<String>> tilesByGame = new TreeMap<>(Map.of(
                "pbd1", List.of("101:er01", "102:er02"),
                "pbd2", List.of("103:er03", "104:er04"),
                "pbd3", List.of("105:er05")));

        assertThat(ScanEronousTiles.gamesPerTileCountTable(tilesByGame))
                .contains("    1 |     1")
                .contains("    2 |     2");
        assertThat(ScanEronousTiles.gameListCsv(tilesByGame))
                .startsWith("game,eronous_tiles,tiles\n")
                .contains("pbd1,2,101:er01 102:er02\n")
                .contains("pbd3,1,105:er05\n");
    }
}
