package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * ICU MessageFormat is not thread-safe. IcuMessageSource caches one compiled format per language and key and formats
 * on a clone each call; this test hammers it from many threads and compares with single-threaded output.
 *
 * <p>The _ru test bundle holds neutral ONE/FEW/MANY/OTHER placeholders, not a translation: it only shows which CLDR
 * plural category ICU picked.
 */
class IcuFormatConcurrencyTest {

    private static final List<String> TEST_BASENAMES = List.of("i18n/test/sample");
    private static final Locale RU = SupportedLanguage.RU.locale();
    private static final List<Locale> LOCALES = List.of(Locale.ENGLISH, RU);
    private static final double[] DECIMALS = {0, 0.5, 1, 2.25, 1234.5, 1_000_000.125, -3.75};
    private static final int THREADS = 16;
    private static final int RENDERS_PER_THREAD = 2000;

    private record Render(String key, Locale locale, Map<String, Object> args) {}

    @Test
    void concurrentRendersMatchSingleThreadedOutput() throws Exception {
        IcuMessageSource source = IcuMessageSources.create(TEST_BASENAMES);

        List<Render> renders = new ArrayList<>();
        for (Locale locale : LOCALES) {
            for (int n = 0; n <= 120; n++) {
                renders.add(new Render("sample.count", locale, Map.of("n", n)));
                renders.add(new Render("sample.baseOnly", locale, Map.of("n", n)));
            }
            for (double d : DECIMALS) {
                renders.add(new Render("sample.decimal", locale, Map.of("d", d)));
            }
        }
        // Expected values come from a fresh source so the shared one starts with an empty cache under contention.
        IcuMessageSource reference = IcuMessageSources.create(TEST_BASENAMES);
        List<String> expected = renders.stream()
                .map(r -> reference.format(r.key(), r.args(), r.locale()))
                .toList();

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<List<String>>> futures = new ArrayList<>();
            for (int t = 0; t < THREADS; t++) {
                long seed = 1000L + t;
                futures.add(pool.submit(() -> {
                    Random random = new Random(seed);
                    List<String> mismatches = new ArrayList<>();
                    for (int i = 0; i < RENDERS_PER_THREAD; i++) {
                        int index = random.nextInt(renders.size());
                        Render render = renders.get(index);
                        String actual = source.format(render.key(), render.args(), render.locale());
                        if (!actual.equals(expected.get(index))) {
                            mismatches.add(render + " -> " + actual + " (expected " + expected.get(index) + ")");
                        }
                    }
                    return mismatches;
                }));
            }
            List<String> mismatches = new ArrayList<>();
            for (Future<List<String>> future : futures) {
                mismatches.addAll(future.get(2, TimeUnit.MINUTES));
            }
            assertThat(mismatches).isEmpty();
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void localePluralRulesPickTheRightCategory() {
        IcuMessageSource source = IcuMessageSources.create(TEST_BASENAMES);

        assertThat(source.format("sample.count", Map.of("n", 2), RU)).isEqualTo("FEW 2");
        assertThat(source.format("sample.count", Map.of("n", 5), RU)).isEqualTo("MANY 5");
        assertThat(source.format("sample.count", Map.of("n", 21), RU)).isEqualTo("ONE 21");
        assertThat(source.format("sample.count", Map.of("n", 1), Locale.ENGLISH))
                .isEqualTo("1 item");
        assertThat(source.format("sample.count", Map.of("n", 21), Locale.ENGLISH))
                .isEqualTo("21 items");
    }

    @Test
    void untranslatedKeyFallsBackWithEnglishPluralRules() {
        IcuMessageSource source = IcuMessageSources.create(TEST_BASENAMES);

        // Russian rules would pick "one" for 21 and print "21 item"; the English fallback must say "21 items".
        assertThat(source.format("sample.baseOnly", Map.of("n", 21), RU)).isEqualTo("21 items");
        assertThat(source.patternFor("sample.baseOnly", RU)).isEqualTo("{n, plural, one{# item} other{# items}}");
        assertThat(source.patternFor("sample.count", RU)).startsWith("{n, plural, one{ONE #}");
    }

    @Test
    void pseudoUsesTheEnglishBaseWithEnglishPluralRules() {
        IcuMessageSource source = IcuMessageSources.create(TEST_BASENAMES);
        Texts texts = new Texts(source);

        // PSEUDO accents the English base pattern; the plural category still follows English (21 is "other").
        assertThat(texts.format("sample.count", Map.of("n", 3), SupportedLanguage.EN))
                .isEqualTo("3 items");
        assertThat(texts.format("sample.count", Map.of("n", 3), SupportedLanguage.PSEUDO))
                .isEqualTo("3 ítéms");
        assertThat(texts.format("sample.count", Map.of("n", 21), SupportedLanguage.PSEUDO))
                .isEqualTo("21 ítéms");
    }
}
