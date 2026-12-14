package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RussianActionCardEffectsTest {
    private static String ru(Msg message) {
        return Texts.getBean().render(message, SupportedLanguage.RU, null);
    }

    @Test
    void leavesCardNamesIntactInResolutionErrors() {
        Msg message = Msg.of("ac.effect.failed").with("card", "_Artifact Research_");
        assertThat(ru(message)).isEqualTo("Не удалось применить _Artifact Research_.");
        assertThat(Texts.getBean().render(message, SupportedLanguage.EN, null))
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
                .with("card", "_Hijacked Signal_");
        assertThat(ru(msg)).contains("Alice", "_Hijacked Signal_", "ваш жетон приказа в системе 101", "из системы 201");
    }
}
