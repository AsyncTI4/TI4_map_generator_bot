package ti4.service.fow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class RussianWhisperTest extends BaseTi4Test {
    @Test
    void anonymousWhispersNeverIncludeTheSender() {
        Game game = new Game();
        game.setLanguage("ru");
        String body = "Привет {sender} #1!";
        assertThat(WhisperService.received(game, "Bob", "Alice", true, body))
                .contains("Bob", "анонимное", body)
                .doesNotContain("Alice");
        assertThat(WhisperService.received(game, "Bob", "Alice", false, body)).contains("Bob", "Alice", body);
        game.setLanguage("en");
        assertThat(WhisperService.received(game, "Bob", "Alice", true, body))
                .isEqualTo("Attention Bob! [REDACTED] says: " + body);
    }

    @Test
    void confirmationUsesAnonymitySettingAndGameMode() {
        Game game = new Game();
        game.setLanguage("ru");
        assertThat(WhisperService.confirmation(game, "Alice", "Bob", false, "[REDACTED]"))
                .contains("Bob", "[REDACTED]")
                .doesNotContain("анонимное", "соседям");
        game.setFowMode(true);
        assertThat(WhisperService.confirmation(game, "Alice", "Bob", true, "Привет"))
                .contains("анонимное", "только соседям");
        game.setLanguage("en");
        assertThat(WhisperService.confirmation(game, "Alice", "Bob", false, "hi"))
                .isEqualTo("Alice(You) said: \"hi\" to Bob\n-# In Fog of War, whisper only to your neighbours.");
    }
}
