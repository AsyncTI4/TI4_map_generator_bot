package ti4.i18n.leak;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EnglishTextTest {

    @ParameterizedTest
    @ValueSource(
            strings = {
                "Please choose which planet you wish to exhaust.",
                "Игрок разыграл карту. Please resolve the effect.",
                "<@123456789012345678> has not yet reacted",
                "Готово\nthere are no valid targets"
            })
    void findsSentencesLeftInEnglish(String text) {
        assertThat(EnglishText.hasEnglishPhrase(text)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(
            strings = {
                "Выберите планету, которую хотите истощить.",
                "Игрок Will Holton разыграл карту _The Codex_.",
                // Homebrew and official names in title case are not prose.
                "Игрок исследовал Titans of Ul with Fleet Logistics.",
                "Используйте `/player stats show all the things`.",
                "```some raw data that nobody translates```",
                "https://example.com/some/path/with/words <:Influence_the_best:123>",
                "Mecatol Rex: 1/6"
            })
    void acceptsRussianTextWithNamesAndCode(String text) {
        assertThat(EnglishText.hasEnglishPhrase(text)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Done Exhausting Planets", "Use Carth", "Pass", "Decline"})
    void findsButtonsLeftInEnglish(String label) {
        assertThat(EnglishText.isEnglishLabel(label)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"Готово", "Использовать Carth", "Mecatol Rex", "3 TG", "2/1"})
    void acceptsRussianButtonsAndBareNames(String label) {
        assertThat(EnglishText.isEnglishLabel(label)).isFalse();
    }

    @Test
    void twoWordNamesAreNotPhrases() {
        assertThat(EnglishText.hasEnglishPhrase("lazy fox")).isFalse();
    }
}
