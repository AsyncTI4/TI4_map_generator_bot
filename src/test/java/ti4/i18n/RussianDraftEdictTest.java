package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.draft.FrankenDraft;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class RussianDraftEdictTest extends BaseTi4Test {
    @Test
    void updatesDraftStatusInTheCurrentGameLanguage() {
        Game game = new Game();
        game.setName("draft-language-test");
        FrankenDraft draft = new FrankenDraft(game);
        game.setLanguage("ru");
        assertThat(draft.getDraftStatusMessage()).contains("Ход драфта");
        assertThat(draft.getFinishedBuildingMessage()).contains("Создание фракций");
        game.setLanguage("en");
        assertThat(draft.getDraftStatusMessage()).contains("Draft Status");
    }

    @Test
    void inflectsBothBagSizesIndependently() {
        Msg start = Msg.of("setup.bag.different")
                .with("ping", "@test")
                .with("draft", "Franken")
                .with("first", 5)
                .with("next", 1);
        assertThat(Texts.getBean().render(start, SupportedLanguage.RU, null)).contains("5 компонентов", "1 компонент.");
        assertThat(Texts.getBean().render(start, SupportedLanguage.EN, null)).contains("5 items", "1 item.");
    }

    @Test
    void preservesTheEdictAndThePlayer() {
        Msg prompt = Msg.of("agenda.edict.prompt").with("actor", "Alice").with("edict", "Arbitrate");
        assertThat(Texts.getBean().render(prompt, SupportedLanguage.RU, null))
                .isEqualTo("Alice, используйте кнопки для исполнения указа _Arbitrate_:");
    }
}
