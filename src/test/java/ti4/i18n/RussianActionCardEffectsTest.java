package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RussianActionCardEffectsTest {
    private static String ru(Msg message) {
        return Texts.getBean().build(message, SupportedLanguage.RU);
    }

    @Test
    void resolutionErrorsNameTheCardInTheReadersLanguage() {
        Msg message = Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "artifact_research"));
        assertThat(ru(message)).isEqualTo("Не удалось применить карту _«Исследование Артефактов»_.");
        assertThat(Texts.getBean().build(message, SupportedLanguage.EN))
                .isEqualTo("Could not resolve _Artifact Research_.");
    }

    @Test
    void hiddenProtectionDoesNotNameTheAbility() {
        assertThat(ru(Msg.of("ac.steal.hiddenProtection").with("player", "Alice")))
                .contains("Alice")
                .doesNotContain("Astromantic Cloak");
        assertThat(ru(Msg.of("ac.steal.steelProtection").with("player", "Alice")))
                .contains("Alice", "_Astromantic Cloak (Steel)_");
    }

    @ParameterizedTest
    @CsvSource({
        "1,Получить 1 товар",
        "2,Получить 2 товара",
        "5,Получить 5 товаров",
        "11,Получить 11 товаров",
        "21,Получить 21 товар"
    })
    void gainButtonUsesRussianPluralForms(int count, String expected) {
        assertThat(ru(Msg.of("ac.effect.gain.button").with("count", count))).isEqualTo(expected);
    }

    @Test
    void keepsTheAffectedPlayersPerspectiveForTokenSwaps() {
        Msg msg = Msg.of("ac.effect.affected")
                .with("player", "Alice")
                .with("origin", "101")
                .with("destination", "201")
                .with("card", "Hijacked Signal");
        assertThat(ru(msg))
                .contains("Alice", "_«Hijacked Signal»_", "ваш жетон приказа в системе 101", "из системы 201");
    }
}
