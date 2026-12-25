package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.service.turn.StartTurnMessages;
import ti4.testUtils.BaseTi4Test;

class RussianDeckMenuTest extends BaseTi4Test {
    @Test
    void deckActionsKeepTheirIdsAndIcons() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("deck-menu");
        game.setLanguage("ru");
        var russian = ButtonHelper.deckButtons(game);
        game.setLanguage("en");
        var english = ButtonHelper.deckButtons(game);
        assertThat(russian).hasSameSizeAs(english).hasSizeLessThanOrEqualTo(25).isNotEmpty();
        for (int i = 0; i < english.size(); i++) {
            var button = russian.get(i);
            assertThat(button.getCustomId()).isEqualTo(english.get(i).getCustomId());
            assertThat(button.getEmoji()).isEqualTo(english.get(i).getEmoji());
            assertThat(button.getLabel()).containsPattern("[а-яА-Я]").hasSizeLessThanOrEqualTo(80);
        }
    }

    @Test
    void storedPathTokensStillResolveAfterSwitchingLanguage() {
        Game game = new Game();
        game.setName("path-menu");
        var player = game.addPlayer("1", "Alice");
        game.setLanguage("ru");
        assertThat(StartTurnMessages.pathName(player, "Tactical Action")).isEqualTo("Тактическое действие");
        assertThat(StartTurnMessages.pathName(player, "Pass Action")).isEqualTo("Спасовать");
        assertThat(StartTurnMessages.pathName(player, "custom")).isEqualTo("custom");
        game.setLanguage("en");
        assertThat(StartTurnMessages.pathName(player, "Pass Action")).isEqualTo("Pass Action");
    }
}
