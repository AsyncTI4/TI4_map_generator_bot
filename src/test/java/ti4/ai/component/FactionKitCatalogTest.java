package ti4.ai.component;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import ti4.ai.AiSettings;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// The kits name leaders, technologies, breakthroughs and button ids as plain strings. A misspelt one would never fail
// at runtime, the seat would just quietly ignore that component, so the whole catalogue is checked here.
class FactionKitCatalogTest extends BaseTi4Test {

    private static final String MENU = "componentActionRes_";
    private static final String TWILIGHTS_FALL = "tf";
    private static final String AGENT = "exhaustAgent_";

    @Test
    void everyButtonIdExistsInTheBot() throws IOException {
        String source = botSourceOutsideTheAi();
        List<String> unknown = FactionKits.windowPrefixes().stream()
                .filter(prefix -> !knownIn(source, prefix))
                .toList();

        assertThat(unknown).isEmpty();
    }

    @Test
    void everyComponentActionNamesARealComponent() {
        for (ComponentAbility ability : FactionKits.abilities()) {
            String button = ability.menuButton();
            if (button.startsWith(MENU + "leader_")) {
                assertThat(Mapper.getLeader(StringUtils.removeStart(button, MENU + "leader_")))
                        .as(button)
                        .isNotNull();
            } else if (button.startsWith(MENU + "exhaustBT_")) {
                assertThat(Mapper.getBreakthrough(StringUtils.removeStart(button, MENU + "exhaustBT_")))
                        .as(button)
                        .isNotNull();
            } else if (button.startsWith("exhaustTech_")) {
                assertThat(Mapper.getTech(StringUtils.removeStart(button, "exhaustTech_")))
                        .as(button)
                        .isNotNull();
            } else {
                assertThat(button).startsWith(MENU + "ability_");
            }
        }
    }

    // The Obsidian cannot be chosen: the Firmament becomes it during the game.
    @Test
    void everyOfficialFactionCanBeSeated() {
        List<String> missing = Mapper.getFactionsValues().stream()
                .filter(faction -> faction.getSource().isOfficial())
                .map(faction -> faction.getAlias())
                .filter(faction -> !List.of("obsidian", "neutral", "lazax").contains(faction))
                .filter(faction -> !faction.endsWith(TWILIGHTS_FALL))
                .filter(faction -> !AiSettings.isSupportedFaction(faction))
                .toList();

        assertThat(missing).isEmpty();
    }

    private static boolean knownIn(String source, String prefix) {
        if (source.contains("\"" + prefix) || source.contains(prefix + "\"")) return true;
        if (prefix.startsWith(AGENT)) {
            return Mapper.getLeader(StringUtils.substringBefore(StringUtils.removeStart(prefix, AGENT), "_")) != null;
        }
        // Ids built in pieces, such as "placeOneNDone_" + skip + unit: the handler name is enough.
        String handler = StringUtils.substringBefore(prefix, "_");
        return source.contains("@ButtonHandler(\"" + handler + "\")")
                || source.contains("@ButtonHandler(\"" + handler + "_\")")
                || source.contains("\"" + StringUtils.stripEnd(prefix, "_") + "\"");
    }

    private static String botSourceOutsideTheAi() throws IOException {
        Path root = Path.of("src/main/java/ti4");
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(file -> file.toString().endsWith(".java"))
                    .filter(file -> !file.startsWith(root.resolve("ai")))
                    .map(FactionKitCatalogTest::read)
                    .collect(Collectors.joining("\n"));
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
