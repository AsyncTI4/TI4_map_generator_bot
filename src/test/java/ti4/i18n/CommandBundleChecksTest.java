package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Self-test for CommandBundleChecks against a deliberately broken test-only fixture. The fixture's commands_ru holds
 * neutral placeholder text, not a translation.
 */
class CommandBundleChecksTest {

    private static final Path TEST_RESOURCES = Path.of("src", "test", "resources");
    private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");

    @Test
    void eachKindOfBrokenTranslationIsReported() {
        List<String> problems = CommandBundleChecks.problems("i18n-test/limits/commands", TEST_RESOURCES);

        assertThat(problems)
                .containsExactlyInAnyOrder(
                        "commands_ru.properties: game.info.description is 101 characters, over Discord's 100",
                        "commands_ru.properties: game.infoo.description is not in the English commands bundle"
                                + " (stale or misspelled key)",
                        "commands_ru.properties: game.name is not localizable; only descriptions and choice names"
                                + " are translated");
    }

    @Test
    void theProductionCommandBundlesHaveNoProblems() {
        assertThat(CommandBundleChecks.problems(CommandLocalization.BASENAME, MAIN_RESOURCES))
                .isEmpty();
    }

    @Test
    void aMissingBaseFileIsReported() {
        assertThat(CommandBundleChecks.problems("i18n-test/limits/absent", TEST_RESOURCES))
                .singleElement()
                .asString()
                .startsWith("missing base file");
    }
}
