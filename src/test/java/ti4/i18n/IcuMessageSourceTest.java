package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

class IcuMessageSourceTest {

    private static final IcuMessageSource SOURCE = IcuMessageSources.create(List.of("i18n/test/sample"));

    @Test
    void missingKeyReturnsTheKeyWithoutThrowing() {
        assertThatCode(() -> SOURCE.format("sample.missing", Map.of(), Locale.ENGLISH))
                .doesNotThrowAnyException();
        assertThat(SOURCE.format("sample.missing", Map.of(), Locale.ENGLISH)).isEqualTo("sample.missing");
        // A second miss is not logged again but still returns the key.
        assertThat(SOURCE.format("sample.missing", null, SupportedLanguage.RU.locale()))
                .isEqualTo("sample.missing");
        assertThat(SOURCE.hasKey("sample.missing")).isFalse();
        assertThat(SOURCE.patternFor("sample.missing", Locale.ENGLISH)).isNull();
    }

    @Test
    void doubledApostropheRendersOne() {
        assertThat(SOURCE.format("sample.apostrophe", Map.of(), Locale.ENGLISH)).isEqualTo("Dok 'N Pic's Salvage Yard");
    }

    @Test
    void quotedBracesRenderLiterally() {
        assertThat(SOURCE.format("sample.braces", Map.of("name", "X"), Locale.ENGLISH))
                .isEqualTo("Literal {braces} around X");
    }

    @Test
    void hasKeyFindsBaseKeys() {
        assertThat(SOURCE.hasKey("sample.count")).isTrue();
        assertThat(SOURCE.hasKey("sample.baseOnly")).isTrue();
    }

    @Test
    void supportedLanguageParsing() {
        assertThat(SupportedLanguage.fromTag(null)).isEqualTo(SupportedLanguage.EN);
        assertThat(SupportedLanguage.fromTag(" ")).isEqualTo(SupportedLanguage.EN);
        assertThat(SupportedLanguage.fromTag("xx")).isEqualTo(SupportedLanguage.EN);
        assertThat(SupportedLanguage.fromTag("RU")).isEqualTo(SupportedLanguage.RU);
        assertThat(SupportedLanguage.fromTag("en-xa")).isEqualTo(SupportedLanguage.PSEUDO);
        assertThat(SupportedLanguage.parse("xx")).isEmpty();
        assertThat(SupportedLanguage.playerSelectable()).containsExactly(SupportedLanguage.EN, SupportedLanguage.RU);
        assertThat(SupportedLanguage.PSEUDO.isEnglish()).isFalse();
        assertThat(SupportedLanguage.PSEUDO.locale().getLanguage()).isEqualTo("en");
        assertThat(SupportedLanguage.fromDiscordLocale(net.dv8tion.jda.api.interactions.DiscordLocale.RUSSIAN))
                .contains(SupportedLanguage.RU);
        assertThat(SupportedLanguage.fromDiscordLocale(net.dv8tion.jda.api.interactions.DiscordLocale.GERMAN))
                .isEmpty();
    }
}
