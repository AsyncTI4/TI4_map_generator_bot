package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ti4.game.Game;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

class GameThreadNamesTest extends BaseTi4Test {

    @Test
    void englishNamesStayAsTheyWere() {
        Game game = game("en", false);
        assertThat(GameThreadNames.botMap("pbd12", SupportedLanguage.EN)).isEqualTo("pbd12-bot-map-updates");
        assertThat(GameThreadNames.cardsInfo(game, "ann")).isEqualTo("Cards Info-pbd12-ann");
        assertThat(GameThreadNames.draftBag(game, "ann")).isEqualTo("Draft Bag-pbd12-ann");
        assertThat(GameThreadNames.undoLog(game)).isEqualTo("pbd12-undo-log");

        Game fog = game("en", true);
        assertThat(GameThreadNames.cardsInfo(fog, "ann")).isEqualTo("pbd12-cards-info-ann-private");
        assertThat(GameThreadNames.draftBag(fog, "ann")).isEqualTo("pbd12-bag-info-ann-private");
    }

    @Test
    void russianGamesGetRussianNames() {
        Game game = game("ru", false);
        assertThat(GameThreadNames.botMap("pbd12", SupportedLanguage.RU)).isEqualTo("pbd12-снимки-карты");
        assertThat(GameThreadNames.cardsInfo(game, "ann")).isEqualTo("Сведения о картах-pbd12-ann");
        assertThat(GameThreadNames.draftBag(game, "ann")).isEqualTo("Мешок драфта-pbd12-ann");
        assertThat(GameThreadNames.undoLog(game)).isEqualTo("pbd12-журнал-отмен");

        Game fog = game("ru", true);
        assertThat(GameThreadNames.cardsInfo(fog, "ann")).isEqualTo("pbd12-сведения-о-картах-ann-private");
        assertThat(GameThreadNames.isFogCardsInfo(GameThreadNames.cardsInfo(fog, "ann")))
                .isTrue();
    }

    // The game is found from the thread name, and presses in these private threads must stay out of the audit log.
    @ParameterizedTest
    @CsvSource({"Cards Info-pbd12-ann, Draft Bag-pbd12-ann", "Сведения о картах-pbd12-ann, Мешок драфта-pbd12-ann"})
    void recognisesPrivateThreadsInEitherLanguage(String cardsInfo, String draftBag) {
        assertThat(GameThreadNames.isCardsInfo(cardsInfo)).isTrue();
        assertThat(GameThreadNames.isCardsInfoOf("pbd12", cardsInfo)).isTrue();
        assertThat(GameThreadNames.isDraftBag(draftBag)).isTrue();
        assertThat(GameThreadNames.withoutPrefix(cardsInfo)).isEqualTo("pbd12-ann");
        assertThat(GameThreadNames.withoutPrefix(draftBag)).isEqualTo("pbd12-ann");
    }

    @ParameterizedTest
    @CsvSource({"pbd12-bot-map-updates", "pbd12-снимки-карты"})
    void matchesTheMapThreadOfThatGameOnly(String threadName) {
        assertThat(GameThreadNames.isBotMap(threadName)).isTrue();
        assertThat(GameThreadNames.isBotMapOf("pbd12", threadName)).isTrue();
        assertThat(GameThreadNames.isBotMapOf("pbd1", threadName)).isFalse();
    }

    private static Game game(String language, boolean fog) {
        Game game = new Game();
        game.setName("pbd12");
        game.setLanguage(language);
        game.setFowMode(fog);
        return game;
    }
}
