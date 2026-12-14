package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.helpers.ButtonHelper;
import ti4.testUtils.BaseTi4Test;

class RussianActivationTest extends BaseTi4Test {
    @Test
    void showsTheNumberOfCommoditiesBeingConverted() {
        Msg convert = Msg.of("common.gameplay.convert.button");
        assertThat(Texts.getBean().render(convert.with("count", 1), SupportedLanguage.RU, null))
                .isEqualTo("Обменять 1 ед. продукции на товар");
        assertThat(Texts.getBean().render(convert.with("count", 2), SupportedLanguage.RU, null))
                .isEqualTo("Обменять 2 ед. продукции на товары");
    }

    @Test
    void usesThePlayersGameForButtonsWithoutChangingIds() {
        Game game = new Game();
        game.setName("ru-activation-test");
        var player = game.addPlayer("101", "Alice");
        game.setLanguage("ru");
        var draw = ButtonHelper.getScavengerExosButtons(player).getFirst();
        assertThat(draw.getCustomId()).isEqualTo("draw_1_ACDelete");
        assertThat(draw.getLabel()).isEqualTo("Взять 1 карту действия");
        assertThat(ButtonHelper.getBalanceButtons(player).getFirst().getLabel()).isEqualTo("Получить 1 звезду");
        game.setLanguage("en");
        assertThat(ButtonHelper.getScavengerExosButtons(player).getFirst().getLabel())
                .isEqualTo("Draw 1 Action Card");
    }

    @Test
    void retainsTheUnitNameAndPaymentInTheActivationWarning() {
        Msg warning = Msg.of("tactical.reaction.influenceWarning")
                .with("unit", "Artemiris")
                .with("amount", 4);
        assertThat(Texts.getBean().render(warning, SupportedLanguage.RU, null)).contains("Artemiris", "4 ед. влияния");
        assertThat(Texts.getBean().render(warning, SupportedLanguage.EN, null))
                .isEqualTo("Warning: you would have to pay 4 influence to activate this system due to Artemiris.");
    }

    @Test
    void inflectsTheNumberOfPlanetsToExhaust() {
        for (int count : new int[] {1, 2, 5, 21}) {
            Msg prompt = Msg.of("status.phaseEffects.revolution")
                    .with("player", "Alice")
                    .with("count", count);
            String planets = switch (count) {
                case 1, 21 -> "планету";
                case 2 -> "планеты";
                default -> "планет";
            };
            assertThat(Texts.getBean().render(prompt, SupportedLanguage.RU, null))
                    .contains("Истощите " + count + " " + planets + " (");
        }
    }
}
