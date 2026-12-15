package ti4.service.game;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

class RussianSurveyTest extends BaseTi4Test {

    @Test
    void surveyKeepsPersistedAnswersAndStepNumbers() {
        for (int step = 1; step <= 5; step++) {
            String id = "answerSurvey_start_" + step;
            var en = GameSurveyService.getUserSurveyButtons(id, SupportedLanguage.EN);
            var ru = GameSurveyService.getUserSurveyButtons(id, SupportedLanguage.RU);
            assertThat(ru).hasSize(4);
            assertThat(ru)
                    .extracting(Button::getCustomId)
                    .containsExactlyElementsOf(
                            en.stream().map(Button::getCustomId).toList());
            assertThat(ru)
                    .extracting(Button::getLabel)
                    .allSatisfy(label ->
                            assertThat(label).containsPattern("[а-яА-Я]").hasSizeLessThanOrEqualTo(80));
        }
        assertThat(GameSurveyService.getUserSurveyButtons("answerSurvey_No Preference_6", SupportedLanguage.RU))
                .isEmpty();
    }
}
