package ti4.i18n;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Supplier;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import ti4.discord.interactions.commands.CommandTreeFixture;
import ti4.discord.interactions.commands.ParentCommand;
import ti4.discord.interactions.context.ContextCommand;

/** The English commands.properties catalogue, shared by CommandsBundleDumper and CommandsBundleDriftTest. */
final class CommandsBundleCatalogue {

    static final Path BUNDLE = Path.of("src/main/resources/i18n/commands.properties");

    static final String REGENERATE_COMMAND =
            "mvn -q -B test -Dtest=CommandsBundleDumper -Dcommands.bundle.write=true -Dsurefire.failIfNoSpecifiedTests=false";

    private CommandsBundleCatalogue() {}

    /** Every slash and context command, admin, developer, bothelper and testbed included. */
    static List<Supplier<CommandData>> commandBuilders() {
        List<Supplier<CommandData>> builders = new ArrayList<>();
        for (ParentCommand command : CommandTreeFixture.slashCommands()) {
            builders.add(command::buildCommandData);
        }
        for (ContextCommand command : CommandTreeFixture.contextCommands()) {
            builders.add(command::buildCommandData);
        }
        return builders;
    }

    /**
     * The catalogue entries. Each command is built twice, once to read its JSON and once with a recording
     * LocalizationFunction, and every emitted key must be one JDA actually requests, so a JDA upgrade that changes the
     * key scheme fails here instead of silently orphaning translations.
     */
    static SortedMap<String, String> entries() {
        SortedMap<String, String> all = new TreeMap<>();
        Set<String> notRequested = new TreeSet<>();
        for (Supplier<CommandData> builder : commandBuilders()) {
            SortedMap<String, String> entries = CommandKeys.localizableEntries(builder.get());
            Set<String> requested = CommandKeys.keysJdaRequests(builder.get());
            for (String key : entries.keySet()) {
                if (!requested.contains(key)) {
                    notRequested.add(key);
                }
            }
            all.putAll(entries);
        }
        if (!notRequested.isEmpty()) {
            throw new IllegalStateException(
                    "JDA never asks for these keys, so its localization key scheme has changed: " + notRequested);
        }
        return all;
    }

    static String render() {
        return CommandKeys.render(entries());
    }
}
