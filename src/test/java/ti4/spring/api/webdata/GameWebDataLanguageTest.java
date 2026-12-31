package ti4.spring.api.webdata;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.persistence.TestGameHarness;
import ti4.testUtils.BaseTi4Test;

class GameWebDataLanguageTest extends BaseTi4Test {

    @Test
    void webDataNamesTheLanguageOfTheGame() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            assertThat(GameWebDataService.buildWebData(game)).containsEntry("language", "en");

            game.setLanguage("ru");

            assertThat(GameWebDataService.buildWebData(game)).containsEntry("language", "ru");
        }
    }

    @Test
    void gamesWithAnAiSeatStayEnglish() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setLanguage("ru");
            game.addPlayer("7100000000000001", "ai");

            assertThat(GameWebDataService.buildWebData(game)).containsEntry("language", "en");
        }
    }
}
