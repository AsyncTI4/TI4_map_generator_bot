package ti4.ai.component;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

// The payment buttons of a build act for whoever presses them. The Arborec hero opens one payment prompt per system it
// builds in and pays on the first, so the others stay open. Yssaril once closed one of those instead of its own
// payment and waited on its turn forever.
class ProductionPromptsTest extends BaseTi4Test {

    private static final String DONE = "Done Exhausting Planets";
    private static final long EARLIER_TURN = NOW - 120_000;

    private AiTestGame test;
    private Player arborec;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        arborec = test.addSeat("7100000555555555", "arborec", "red");
        test.isActive(arborec, "action");
        test.game.setLastActivePlayerChange(new Date(NOW - 60_000));
        for (Player player : List.of(arborec, test.sol)) {
            test.game.setStoredValue("producedUnitCostFor" + player.getFaction(), "0");
        }
    }

    private static AiPrompt payment(Player payer, long created) {
        AiPrompt prompt = AiTestGame.prompt(
                "pay",
                PromptSource.PUBLIC,
                created,
                List.of("reduceTG_1_res", "deleteButtons_arboHeroBuild"),
                List.of("Spend 1 Trade Good", DONE));
        return AiTestGame.withContent(prompt, payer.getRepresentationUnfogged() + ", please choose the planets.");
    }

    private Optional<String> produce(Player seat, AiPrompt prompt) {
        return FactionKits.produce(test.contextFor(seat, Set.of(), NOW, prompt)).map(AiTestGame::pressedId);
    }

    @Test
    void paysItsOwnBuildOfThisTurn() {
        assertThat(produce(arborec, payment(arborec, NOW))).contains("deleteButtons_arboHeroBuild");
    }

    @Test
    void neverAnswersAnotherSeatsPayment() {
        assertThat(produce(test.sol, payment(arborec, NOW))).isEmpty();
    }

    @Test
    void leavesAPaymentOfAnEarlierTurnAlone() {
        assertThat(produce(arborec, payment(arborec, EARLIER_TURN))).isEmpty();
    }
}
