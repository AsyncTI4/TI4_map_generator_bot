package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

class SavedCommandTextTest extends BaseTi4Test {

    @ParameterizedTest
    @ValueSource(
            strings = {
                "alice pressed button: Move (2) {ships} (FFCC_sol_move_ships_from_309)",
                "someone pressed button: [CLASSIFIED]",
                "alice used: /game end confirm:YES",
                "alice used string selection: jmfA_main_nav",
                "alice used modal: notepad_edit_modal",
                "Whisper",
                ""
            })
    void englishShowsTheSavedCommandUnchanged(String saved) {
        assertThat(SavedCommandText.display(saved, SupportedLanguage.EN)).isEqualTo(saved);
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "alice pressed button: Завершить ход (FFCC_sol_turnEnd) | alice: кнопка «Завершить ход» (`FFCC_sol_turnEnd`)",
                "someone pressed button: [CLASSIFIED] | кнопка: [СКРЫТО]",
                "alice used: /game end confirm:YES | alice: команда /игра завершить confirm:YES",
                "alice used modal: notepad_edit_modal | alice: форма `notepad_edit_modal`"
            })
    void russianTranslatesTheSentenceButNotTheIds(String saved, String shown) {
        assertThat(SavedCommandText.display(saved, SupportedLanguage.RU)).isEqualTo(shown);
    }
}
