package ti4.ai.component;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.testUtils.BaseTi4Test;

// Free tokens and technologies are asked for by the choice that earned them, never taken from a prompt found lying
// around.
class FreeGainsTest extends BaseTi4Test {

    private AiTestGame test;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.aiIsActive("action");
    }

    private AiPrompt tokens() {
        return prompt(
                "tokens",
                PromptSource.PUBLIC,
                NOW,
                "increase_tactic_cc",
                "increase_fleet_cc",
                "increase_strategy_cc",
                "deleteButtons_spitItOut");
    }

    @Test
    void gainsExactlyTheExpectedTokens() {
        test.game.setStoredValue("originalCCsFornekro", test.nekro.getCCRepresentation());
        assertThat(FreeTokens.next(test.context(tokens()))).isEmpty();

        FreeTokens.expect(test.context(), 1);
        assertThat(FreeTokens.next(test.context(tokens())).map(AiTestGame::pressedId))
                .hasValueSatisfying(id -> assertThat(id).startsWith("increase_"));

        test.nekro.setTacticalCC(test.nekro.getTacticalCC() + 1);
        assertThat(FreeTokens.next(test.context(tokens())).map(AiTestGame::pressedId))
                .contains("deleteButtons_spitItOut");
        assertThat(FreeTokens.next(test.context(tokens()))).isEmpty();
    }

    @Test
    void takesOneTechnologyPerRequest() {
        AiPrompt offer = prompt(
                "tech", PromptSource.PUBLIC, NOW, "FFCC_nekro_getTech_st__noPay", "FFCC_nekro_getTech_ps__noPay");
        assertThat(FreeTechnology.next(test.context(offer))).isEmpty();

        FreeTechnology.expect(test.context());
        assertThat(FreeTechnology.next(test.context(offer))).isPresent();
        assertThat(FreeTechnology.next(test.context(offer))).isEmpty();
    }

    @Test
    void aBasicRequestSkipsTechnologiesWithPrerequisites() {
        FreeTechnology.expectBasic(test.context());
        AiPrompt offer = prompt(
                "tech", PromptSource.PUBLIC, NOW, "FFCC_nekro_getTech_lwd__noPay", "FFCC_nekro_getTech_st__noPay");

        assertThat(FreeTechnology.next(test.context(offer)).map(AiTestGame::pressedId))
                .contains("FFCC_nekro_getTech_st__noPay");
    }
}
