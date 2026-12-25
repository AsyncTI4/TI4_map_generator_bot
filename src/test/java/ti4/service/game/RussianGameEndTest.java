package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.service.statistics.game.WinningPathHelper;
import ti4.testUtils.BaseTi4Test;

class RussianGameEndTest extends BaseTi4Test {
    @Test
    void summaryUsesGameLanguageWithoutChangingStatistics() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("final-score");
        var player = game.addPlayer("1", "Alice");
        player.setFaction(game, "sol");
        player.setColor("blue");
        String key = WinningPathHelper.buildWinningPath(game, player);
        game.setPlayersChoiceMode(true);
        game.setLanguage("ru");
        assertThat(game.getGameModesText()).contains("Players' Choice");
        assertThat(EndGameService.getGameEndText(game))
                .contains("Партия: __final-score__", "Игроки:", "Режимы игры:", "ПО", "Выбор игроков");
        assertThat(WinningPathHelper.describe(WinningPathHelper.breakDownWinningPath(game, player), game))
                .contains("Общие цели");
        assertThat(WinningPathHelper.buildWinningPath(game, player)).isEqualTo(key);
        game.setLanguage("en");
        assertThat(EndGameService.getGameEndText(game))
                .contains("Game: __final-score__", "Players:", "Game Modes:", "VP", "Players' Choice");
    }
}
