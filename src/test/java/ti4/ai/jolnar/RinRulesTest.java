package ti4.ai.jolnar;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.strategy.ResearchPolicy;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.testUtils.BaseTi4Test;

// Rin, the Master's Legacy: "ACTION: For each non-unit upgrade technology you own, you may replace that technology
// with any technology of the same color from the deck. Then, purge this card." The AI trades its weakest technologies
// for the strongest of the same colour (by the held value the research policy uses), and plays the hero late in the
// game before passing, so the component action costs no tactical action. Earlier it waits for a far larger gain.
class RinRulesTest extends BaseTi4Test {

    private static final String MENU = "FFCC_jolnar_componentAction";
    private static final String HERO = "FFCC_jolnar_" + RinRules.HERO_BUTTON;

    private JolNarTestBoard board;

    @BeforeEach
    void setUp() {
        board = new JolNarTestBoard();
        board.unlockHero();
    }

    private void lateGame() {
        board.test.points(board.test.sol, 8);
    }

    private Optional<AiDecision> beforePassing() {
        AiTurnContext context = board.context(NOW, turnMenu());
        return RinRules.beforePassing(context, Prompts.thisTurn(context));
    }

    private static AiPrompt turnMenu() {
        return prompt("turn", PromptSource.PUBLIC, NOW, MENU, "FFCC_jolnar_passForRound");
    }

    @Test
    void swapsEachStartingTechnologyForAStrongerOneOfTheSameColour() {
        RinPlan.Plan plan = RinPlan.best(board.test.game, board.jolnar);

        assertThat(plan.swaps()).isNotEmpty();
        assertThat(plan.swaps()).extracting(RinPlan.Swap::out).doesNotHaveDuplicates();
        assertThat(plan.swaps()).extracting(RinPlan.Swap::in).doesNotHaveDuplicates();
        for (RinPlan.Swap swap : plan.swaps()) {
            TechnologyModel out = Mapper.getTech(swap.out());
            TechnologyModel in = Mapper.getTech(swap.in());
            assertThat(board.jolnar.getTechs()).contains(swap.out()).doesNotContain(swap.in());
            assertThat(in.getTypes()).containsAnyElementsOf(out.getTypes());
            assertThat(in.isUnitUpgrade()).isFalse();
            assertThat(swap.gain())
                    .isEqualTo(ResearchPolicy.heldValue(swap.in()) - ResearchPolicy.heldValue(swap.out()))
                    .isGreaterThanOrEqualTo(RinPlan.MIN_SWAP_GAIN);
        }
        // Antimass Deflectors (blue) becomes Gravity Drive, Neural Motivator (green) Hyper Metabolism.
        assertThat(plan.swaps())
                .extracting(swap -> swap.out() + ">" + swap.in())
                .contains("amd>gd", "nm>hm");
    }

    @Test
    void neverSwapsOutAUnitUpgrade() {
        board.jolnar.addTech("cr2");

        assertThat(RinPlan.best(board.test.game, board.jolnar).swaps())
                .extracting(RinPlan.Swap::out)
                .doesNotContain("cr2");
    }

    @Test
    void keepsTechnologiesThatAreAlreadyTheBestOfTheirColour() {
        board.jolnar.setTechs(new ArrayList<>(List.of("gd", "hm")));

        assertThat(RinPlan.best(board.test.game, board.jolnar).isEmpty()).isTrue();
    }

    @Test
    void playsTheHeroBeforePassingLateInTheGame() {
        lateGame();

        assertThat(pressedId(beforePassing())).isEqualTo(MENU);
    }

    @Test
    void keepsTheHeroEarlyWhenTheGainIsModest() {
        double gain = RinPlan.best(board.test.game, board.jolnar).gain();
        assertThat(gain).isGreaterThanOrEqualTo(RinRules.LATE_GAIN).isLessThan(RinRules.EARLY_GAIN);

        assertThat(beforePassing()).isEmpty();
    }

    @Test
    void doesNothingWhileTheHeroIsLocked() {
        lateGame();
        board.jolnar.unsafeGetLeader(RinRules.HERO).setLocked(true);

        assertThat(beforePassing()).isEmpty();
    }

    // The bot lists every non-unit-upgrade technology to swap out; after one is pressed it offers the same-colour
    // technologies as swapTechs__<out>__<in>. The seat swaps the planned pairs one at a time, then presses Done.
    @Test
    void walksTheSwapPromptsForThePlannedPairs() {
        lateGame();
        board.jolnar.setTechs(new ArrayList<>(List.of("amd", "nm")));
        assertThat(pressedId(beforePassing())).isEqualTo(MENU);

        AiPrompt components = prompt("components", PromptSource.AI_THREAD, NOW + 1000, HERO);
        assertThat(pressedId(RinRules.next(board.context(NOW + 1100, components))))
                .isEqualTo(HERO);

        AiPrompt swapOut = prompt(
                "swapOut",
                PromptSource.PUBLIC,
                NOW + 2000,
                "FFCC_jolnar_jnHeroSwapOut_amd",
                "FFCC_jolnar_jnHeroSwapOut_nm",
                "deleteButtons");
        String firstOut = pressedId(RinRules.next(board.context(NOW + 2100, swapOut)));
        assertThat(firstOut).isIn("FFCC_jolnar_jnHeroSwapOut_amd", "FFCC_jolnar_jnHeroSwapOut_nm");
        String out = firstOut.substring(firstOut.lastIndexOf('_') + 1);
        String in = "amd".equals(out) ? "gd" : "hm";

        AiPrompt offers = prompt(
                "offers",
                PromptSource.PUBLIC,
                NOW + 3000,
                "FFCC_jolnar_swapTechs__" + out + "__fl",
                "FFCC_jolnar_swapTechs__" + out + "__" + in);
        assertThat(pressedId(RinRules.next(board.context(NOW + 3100, swapOut, offers))))
                .isEqualTo("FFCC_jolnar_swapTechs__" + out + "__" + in);
        board.jolnar.removeTech(out);
        board.jolnar.addTech(in);

        String otherOut = "amd".equals(out) ? "nm" : "amd";
        String otherIn = "amd".equals(otherOut) ? "gd" : "hm";
        AiPrompt remaining = prompt(
                "swapOut", PromptSource.PUBLIC, NOW + 2000, "FFCC_jolnar_jnHeroSwapOut_" + otherOut, "deleteButtons");
        assertThat(pressedId(RinRules.next(board.context(NOW + 4000, remaining))))
                .isEqualTo("FFCC_jolnar_jnHeroSwapOut_" + otherOut);
        AiPrompt secondOffers = prompt(
                "offers2", PromptSource.PUBLIC, NOW + 5000, "FFCC_jolnar_swapTechs__" + otherOut + "__" + otherIn);
        assertThat(pressedId(RinRules.next(board.context(NOW + 5100, remaining, secondOffers))))
                .isEqualTo("FFCC_jolnar_swapTechs__" + otherOut + "__" + otherIn);
        board.jolnar.removeTech(otherOut);
        board.jolnar.addTech(otherIn);

        AiPrompt finished =
                prompt("swapOut", PromptSource.AI_THREAD, NOW + 2000, "FFCC_jolnar_jnHeroSwapOut_ps", "deleteButtons");
        assertThat(pressedId(RinRules.next(board.context(NOW + 6000, finished))))
                .isEqualTo("deleteButtons");
        assertThat(RinRules.next(board.context(NOW + 7000, finished))).isEmpty();
    }

    // While a swap is in flight the hero waits for the bot's next prompt rather than letting the turn end.
    @Test
    void waitsForTheNextSwapPrompt() {
        lateGame();
        board.jolnar.setTechs(new ArrayList<>(List.of("amd")));
        beforePassing();
        AiPrompt components = prompt("components", PromptSource.AI_THREAD, NOW + 1000, HERO);
        RinRules.next(board.context(NOW + 1100, components));

        assertThat(RinRules.next(board.context(NOW + 1200))).containsInstanceOf(AiDecision.Wait.class);
        assertThat(RinRules.next(board.context(NOW + 1100 + 61_000))).isEmpty();
    }

    private static String pressedId(Optional<AiDecision> decision) {
        return decision.map(AiTestGame::pressedId).orElse("");
    }
}
