package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class RussianGameplayPromptsTest extends BaseTi4Test {
    @Test
    void preservesDraftCommandsAcrossLanguages() {
        Msg prompt = Msg.of("common.game.snakeRequired");
        for (SupportedLanguage language : new SupportedLanguage[] {SupportedLanguage.EN, SupportedLanguage.RU}) {
            assertThat(Texts.getBean().render(prompt, language, null))
                    .contains("`/draft manage set_orchestrator public_snake`");
        }
    }

    @Test
    void preservesComponentNamesWhenSwitchingGameLanguage() {
        Game game = new Game();
        game.setName("gameplay-prompts");
        Msg label = Msg.of("common.game.moyin.button");
        game.setLanguage("ru");
        assertThat(Texts.getBean().render(label, Lang.of(game), game)).isEqualTo("Применить Moyin's Chosen");
        game.setLanguage("en");
        assertThat(Texts.getBean().render(label, Lang.of(game), game)).isEqualTo("Use Moyin's Chosen");
    }
}
