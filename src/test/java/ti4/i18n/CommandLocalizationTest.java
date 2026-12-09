package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.localization.LocalizationFunction;
import net.dv8tion.jda.api.interactions.commands.localization.ResourceBundleLocalizationFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.GuildCommandRegistration;
import ti4.discord.GuildCommandRegistration.CommandSource;
import ti4.discord.interactions.commands.CommandTreeFixture;
import ti4.logging.BotLogger;

/**
 * Slash-command localization must not change what is sent to Discord until a translated bundle exists, and once one
 * exists it may only add description and choice-name localizations. Test bundles live under i18n-test/ (outside the
 * production i18n/ basename) and hold neutral placeholder text only.
 */
class CommandLocalizationTest {

    private static final ClassLoader LOADER = CommandLocalizationTest.class.getClassLoader();
    private static final String TEST_BASENAME = "i18n-test/commands";
    private static final String EMPTY_BASENAME = "i18n-test/empty/commands";
    private static final String MALFORMED_BASENAME = "i18n-test/malformed/commands";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private LanguageAllowlist allowlist;

    @BeforeAll
    static void buildCommandsWithoutSpring() {
        CommandTreeFixture.slashCommands();
        CommandTreeFixture.contextCommands();
    }

    @BeforeEach
    void captureAllowlist() {
        allowlist = LanguageAllowlist.capture();
    }

    @AfterEach
    void restoreAllowlist() {
        allowlist.restore();
    }

    @Test
    void russianCardCommandDescriptionsRequireAnAllowlistedGuild() {
        allowlist.clear();
        assertThat(CommandLocalization.forGuild("any")).isNull();

        allowlist.set("*");
        LocalizationFunction localization = CommandLocalization.forGuild("any");
        assertThat(localization).isNotNull();
        assertThat(localization.apply("ac.description")).containsOnlyKeys(DiscordLocale.RUSSIAN);
        assertThat(localization.apply("pn.send.options.promissory_note_id.description"))
                .containsOnlyKeys(DiscordLocale.RUSSIAN);
        assertThat(localization.apply("so.score.description")).containsOnlyKeys(DiscordLocale.RUSSIAN);
        assertThat(localization.apply("ac.name")).isEmpty();
    }

    @Test
    void everyCommandIsByteIdenticalWithLocalizationDisabled() {
        allowlist.clear();
        List<CommandSource> sources = GuildCommandRegistration.productionSources();

        List<CommandData> built =
                GuildCommandRegistration.build(sources, CommandLocalization.forGuild("any"), failOnAlert());

        assertEachIdenticalToPlainBuild(sources, built);
    }

    @Test
    void aBundleThatExistsButIsEmptyAddsNothing() {
        CommandLocalization empty = CommandLocalization.load(EMPTY_BASENAME, LOADER);
        assertThat(empty.isEmpty()).isFalse();
        assertThat(empty.locales()).containsExactly(DiscordLocale.RUSSIAN);
        List<CommandSource> sources = GuildCommandRegistration.productionSources();

        List<CommandData> built = GuildCommandRegistration.build(sources, empty, failOnAlert());

        assertEachIdenticalToPlainBuild(sources, built);
    }

    @Test
    void aTranslatedBundleOnlyAddsDescriptionAndChoiceLocalizations() throws IOException {
        try (MockedStatic<BotLogger> logger = mockStatic(BotLogger.class)) {
            CommandLocalization localization = CommandLocalization.load(TEST_BASENAME, LOADER);
            List<CommandSource> sources = GuildCommandRegistration.productionSources();

            List<CommandData> built = GuildCommandRegistration.build(sources, localization, failOnAlert());

            assertThat(built).hasSameSizeAs(sources);
            List<String> found = new ArrayList<>();
            for (int i = 0; i < sources.size(); i++) {
                JsonNode plain =
                        MAPPER.readTree(sources.get(i).builder().get().toData().toJson());
                JsonNode localized = MAPPER.readTree(built.get(i).toData().toJson());
                collectLocalizations(localized, "", found);
                assertThat(stripLocalizations(localized))
                        .as(sources.get(i).label())
                        .isEqualTo(stripLocalizations(plain));
            }

            // help.name, the blank help.fowplus value and the 101-character help.fow value are all dropped.
            assertThat(found)
                    .containsExactlyInAnyOrder(
                            "/help description_localizations ru=RU PLACEHOLDER help",
                            "/help/how_to_move_units description_localizations ru=RU PLACEHOLDER subcommand",
                            "/help/how_to_move_units/examples_only description_localizations ru=RU PLACEHOLDER option",
                            "/custom/customization/bot_all_reacts/ON name_localizations ru=RU PLACEHOLDER choice");

            // Building every command again (as for a second guild) does not repeat the overlong warning.
            GuildCommandRegistration.build(sources, localization, failOnAlert());
            logger.verify(() -> BotLogger.warning(anyString()), times(1));
        }
    }

    @Test
    void onlyDescriptionAndChoiceNameKeysAreLocalizable() {
        assertThat(CommandLocalization.isLocalizable("help.description")).isTrue();
        assertThat(CommandLocalization.isLocalizable("help.fow.options.x.description"))
                .isTrue();
        assertThat(CommandLocalization.isLocalizable("a.b.options.c.choices.on.name"))
                .isTrue();
        assertThat(CommandLocalization.isLocalizable("help.name")).isFalse();
        assertThat(CommandLocalization.isLocalizable("help.fow.options.x.name")).isFalse();
        assertThat(CommandLocalization.isLocalizable("Show Player Info.name")).isFalse();

        CommandLocalization localization = CommandLocalization.load(TEST_BASENAME, LOADER);
        assertThat(localization.apply("help.name")).isEmpty();
        assertThat(localization.apply("help.description"))
                .containsExactly(Map.entry(DiscordLocale.RUSSIAN, "RU PLACEHOLDER help"));
        assertThat(localization.apply("ac.description")).isEmpty();
    }

    /**
     * A key omitted from a partial bundle still resolves through JDA's English base bundle.
     * CommandLocalization omits the Russian locale for such keys.
     */
    @Test
    void jdasBundleFunctionWouldSendEnglishAsRussian() {
        LocalizationFunction jda = ResourceBundleLocalizationFunction.fromBundles(
                        CommandLocalization.BASENAME, DiscordLocale.RUSSIAN)
                .build();

        assertThat(jda.apply("help.description")).containsEntry(DiscordLocale.RUSSIAN, "Help");
        assertThat(CommandLocalization.load(CommandLocalization.BASENAME, LOADER)
                        .apply("help.description"))
                .isEmpty();
    }

    @Test
    void aMalformedBundleIsSkippedWithAnAlert() {
        try (MockedStatic<BotLogger> logger = mockStatic(BotLogger.class)) {
            assertThatCode(() -> CommandLocalization.load(MALFORMED_BASENAME, LOADER))
                    .doesNotThrowAnyException();
            assertThat(CommandLocalization.load(MALFORMED_BASENAME, LOADER).isEmpty())
                    .isTrue();
            logger.verify(() -> BotLogger.critical(anyString(), any(Throwable.class)), times(2));
        }
    }

    private static void assertEachIdenticalToPlainBuild(List<CommandSource> sources, List<CommandData> built) {
        assertThat(built).hasSameSizeAs(sources);
        for (int i = 0; i < sources.size(); i++) {
            assertThat(new String(built.get(i).toData().toJson()))
                    .as(sources.get(i).label())
                    .isEqualTo(
                            new String(sources.get(i).builder().get().toData().toJson()));
        }
    }

    private static GuildCommandRegistration.AlertSink failOnAlert() {
        return (message, error) -> {
            throw new AssertionError("Unexpected registration alert: " + message, error);
        };
    }

    private static void collectLocalizations(JsonNode node, String path, List<String> found) {
        if (node instanceof ArrayNode array) {
            array.forEach(child -> collectLocalizations(child, path, found));
            return;
        }
        if (!(node instanceof ObjectNode object)) {
            return;
        }
        String here = path + "/" + object.path("name").asText();
        for (String field : List.of("name_localizations", "description_localizations")) {
            object.path(field)
                    .properties()
                    .forEach(entry -> found.add(here + " " + field + " " + entry.getKey() + "="
                            + entry.getValue().asText()));
        }
        object.properties().forEach(entry -> {
            if (!entry.getKey().endsWith("_localizations")) {
                collectLocalizations(entry.getValue(), here, found);
            }
        });
    }

    private static JsonNode stripLocalizations(JsonNode node) {
        JsonNode copy = node.deepCopy();
        strip(copy);
        return copy;
    }

    private static void strip(JsonNode node) {
        if (node instanceof ObjectNode object) {
            object.remove(List.of("name_localizations", "description_localizations"));
        }
        node.forEach(CommandLocalizationTest::strip);
    }
}
