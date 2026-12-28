package ti4.ai.runtime;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.strategy.SecondaryQueue;
import ti4.ai.tactical.ExperimentDiff;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.SaveText;
import ti4.testUtils.BaseTi4Test;

// Reads games recorded with -Dai.selfplay.savesdir and, at the start of every action-phase turn of one faction, ranks
// its tactical plans with an experiment on and off. DIFF lines are turns where the experiment changes the first choice.
// Only tactical plans are compared: strategy cards, component actions and passing are not.
// mvn -o test -Dtest=SavedGameExperimentDiffTest -Dai.selfplay.diff=DIR -Dai.selfplay.diff.faction=l1z1x
//     -Dai.selfplay.diff.experiment=FAILED_STRIKE_COSTS [-Dai.selfplay.diff.save=N for one save]
@EnabledIfSystemProperty(named = "ai.selfplay.diff", matches = ".+")
class SavedGameExperimentDiffTest extends BaseTi4Test {

    private static final String FACTION = System.getProperty("ai.selfplay.diff.faction", "");
    private static final int ONLY_SAVE = Integer.getInteger("ai.selfplay.diff.save", 0);

    @Test
    void compareRecordedTurns() throws Exception {
        Experiment experiment = Experiment.valueOf(System.getProperty("ai.selfplay.diff.experiment"));
        List<Path> games = gameFolders(Path.of(System.getProperty("ai.selfplay.diff")));
        ExecutorService pool = Executors.newFixedThreadPool(Math.clamp(games.size(), 1, 6));
        try {
            List<Future<List<String>>> lines = new ArrayList<>();
            for (Path game : games) lines.add(pool.submit(() -> compare(game, experiment)));
            for (Future<List<String>> found : lines) found.get().forEach(System.out::println);
        } finally {
            pool.shutdownNow();
        }
    }

    private static List<Path> gameFolders(Path root) throws IOException {
        if (Files.exists(root.resolve(GameRecorder.MANIFEST))) return List.of(root);
        try (Stream<Path> listing = Files.list(root)) {
            return listing.filter(folder -> Files.exists(folder.resolve(GameRecorder.MANIFEST)))
                    .sorted()
                    .toList();
        }
    }

    private static List<String> compare(Path folder, Experiment experiment) {
        Properties manifest = SavedGameReplay.manifest(folder);
        String name = manifest.getProperty("name");
        TreeMap<Integer, Path> aiStates = SavedGameReplay.aiStateFiles(folder);
        List<String> lines = new ArrayList<>();
        try (SelfPlayEnvironment env = new SelfPlayEnvironment(Long.parseLong(manifest.getProperty("clockStart")))) {
            String seenTurn = "";
            boolean activated = false;
            for (Map.Entry<Integer, Path> save :
                    SavedGameReplay.saveFiles(folder).entrySet()) {
                if (!save.getValue().getFileName().toString().contains("-action")) continue;
                if (ONLY_SAVE > 0 && save.getKey() != ONLY_SAVE) continue;
                Game game = SaveText.read(SavedGameReplay.read(save.getValue()));
                Player active = game.getActivePlayer();
                if (active == null) continue;
                String turn = game.getRound() + "|" + active.getFaction();
                boolean activating = StringUtils.isNotBlank(game.getCurrentActiveSystem());
                // Back-to-back turns of one seat, once the others have passed, show only as the active system clearing.
                boolean nextTurn = !turn.equals(seenTurn) || (activated && !activating);
                activated = activating;
                if (!nextTurn) continue;
                seenTurn = turn;
                if (!FACTION.equals(active.getFaction())) continue;
                String header = "EXPDIFF " + name + " r" + game.getRound() + " save=" + save.getKey() + " ";
                try {
                    lines.add(header
                            + ExperimentDiff.compare(
                                    () -> load(name, save, aiStates.floorEntry(save.getKey())), FACTION, experiment));
                } catch (RuntimeException e) {
                    lines.add(header + "ERROR " + e);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            AiGameState.forget(name);
            SecondaryQueue.forget(name);
        }
        return lines;
    }

    private static Game load(String name, Map.Entry<Integer, Path> save, Map.Entry<Integer, Path> aiState) {
        try {
            AiGameState.forget(name);
            if (aiState != null) GameRecorder.restoreAiState(name, Files.readString(aiState.getValue()));
            return SaveText.read(SavedGameReplay.read(save.getValue()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
