package ti4.i18n;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/**
 * Prints, per base bundle and per translatable language, the share of keys whose localized value exists and differs
 * from English. Informational only: it never fails.
 */
class TranslationCoverageReport {

    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");

    @Test
    void printCoverage() throws IOException {
        BundleChecks.Result result =
                BundleChecks.check(MAIN_RESOURCES, "i18n", IcuMessageSources.BASENAMES, "i18n/messages");
        IcuMessageSource source = IcuMessageSources.create();

        StringBuilder report = new StringBuilder("Translation coverage\n");
        for (SupportedLanguage language : SupportedLanguage.values()) {
            if (language.isEnglish() || language == SupportedLanguage.PSEUDO) {
                continue;
            }
            int totalKeys = 0;
            int totalTranslated = 0;
            for (BundleChecks.BundleFile base : result.baseFiles().values()) {
                int keys = base.entries().size();
                int translated = 0;
                for (String key : base.entries().keySet()) {
                    String pattern = source.patternFor(key, language.locale());
                    if (pattern != null && !pattern.equals(base.entries().get(key))) {
                        translated++;
                    }
                }
                totalKeys += keys;
                totalTranslated += translated;
                report.append(String.format(
                        Locale.ROOT,
                        "  %-6s %-26s %4d/%-4d %s%n",
                        language.tag(),
                        base.basename(),
                        translated,
                        keys,
                        percent(translated, keys)));
            }
            report.append(String.format(
                    Locale.ROOT,
                    "  %-6s %-26s %4d/%-4d %s%n",
                    language.tag(),
                    "TOTAL",
                    totalTranslated,
                    totalKeys,
                    percent(totalTranslated, totalKeys)));
        }
        System.out.print(report);
    }

    private static String percent(int part, int whole) {
        return whole == 0 ? "n/a" : String.format(Locale.ROOT, "%.1f%%", 100.0 * part / whole);
    }
}
