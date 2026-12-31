package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Finds translations that no longer match the English bundles. It runs only with -Plocalization-tests: developers
 * change English text without editing translated files, so this must not fail their build.
 */
class TranslationIntegrityTest {

    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");
    private static final Pattern LINKED_HOST = Pattern.compile("https?://([^/\\s>)]+)");

    @Test
    void translationsMatchTheEnglishBundles() throws IOException {
        BundleChecks.Result result =
                BundleChecks.check(MAIN_RESOURCES, "i18n", IcuMessageSources.BASENAMES, "i18n/messages");

        assertThat(result.translationProblems()).isEmpty();
    }

    @Test
    void translationsLinkOnlySitesThatAreNotEnglishOnly() throws IOException {
        // Players who read a translation get no use from an English-only site, so its link and the text around it are
        // left out. Discord and our own site are fine; add a host here only if it serves every translated language.
        try (Stream<Path> files = Files.walk(MAIN_RESOURCES.resolve("i18n"))) {
            assertThat(files.filter(file -> file.getFileName().toString().matches(".+_[a-z]{2}\\.properties")))
                    .isNotEmpty()
                    .allSatisfy(file -> assertThat(linkedHosts(file)).isSubsetOf("discord.com", "asyncti4.com"));
        }
    }

    private static List<String> linkedHosts(Path file) throws IOException {
        return LINKED_HOST
                .matcher(Files.readString(file))
                .results()
                .map(match -> match.group(1))
                .toList();
    }
}
