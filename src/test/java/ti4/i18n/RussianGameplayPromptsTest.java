package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class RussianGameplayPromptsTest extends BaseTi4Test {
    @Test
    void draftPromptUsesLocalizedCommandNamesAndPreservesTheOrchestratorValue() {
        Msg prompt = Msg.of("setup.draftIsntPublicSnakeDraft");
        assertThat(prompt.build(SupportedLanguage.EN)).contains("`/draft manage set_orchestrator public_snake`");
        assertThat(prompt.build(SupportedLanguage.RU))
                .contains("`/драфт управление задать_организатора тип_организатора:public_snake`");
    }

    @Test
    void preservesComponentNamesWhenSwitchingGameLanguage() {
        Game game = new Game();
        game.setName("gameplay-prompts");
        Msg label = Msg.of("common.moyinsChosen.button");
        game.setLanguage("ru");
        assertThat(Texts.getBean().build(label, Lang.of(game))).isEqualTo("Применить Moyin's Chosen");
        game.setLanguage("en");
        assertThat(Texts.getBean().build(label, Lang.of(game))).isEqualTo("Use Moyin's Chosen");
    }
}
