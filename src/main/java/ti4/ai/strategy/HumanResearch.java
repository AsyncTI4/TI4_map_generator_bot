package ti4.ai.strategy;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.OptionalDouble;
import lombok.experimental.UtilityClass;
import ti4.ResourceHelper;
import ti4.json.JsonMapperManager;
import ti4.logging.BotLogger;

@UtilityClass
class HumanResearch {

    private static final String RESOURCE = "ai/human_research.json";
    private static final Map<String, String> SAME_TABLE = Map.of(
            "firmament", "obsidian",
            "keleresa", "keleres",
            "keleresm", "keleres",
            "keleresx", "keleres");

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Record(int games, Map<String, Integer> techs) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Snapshot(Map<String, Record> factions) {}

    private static volatile Snapshot snapshot;

    static OptionalDouble rate(String faction, String alias) {
        Record table = snapshot().factions().get(SAME_TABLE.getOrDefault(faction, faction));
        if (table == null || table.games() <= 0 || !table.techs().containsKey(alias)) return OptionalDouble.empty();
        return OptionalDouble.of((double) table.techs().get(alias) / table.games());
    }

    private static Snapshot snapshot() {
        Snapshot loaded = snapshot;
        if (loaded != null) return loaded;
        synchronized (HumanResearch.class) {
            if (snapshot == null) snapshot = read();
            return snapshot;
        }
    }

    private static Snapshot read() {
        Snapshot empty = new Snapshot(Map.of());
        String path = ResourceHelper.getDataFile(RESOURCE);
        if (path == null) {
            BotLogger.warning("The human research file " + RESOURCE + " was not found.");
            return empty;
        }
        try (InputStream input = Files.newInputStream(Path.of(path))) {
            Snapshot read = JsonMapperManager.basic().readValue(input, Snapshot.class);
            return read.factions() == null ? empty : read;
        } catch (IOException | RuntimeException e) {
            BotLogger.error("Could not read the human research file " + RESOURCE, e);
            return empty;
        }
    }
}
