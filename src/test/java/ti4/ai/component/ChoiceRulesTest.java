package ti4.ai.component;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.testUtils.BaseTi4Test;

class ChoiceRulesTest extends BaseTi4Test {

    private AiTestGame test;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.aiIsActive("action");
    }

    private Optional<String> choose(ButtonChoice choice, AiPrompt... prompts) {
        return ChoiceRules.next(test.context(prompts), List.of(choice)).map(AiTestGame::pressedId);
    }

    private static AiPrompt offer(String... handlers) {
        return prompt("offer", PromptSource.PUBLIC, NOW, handlers);
    }

    @Test
    void pressesTheBestScoredButtonOnce() {
        ButtonChoice choice = ButtonChoice.of("pick", "pick_").scoredBy((context, n) -> Integer.parseInt(n));
        AiPrompt offer = offer("FFCC_nekro_pick_1", "FFCC_nekro_pick_3", "FFCC_nekro_pick_2");

        assertThat(choose(choice, offer)).contains("FFCC_nekro_pick_3");
        assertThat(choose(choice, offer)).isEmpty();
    }

    @Test
    void neverPressesAnotherSeatsButton() {
        assertThat(choose(ButtonChoice.of("pick", "pick_"), offer("FFCC_sol_pick_1")))
                .isEmpty();
    }

    @Test
    void declinesWhenNothingIsWorthIt() {
        ButtonChoice choice =
                ButtonChoice.of("pick", "pick_").scoredBy((context, n) -> 0).otherwise(ButtonChoice.DELETE);

        assertThat(choose(choice, offer("FFCC_nekro_pick_1", "deleteButtons"))).contains("deleteButtons");
    }

    @Test
    void honoursThePressLimit() {
        ButtonChoice choice = ButtonChoice.of("pick", "pick_").upTo(2);
        AiPrompt offer = offer("FFCC_nekro_pick_1", "FFCC_nekro_pick_2", "FFCC_nekro_pick_3");

        assertThat(choose(choice, offer)).isPresent();
        assertThat(choose(choice, offer)).isPresent();
        assertThat(choose(choice, offer)).isEmpty();
    }

    @Test
    void ignoresAnUnownedButtonOnSomeoneElsesTurn() {
        test.isActive(test.sol, "action");

        assertThat(choose(ButtonChoice.of("pick", "pick_"), offer("pick_1"))).isEmpty();
        assertThat(choose(ButtonChoice.of("pick", "pick_").openToAnyone(), offer("pick_1")))
                .contains("pick_1");
    }
}
