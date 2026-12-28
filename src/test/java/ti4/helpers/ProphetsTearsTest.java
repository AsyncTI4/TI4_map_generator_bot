package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;

class ProphetsTearsTest {

    // The only prompt carrying prophetsTears_ buttons (PlayerTechService.payForTech). It says "please choose the"
    // in lower case, so the old case-sensitive "Please choose the" check never matched and the old code always
    // appended.
    private static final String TECH_PROMPT = "<@1234>, please choose the planets you wish to exhaust. ";

    // The handler before the change, copied as the oracle.
    private static String oldEdit(String content, String representation) {
        String msg = " exhausted _The Prophet's Tears_.";
        String exhaustedMessage = content;
        if (!exhaustedMessage.contains("Please choose the")) {
            exhaustedMessage += ", " + msg;
        } else {
            exhaustedMessage = representation + msg;
        }
        return exhaustedMessage;
    }

    @Test
    void firstClickOnTheTechPromptMatchesTheOldText() {
        assertThat(ButtonHelperRelics.withProphetsTearsExhausted(TECH_PROMPT, SupportedLanguage.EN))
                .isEqualTo(oldEdit(TECH_PROMPT, "<@1234>"));
    }

    @Test
    void clickAfterOtherEditsMatchesTheOldText() {
        String edited = TECH_PROMPT + ", " + " exhausted _The Prophet's Tears_.";
        assertThat(ButtonHelperRelics.withProphetsTearsExhausted(edited, SupportedLanguage.EN))
                .isEqualTo(oldEdit(edited, "<@1234>"));

        String spendTally = "<:sol:1> exhausted Jord <:resources_4:4>";
        assertThat(ButtonHelperRelics.withProphetsTearsExhausted(spendTally, SupportedLanguage.EN))
                .isEqualTo(oldEdit(spendTally, "<@1234>"));
    }

    @Test
    void splitContinuationMessagesMatchTheOldText() {
        // Button overflow lands on continuation messages with little or no text.
        assertThat(ButtonHelperRelics.withProphetsTearsExhausted("", SupportedLanguage.EN))
                .isEqualTo(oldEdit("", "<@1234>"));
    }
}
