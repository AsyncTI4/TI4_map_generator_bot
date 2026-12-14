package ti4.discord.interactions.commands;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.localization.LocalizationFunction;
import net.dv8tion.jda.api.requests.restaction.CommandListUpdateAction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ti4.discord.GuildCommandRegistration;
import ti4.discord.GuildCommandRegistration.CommandSource;
import ti4.i18n.CommandBundleChecks;
import ti4.i18n.CommandLocalization;

/**
 * Discord's per-command limits are enforced by JDA client-side, while the command is being built. On 2026-09-20 a
 * 26th /bothelper subcommand threw inside JdaService.startBot, which aborted registration and emptied the whitelist,
 * so the bot left every server it was in. GuildCommandRegistration now skips only the broken command with a critical
 * alert and keeps the guild, but that command still disappears from Discord, so the limits are checked here and the
 * build fails first.
 */
class SlashCommandLimitsTest {

    // Subcommands, subcommand groups and top-level options all draw from the same 25 slots on a command.
    private static final int DISCORD_OPTION_SLOTS = 25;

    private static final int DISCORD_COMMANDS_PER_APP = 100;

    // Combined name, description and value characters of one command, its options and its choices.
    private static final int DISCORD_COMMAND_CHARACTER_BUDGET = 8000;

    // Test-only bundle with "RU PLACEHOLDER" text, so the localized paths run before a real translation exists.
    private static final String TEST_BUNDLE = "i18n-test/commands";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static List<ParentCommand> commands;

    @BeforeAll
    static void buildCommandsWithoutSpring() {
        commands = CommandTreeFixture.slashCommands();
    }

    @Test
    void noParentCommandExceedsDiscordsOptionSlots() {
        List<String> overflowing = new ArrayList<>();
        for (ParentCommand command : commands) {
            int used = slotsUsedBy(command);
            if (used > DISCORD_OPTION_SLOTS) {
                overflowing.add("/" + command.getName() + " uses " + used);
            }
        }

        assertTrue(
                overflowing.isEmpty(),
                () -> "Over Discord's " + DISCORD_OPTION_SLOTS + " slots per command: " + overflowing
                        + ". Put the new subcommand under a different parent rather than freeing a slot.");
    }

    /**
     * Builds every command the way startup does, so JDA's own validation runs. Catches the subcommand cap plus the
     * other limits JDA checks, such as name and description lengths.
     */
    @Test
    void everyCommandBuildsTheWayStartupBuildsIt() {
        CommandListUpdateAction update = mock(CommandListUpdateAction.class);
        for (ParentCommand command : commands) {
            assertDoesNotThrow(() -> command.register(update), () -> "/" + command.getName() + " failed to build");
        }

        assertEveryCommandBuildsCleanly(null, "no localization");
        assertEveryCommandBuildsCleanly(productionLocalization(), "the real translation bundles");
        assertEveryCommandBuildsCleanly(CommandBundleChecks.localization(TEST_BUNDLE), TEST_BUNDLE);
    }

    /**
     * Discord counts, per field, the longest of the English text and every localization of it (not their sum). A
     * command over the budget is rejected server-side, which fails the whole guild update.
     */
    @Test
    void commandPayloadStaysUnderDiscordsBudget() {
        Map<String, Integer> english = assertUnderBudget(null, "no localization");
        assertUnderBudget(productionLocalization(), "the real translation bundles");
        Map<String, Integer> withTestBundle =
                assertUnderBudget(CommandBundleChecks.localization(TEST_BUNDLE), TEST_BUNDLE);

        // Compared with the unlocalized build, not the real bundles, so a real translation that lengthens /help
        // more than the placeholders do cannot fail this check.
        assertTrue(
                withTestBundle.get("/help") > english.get("/help"),
                "The test bundle should lengthen /help, so the longest-localization path is exercised");
    }

    /**
     * Translation files under src/main/resources are checked the way Discord and CommandLocalization treat them. None
     * exist yet; once a commands_<lang>.properties lands it is validated here with no code change.
     */
    @Test
    void translatedCommandBundlesAreValid() {
        List<String> problems =
                CommandBundleChecks.problems(CommandLocalization.BASENAME, Path.of("src", "main", "resources"));

        assertTrue(problems.isEmpty(), () -> "Slash-command translation problems: " + problems);
    }

    @Test
    void theBotStaysUnderDiscordsCommandsPerAppLimit() {
        assertTrue(
                commands.size() <= DISCORD_COMMANDS_PER_APP,
                () -> "The bot registers " + commands.size() + " slash commands, over Discord's limit of "
                        + DISCORD_COMMANDS_PER_APP + ".");
    }

    private static void assertEveryCommandBuildsCleanly(@Nullable LocalizationFunction localization, String with) {
        List<CommandSource> sources = GuildCommandRegistration.productionSources();
        List<String> alerts = new ArrayList<>();

        List<CommandData> built = GuildCommandRegistration.build(
                sources, localization, (message, error) -> alerts.add(message + ": " + error));

        assertTrue(alerts.isEmpty(), () -> "Building with " + with + " raised alerts: " + alerts);
        assertEquals(
                sources.stream().map(CommandSource::label).toList(),
                built.stream().map(SlashCommandLimitsTest::labelOf).toList(),
                () -> "A command was skipped or reordered when building with " + with);
    }

    private static Map<String, Integer> assertUnderBudget(@Nullable LocalizationFunction localization, String with) {
        List<CommandData> built = GuildCommandRegistration.build(
                GuildCommandRegistration.productionSources(), localization, (message, error) -> {
                    throw new AssertionError(message, error);
                });
        Map<String, Integer> sizes = new LinkedHashMap<>();
        for (CommandData data : built) {
            if (data.getType() == Command.Type.SLASH) {
                sizes.put("/" + data.getName(), payloadCharacters(data));
            }
        }

        List<Map.Entry<String, Integer>> largestFirst = sizes.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
                .toList();
        System.out.println("Largest slash commands with " + with + ": "
                + largestFirst.subList(0, Math.min(3, largestFirst.size())));
        List<String> over = largestFirst.stream()
                .filter(entry -> entry.getValue() > DISCORD_COMMAND_CHARACTER_BUDGET)
                .map(entry -> entry.getKey() + " uses " + entry.getValue())
                .toList();
        assertTrue(
                over.isEmpty(),
                () -> "Over Discord's " + DISCORD_COMMAND_CHARACTER_BUDGET + "-character command budget with " + with
                        + ": " + over + ". Shorten descriptions or choices, or split the command.");
        return sizes;
    }

    private static int payloadCharacters(CommandData data) {
        try {
            return charactersIn(MAPPER.readTree(data.toData().toJson()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Choice values may be numbers; they count as their string form.
    private static int charactersIn(JsonNode node) {
        int total = longestOf(node, "name") + longestOf(node, "description");
        if (node.has("value")) {
            total += node.get("value").asText().length();
        }
        for (JsonNode option : node.path("options")) {
            total += charactersIn(option);
        }
        for (JsonNode choice : node.path("choices")) {
            total += charactersIn(choice);
        }
        return total;
    }

    private static int longestOf(JsonNode node, String field) {
        int longest = node.path(field).asText("").length();
        for (JsonNode localized : node.path(field + "_localizations")) {
            longest = Math.max(longest, localized.asText().length());
        }
        return longest;
    }

    @Nullable
    private static LocalizationFunction productionLocalization() {
        CommandLocalization localization = CommandBundleChecks.localization(CommandLocalization.BASENAME);
        return localization.isEmpty() ? null : localization;
    }

    private static String labelOf(CommandData data) {
        return data.getType() == Command.Type.SLASH ? "/" + data.getName() : "context:" + data.getName();
    }

    private static int slotsUsedBy(ParentCommand command) {
        return command.getSubcommands().size()
                + command.getSubcommandGroups().size()
                + command.getOptions().size();
    }
}
