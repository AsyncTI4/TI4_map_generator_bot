package ti4.discord.interactions.commands.developer;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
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
    void gameRowCarriesRoundVpStatusAndWholeWeeksRunning() {
        Game game = new Game();
        game.setName("pbd1");
        game.setRound(4);
        game.setVp(14);
        long now = Duration.ofDays(100).toMillis();
        game.setCreationDateTime(now - Duration.ofDays(20).toMillis());

        // 20 days is 2 whole weeks; nobody has scored, so the leader is on 0.
        assertThat(ScanEronousTiles.EronousGame.of(game, List.of("101:er01"), now)
                        .csvRow())
                .isEqualTo("pbd1,1,4,0/14,2,101:er01");
    }

    @Test
    void tableCountsGamesPerTileCountAndCsvListsEveryGame() {
        List<ScanEronousTiles.EronousGame> games = List.of(
                new ScanEronousTiles.EronousGame("pbd1", 3, 8, 14, 5L, List.of("101:er01", "102:er02")),
                new ScanEronousTiles.EronousGame("pbd2", 6, 12, 10, 30L, List.of("103:er03", "104:er04")),
                new ScanEronousTiles.EronousGame("pbd3", 1, 0, 10, null, List.of("105:er05")));

        assertThat(ScanEronousTiles.gamesPerTileCountTable(games))
                .contains("    1 |     1")
                .contains("    2 |     2");
        // A game without a creation date leaves weeks_running empty.
        assertThat(ScanEronousTiles.gameListCsv(games))
                .startsWith("game,eronous_tiles,round,vp,weeks_running,tiles\n")
                .contains("pbd1,2,3,8/14,5,101:er01 102:er02\n")
                .contains("pbd3,1,1,0/10,,105:er05\n");
    }
}
