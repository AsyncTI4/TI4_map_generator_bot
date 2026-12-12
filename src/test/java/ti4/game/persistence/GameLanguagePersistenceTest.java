package ti4.game.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.StringWriter;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.spring.service.persistence.GameEntityMapper;
import ti4.spring.service.persistence.GameEntitySnapshot;
import ti4.spring.service.persistence.PersistedGameState;
import ti4.testUtils.BaseTi4Test;

// Lives in ti4.game.persistence (not ti4.i18n) because writeSnapshot and readGame are package-private.
class GameLanguagePersistenceTest extends BaseTi4Test {

    private static final String LANGUAGE_LINE_PREFIX = Constants.LANGUAGE_TAG + " ";

    @Test
    void languageSurvivesSaveAndLoad() throws IOException {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setLanguage("ru");

            List<String> lines = snapshotLines(game);

            assertThat(lines).contains(LANGUAGE_LINE_PREFIX + "ru");
            assertThat(GameLoadService.readGame(lines).getLanguage()).isEqualTo("ru");
        }
    }

    @Test
    void defaultGameWritesEnglishTag() throws IOException {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();

            assertThat(game.getLanguage()).isEqualTo("en");
            assertThat(snapshotLines(game)).contains(LANGUAGE_LINE_PREFIX + "en");
        }
    }

    @Test
    void saveWithoutLanguageLineLoadsAsEnglish() throws IOException {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setLanguage("ru");

            List<String> withoutLanguage = snapshotLines(game).stream()
                    .filter(line -> !line.startsWith(LANGUAGE_LINE_PREFIX))
                    .toList();

            assertThat(GameLoadService.readGame(withoutLanguage).getLanguage()).isEqualTo("en");
        }
    }

    @Test
    void unknownTagLoadsAsEnglish() throws IOException {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setLanguage("ru");

            List<String> withUnknownTag = snapshotLines(game).stream()
                    .map(line -> line.startsWith(LANGUAGE_LINE_PREFIX) ? LANGUAGE_LINE_PREFIX + "xx" : line)
                    .toList();

            assertThat(GameLoadService.readGame(withUnknownTag).getLanguage()).isEqualTo("en");
        }
    }

    @Test
    void snapshotCopyKeepsLanguage() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setLanguage("ru");

            assertThat(GameSnapshots.copy(game).getLanguage()).isEqualTo("ru");
        }
    }

    @Test
    void managedGameStateCarriesLanguage() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setLanguage("ru");

            assertThat(ManagedGameState.of(game).languageTag()).isEqualTo("ru");
        }
    }

    @Test
    void managedGameStateNormalizesUnknownAndMissingTags() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setLanguage("xx");
            assertThat(ManagedGameState.of(game).languageTag()).isEqualTo("en");

            game.setLanguage(null);
            assertThat(ManagedGameState.of(game).languageTag()).isEqualTo("en");
        }
    }

    @Test
    void databaseColumnsCarryLanguage() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setLanguage("ru");

            GameEntitySnapshot snapshot = GameEntityMapper.toSnapshot(game);

            assertThat(snapshot.game().getLanguageTag()).isEqualTo("ru");
            assertThat(GameEntityMapper.toManagedGameState(snapshot.game(), List.of())
                            .languageTag())
                    .isEqualTo("ru");
            assertThat(PersistedGameState.of(snapshot).game().languageTag()).isEqualTo("ru");
        }
    }

    @Test
    void rowWithoutLanguageReadsAsEnglish() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            GameEntitySnapshot snapshot = GameEntityMapper.toSnapshot(harness.load());
            snapshot.game().setLanguageTag(null);

            assertThat(GameEntityMapper.toManagedGameState(snapshot.game(), List.of())
                            .languageTag())
                    .isEqualTo("en");
        }
    }

    private static List<String> snapshotLines(Game game) throws IOException {
        StringWriter writer = new StringWriter();
        GameSaveService.writeSnapshot(game, writer);
        return writer.toString().lines().toList();
    }
}
