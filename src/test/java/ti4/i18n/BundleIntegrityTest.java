package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Every bundle the message source loads must be well formed: see {@link BundleChecks} for the full list of rules
 * (base file per basename, no _en files, no empty values, parsable ICU patterns, one area per key, locale files that
 * match their base, complete plural keywords, '' for literal apostrophes, no leading whitespace lost on load).
 */
class BundleIntegrityTest {

    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");
    private static final Path BROKEN_FIXTURES = Path.of("src", "test", "resources", "i18n", "fixtures", "broken");

    @Test
    void englishBundlesHaveNoProblems() throws IOException {
        BundleChecks.Result result =
                BundleChecks.check(MAIN_RESOURCES, "i18n", IcuMessageSources.BASENAMES, "i18n/messages");

        result.translationProblems().forEach(problem -> System.out.println("Translation to update: " + problem));
        assertThat(result.englishProblems()).isEmpty();
        assertThat(result.baseFiles().keySet()).containsExactlyInAnyOrderElementsOf(IcuMessageSources.BASENAMES);
    }

    @Test
    void imageBundleUsesImagePrefix() {
        // The image bundle's area is the file stem, so its keys must start with "image.".
        assertThat(IcuMessageSources.BASENAMES).contains("i18n/image");
    }

    @Test
    void selfTestReportsEveryBrokenFixture() throws IOException {
        // "absent" has no file on purpose; "stray.properties" belongs to no basename on purpose.
        BundleChecks.Result result = BundleChecks.check(BROKEN_FIXTURES, "", List.of("alpha", "beta", "absent"), "");
        List<String> problems = result.problems();
        problems.forEach(System.out::println);

        assertThat(problems)
                .anySatisfy(p -> assertThat(p).contains("absent").contains("no base"))
                .anySatisfy(p -> assertThat(p).contains("stray.properties").contains("matches no basename"))
                .anySatisfy(p -> assertThat(p).contains("alpha_en").contains("_en file"))
                .anySatisfy(p -> assertThat(p).contains("alpha.empty").contains("empty value"))
                .anySatisfy(p -> assertThat(p).contains("alpha.unparseable").contains("does not parse"))
                .anySatisfy(p -> assertThat(p).contains("alpha.shared").contains("more than one base file"))
                .anySatisfy(p -> assertThat(p).contains("beta.wrongArea").contains("must start with 'alpha.'"))
                .anySatisfy(p -> assertThat(p).contains("alpha.apostrophe").contains("lone apostrophe"))
                .anySatisfy(p -> assertThat(p).contains("alpha.lead").contains("leading whitespace"))
                .anySatisfy(p -> assertThat(p)
                        .contains("alpha_ru")
                        .contains("alpha.count")
                        .contains("few")
                        .contains("many"))
                .anySatisfy(p -> assertThat(p)
                        .contains("alpha_ru")
                        .contains("alpha.args")
                        .contains("argument names"))
                .anySatisfy(p -> assertThat(p)
                        .contains("alpha_ru")
                        .contains("alpha.extra")
                        .contains("missing from the base"));

        // Well-formed entries in the fixtures must not be reported.
        assertThat(problems).noneSatisfy(p -> assertThat(p).contains("alpha.ok:"));
        assertThat(problems).noneSatisfy(p -> assertThat(p).contains("beta.ok"));
    }
}
