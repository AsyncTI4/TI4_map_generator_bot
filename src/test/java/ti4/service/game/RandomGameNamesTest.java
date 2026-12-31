package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.RepeatedTest;
import ti4.i18n.SupportedLanguage;

class RandomGameNamesTest {

    @RepeatedTest(50)
    void russianGamesGetThreeRussianWords() {
        String name = RandomGameNames.generate(SupportedLanguage.RU);

        assertThat(name).matches("[А-ЯЁ][а-яё]+(-[А-ЯЁ][а-яё]+){2}");
        assertThat(name.split("-")).doesNotHaveDuplicates();
    }

    @RepeatedTest(50)
    void otherGamesKeepThreeEnglishWords() {
        assertThat(RandomGameNames.generate(SupportedLanguage.EN)).matches("[A-Z][a-z]+(-[A-Z][a-z]+){2}");
        assertThat(RandomGameNames.generate(SupportedLanguage.PSEUDO)).matches("[A-Z][a-z]+(-[A-Z][a-z]+){2}");
    }
}
