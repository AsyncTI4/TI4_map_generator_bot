package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

class RussianPlayerTitleTest extends BaseTi4Test {
    @Test
    void titlesRetainTheirStoredIdentifiersAcrossLanguages() {
        Game game = new Game();
        game.setName("title-test");
        game.setLanguage("ru");
        assertThat(PlayerTitleHelper.titleLabel(game, "A Good Ally")).isEqualTo("Надёжный союзник");
        assertThat(PlayerTitleHelper.titleLabel(game, "Retired title")).isEqualTo("Retired title");
        game.setLanguage("en");
        assertThat(PlayerTitleHelper.titleLabel(game, "A Good Ally")).isEqualTo("A Good Ally");
    }

    @Test
    void rollCostsUseTheRussianResourceForms() {
        Msg cost = Msg.of("common.deorbitBarrage.payOtherRolledDice");
        assertThat(Texts.getBean().render(cost.with("count", 1), SupportedLanguage.RU, null))
                .contains("1 ресурс ");
        assertThat(Texts.getBean().render(cost.with("count", 3), SupportedLanguage.RU, null))
                .contains("3 ресурса ");
        assertThat(Texts.getBean().render(cost.with("count", 11), SupportedLanguage.RU, null))
                .contains("11 ресурсов ");
    }
}
