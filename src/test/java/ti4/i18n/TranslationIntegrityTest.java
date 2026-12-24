package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Finds translations that no longer match the English bundles. It runs only with -Plocalization-tests: developers
 * change English text without editing translated files, so this must not fail their build.
 */
class TranslationIntegrityTest {

    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");

    @Test
    void translationsMatchTheEnglishBundles() throws IOException {
        BundleChecks.Result result =
                BundleChecks.check(MAIN_RESOURCES, "i18n", IcuMessageSources.BASENAMES, "i18n/messages");

        assertThat(result.translationProblems()).isEmpty();
    }
}
