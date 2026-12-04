package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class LangTest extends BaseTi4Test {

    @Test
    void nullGameIsEnglish() {
        assertThat(Lang.of(null)).isEqualTo(SupportedLanguage.EN);
    }

    @Test
    void defaultGameIsEnglish() {
        assertThat(Lang.of(new Game())).isEqualTo(SupportedLanguage.EN);
    }

    @Test
    void storedLanguageTagIsUsed() {
        Game game = new Game();
        game.setLanguage("ru");

        assertThat(Lang.of(game)).isEqualTo(SupportedLanguage.RU);
    }

    @Test
    void unknownTagFallsBackToEnglish() {
        Game game = new Game();
        game.setLanguage("xx");

        assertThat(Lang.of(game)).isEqualTo(SupportedLanguage.EN);
    }

    @Test
    void gameWithAnAiSeatStaysEnglish() {
        Game game = new Game();
        game.setLanguage("ru");
        game.addPlayer("7100000123456789", "AI seat");

        assertThat(Lang.of(game)).isEqualTo(SupportedLanguage.EN);
    }

    @Test
    void ordinaryDiscordIdDoesNotCountAsAnAiSeat() {
        Game game = new Game();
        game.setLanguage("ru");
        // 18-digit snowflake that happens to share the AI prefix; only 16-digit ids are AI seats.
        game.addPlayer("710000012345678901", "Human");

        assertThat(Lang.of(game)).isEqualTo(SupportedLanguage.RU);
    }
}
