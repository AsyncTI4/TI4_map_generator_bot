package ti4.service.strategycard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.game.Game;
import ti4.model.StrategyCardModel;
import ti4.testUtils.BaseTi4Test;

class StrategyCardThreadsTest extends BaseTi4Test {

    // English lookup keys the follow code passes for initiatives 1-8 (ButtonHelper.getStratName).
    private static final String[] BASE_KEYS = {
        "leadership", "diplomacy", "politics", "construction", "trade", "warfare", "technology", "imperial"
    };
    private static final String[] TWILIGHTS_FALL_KEYS = {
        "lux", "noctis", "tyrannus", "civitas", "amicus", "calamitas", "magus", "aeterna"
    };

    @Test
    void namesThreadsInTheGamesLanguage() {
        Game game = game("te", "en");
        assertThat(StrategyCardThreads.threadName(game, "politics")).isEqualTo("pbd123-round-4-Politics");
        assertThat(StrategyCardThreads.roundPrefix(game)).isEqualTo("pbd123-round-4-");

        Game russian = game("te", "ru");
        assertThat(StrategyCardThreads.threadName(russian, "politics")).isEqualTo("pbd123-раунд-4-Политика");
        assertThat(StrategyCardThreads.roundPrefix(russian)).isEqualTo("pbd123-раунд-4-");
        assertThat(StrategyCardThreads.isRoundThread("pbd123-раунд-4-Политика")).isTrue();
    }

    // The creating side uses the model and the finding side an English key; they must agree.
    @ParameterizedTest
    @ValueSource(strings = {"en", "ru"})
    void lookupKeysFindTheThreadsCreatedFromModels(String language) {
        assertKeysMatch("pok", BASE_KEYS, language);
        assertKeysMatch("te", BASE_KEYS, language);
        assertKeysMatch("twilights_fall_sc", TWILIGHTS_FALL_KEYS, language);
    }

    private static void assertKeysMatch(String setAlias, String[] keys, String language) {
        Game game = game(setAlias, language);
        for (int initiative = 1; initiative <= 8; initiative++) {
            StrategyCardModel model =
                    game.getStrategyCardModelByInitiative(initiative).orElseThrow();
            assertThat(StrategyCardThreads.threadName(game, model))
                    .as(setAlias + " " + initiative)
                    .isEqualTo(StrategyCardThreads.threadName(game, keys[initiative - 1]));
        }
    }

    private static Game game(String setAlias, String language) {
        Game game = new Game();
        game.setName("pbd123");
        game.setRound(4);
        game.setStrategyCardSet(setAlias);
        game.setLanguage(language);
        return game;
    }
}
