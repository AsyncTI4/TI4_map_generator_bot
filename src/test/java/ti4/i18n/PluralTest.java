package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.helpers.StringHelper;

class PluralTest {

    private static final List<String> TEST_BASENAMES = List.of("i18n/test/nouns");

    @Test
    void englishOrdinalMatchesStringHelper() {
        // common.ordinal prints {num} (a plain string) instead of ICU '#', so 1000+ stays ungrouped like
        // StringHelper.ordinal.
        for (int n = 0; n <= 1100; n++) {
            assertThat(Plural.ordinal(SupportedLanguage.EN, n)).as("n=%d", n).isEqualTo(StringHelper.ordinal(n));
        }
    }

    @Test
    void countRendersTheNounWithEnglishPluralRules() {
        Texts texts = new Texts(IcuMessageSources.create(TEST_BASENAMES));
        try (MockedStatic<Texts> mocked = mockStatic(Texts.class)) {
            mocked.when(Texts::getBean).thenReturn(texts);

            assertThat(Plural.count(SupportedLanguage.EN, 1, "nouns.card")).isEqualTo("1 card");
            assertThat(Plural.count(SupportedLanguage.EN, 2, "nouns.card")).isEqualTo("2 cards");
            assertThat(Plural.count(SupportedLanguage.EN, 0, "nouns.card")).isEqualTo("0 cards");

            // ICU '#' groups digits, so the noun pattern only matches StringHelper.pluralize below 1000:
            // 1000 renders as "1,000 cards". Counts that can reach 1000 need {count, number, ::group-off}.
            for (int n = 0; n < 1000; n++) {
                assertThat(Plural.count(SupportedLanguage.EN, n, "nouns.card"))
                        .as("n=%d", n)
                        .isEqualTo(StringHelper.pluralize(n, "card"));
            }
            assertThat(Plural.count(SupportedLanguage.EN, 1000, "nouns.card")).isEqualTo("1,000 cards");
        }
    }

    @Test
    void russianOrdinalKeepsItsNumberUngrouped() {
        assertThat(Plural.ordinal(SupportedLanguage.RU, 1)).isEqualTo("1-й");
        assertThat(Plural.ordinal(SupportedLanguage.RU, 22)).isEqualTo("22-й");
        assertThat(Plural.ordinal(SupportedLanguage.RU, 1000)).isEqualTo("1000-й");
    }

    @Test
    void pseudoLocaleUsesTheEnglishOrdinalRules() {
        // PSEUDO keeps English ordinal rules but, like every rendered PSEUDO text, comes back bracketed and padded.
        assertThat(Plural.ordinal(SupportedLanguage.PSEUDO, 13))
                .isEqualTo(PseudoLocalizer.decorate("13th"))
                .startsWith("[13th ");
    }
}
