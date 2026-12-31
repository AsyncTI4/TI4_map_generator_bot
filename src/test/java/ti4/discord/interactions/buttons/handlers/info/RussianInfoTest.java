package ti4.discord.interactions.buttons.handlers.info;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.service.player.PlayerStatsService;
import ti4.testUtils.BaseTi4Test;

class RussianInfoTest extends BaseTi4Test {

    @Test
    void playerInfoAndStatsFollowGameLanguage() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("info-test");
        var player = game.addPlayer("1", "Alice");
        player.setFaction(game, "sol");
        player.setColor("blue");
        game.setSpeakerUserID("1");
        game.setLanguage("ru");
        var ru = ListPlayerInfoButtonHandler.infoButtons(game);
        assertThat(ru)
                .extracting(Button::getLabel)
                .contains("Статистика игроков", "Цели")
                .allSatisfy(
                        label -> assertThat(label).containsPattern("[а-яА-Я]").hasSizeLessThanOrEqualTo(80));
        assertThat(PlayerStatsService.getPlayersCurrentStatsText(player, game))
                .contains("Председатель: `да`", "Жетоны приказов:", "ПО:")
                .doesNotContain("true", "false");
        game.setLanguage("en");
        var en = ListPlayerInfoButtonHandler.infoButtons(game);
        assertThat(ru)
                .extracting(Button::getCustomId)
                .containsExactlyElementsOf(en.stream().map(Button::getCustomId).toList());
        assertThat(PlayerStatsService.getPlayersCurrentStatsText(player, game))
                .contains("Speaker: `true`", "Command Tokens:", "VP:");
    }
}
