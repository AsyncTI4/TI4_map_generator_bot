package ti4.ai.jolnar;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;
import static ti4.ai.jolnar.JolNarTestBoard.JOL;
import static ti4.ai.jolnar.JolNarTestBoard.NAR;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.eval.Threats;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.scoring.PaymentRules;
import ti4.ai.strategy.StrategyCardRules;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Doctor Sucaban: "When a player spends resources to research: you may exhaust this card to allow that player to
// remove any number of their infantry from the game board. For each unit removed, reduce the resources spent by 1."
// The AI spends only infantry it can spare: each planet keeps one infantry, one more in a system an enemy fleet can
// reach, and one more at home. Infantry in space are cargo for an invasion and are never spent.
class DoctorSucabanTest extends BaseTi4Test {

    private static final String AGENT_BUTTON = "FFCC_jolnar_" + DoctorSucabanRules.USE_AGENT;
    private static final String REMOVAL = "FFCC_jolnar_" + DoctorSucabanRules.REMOVAL_PREFIX;

    private JolNarTestBoard board;

    @BeforeEach
    void setUp() {
        board = new JolNarTestBoard();
    }

    @Test
    void keepsTwoInfantryOnEachHomePlanetAndSpendsTheRest() {
        board.infantry(board.home, JOL, 4);
        board.infantry(board.home, NAR, 2);

        List<DoctorSucaban.Removal> removals = DoctorSucaban.spareInfantry(board.test.game, board.jolnar, 6);

        assertThat(removals)
                .containsExactly(
                        new DoctorSucaban.Removal(AiTestGame.HOME, JOL),
                        new DoctorSucaban.Removal(AiTestGame.HOME, JOL));
    }

    @Test
    void neverSpendsMoreInfantryThanTheResearchCosts() {
        board.infantry(board.home, JOL, 6);

        assertThat(DoctorSucaban.spareInfantry(board.test.game, board.jolnar, 1))
                .hasSize(1);
        assertThat(DoctorSucaban.spareInfantry(board.test.game, board.jolnar, 0))
                .isEmpty();
    }

    // A quiet planet away from home needs only one infantry to stay held, so its extras go before the home garrison.
    @Test
    void spendsFromQuietPlanetsBeforeHome() {
        Tile lodor = board.test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        board.jolnar.addPlanet("lodor");
        board.infantry(lodor, "lodor", 3);
        board.infantry(board.home, JOL, 3);

        assertThat(DoctorSucaban.spareInfantry(board.test.game, board.jolnar, 3))
                .containsExactly(
                        new DoctorSucaban.Removal(lodor.getPosition(), "lodor"),
                        new DoctorSucaban.Removal(lodor.getPosition(), "lodor"),
                        new DoctorSucaban.Removal(AiTestGame.HOME, JOL));
    }

    @Test
    void keepsAnExtraInfantryWhereAnEnemyFleetCanArrive() {
        Tile lodor = board.test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        board.jolnar.addPlanet("lodor");
        board.infantry(lodor, "lodor", 3);
        Tile staging = board.test.place("27", AiTestGame.neighbourOf(lodor.getPosition()));
        board.test.units(staging, "space", board.test.sol, UnitType.Cruiser, 2);
        board.test.sol.setTacticalCC(3);
        assertThat(Threats.reachableByEnemies(board.test.game, board.jolnar)).contains(lodor.getPosition());

        assertThat(DoctorSucaban.spareInfantry(board.test.game, board.jolnar, 3))
                .containsExactly(new DoctorSucaban.Removal(lodor.getPosition(), "lodor"));
    }

    @Test
    void neverSpendsInfantryInSpace() {
        board.test.units(board.home, "space", board.jolnar, UnitType.Infantry, 4);

        assertThat(DoctorSucaban.spareInfantry(board.test.game, board.jolnar, 4))
                .isEmpty();
    }

    @Test
    void anExhaustedAgentSpendsNothing() {
        board.infantry(board.home, JOL, 5);
        board.jolnar.unsafeGetLeader(DoctorSucaban.AGENT).setExhausted(true);

        assertThat(DoctorSucaban.spareInfantry(board.test.game, board.jolnar, 4))
                .isEmpty();
    }

    // The planned removals are pressed in order: the agent on the research payment, each infantry (twice on the same
    // planet), then Done.
    @Test
    void exhaustsTheAgentThenRemovesThePlannedInfantry() {
        board.infantry(board.home, JOL, 4);
        DoctorSucabanRules.expect(board.context(NOW), DoctorSucaban.spareInfantry(board.test.game, board.jolnar, 4));
        AiPrompt payment = prompt(
                "payment",
                PromptSource.AI_THREAD,
                NOW + 1000,
                List.of("spend_nar_restech", AGENT_BUTTON, PaymentRules.TECHNOLOGY_DONE),
                List.of("Nar", "Use Doctor Sucaban", "Done Exhausting Planets"));

        assertThat(pressed(DoctorSucabanRules.next(board.context(NOW + 2000, payment))))
                .isEqualTo(AGENT_BUTTON);

        AiPrompt removal = prompt(
                "removal",
                PromptSource.AI_THREAD,
                NOW + 3000,
                REMOVAL + AiTestGame.HOME + "_" + JOL,
                "FFCC_jolnar_" + DoctorSucabanRules.DONE);
        assertThat(pressed(DoctorSucabanRules.next(board.context(NOW + 4000, removal))))
                .isEqualTo(REMOVAL + AiTestGame.HOME + "_" + JOL);
        assertThat(pressed(DoctorSucabanRules.next(board.context(NOW + 5000, removal))))
                .isEqualTo(REMOVAL + AiTestGame.HOME + "_" + JOL);
        assertThat(pressed(DoctorSucabanRules.next(board.context(NOW + 6000, removal))))
                .isEqualTo("FFCC_jolnar_" + DoctorSucabanRules.DONE);
        assertThat(DoctorSucabanRules.next(board.context(NOW + 7000, removal))).isEmpty();
    }

    @Test
    void touchesNothingWithoutAPlan() {
        AiPrompt payment = prompt("payment", PromptSource.AI_THREAD, NOW, AGENT_BUTTON, PaymentRules.TECHNOLOGY_DONE);

        assertThat(DoctorSucabanRules.next(board.context(NOW, payment))).isEmpty();
    }

    // Following Technology costs 4 resources (Brilliant aside, which makes the follow free); the Jol-Nar home only
    // holds 3. With two spare infantry the research is affordable and only Nar (2 resources) is exhausted.
    @Test
    void spareInfantryMakeAResearchAffordable() {
        board.infantry(board.home, JOL, 4);
        StrategyCardRules.expectResearch(board.context(NOW), 4);
        AiPrompt list = prompt("list", PromptSource.AI_THREAD, NOW + 100, "FFCC_jolnar_getTech_gd");

        assertThat(pressed(StrategyCardRules.chooseTechnology(board.context(NOW + 200, list))))
                .isEqualTo("FFCC_jolnar_getTech_gd");

        AiPrompt payment = prompt(
                "payment",
                PromptSource.AI_THREAD,
                NOW + 300,
                List.of("spend_jol_restech", "spend_nar_restech", AGENT_BUTTON, PaymentRules.TECHNOLOGY_DONE),
                List.of("Jol", "Nar", "Use Doctor Sucaban", "Done Exhausting Planets"));
        assertThat(pressed(DoctorSucabanRules.next(board.context(NOW + 400, payment))))
                .isEqualTo(AGENT_BUTTON);
        assertThat(pressed(PaymentRules.pay(board.context(NOW + 500, payment)))).isEqualTo("spend_nar_restech");
    }

    @Test
    void withoutSpareInfantryTheSameResearchIsUnaffordable() {
        StrategyCardRules.expectResearch(board.context(NOW), 4);
        AiPrompt list = prompt("list", PromptSource.AI_THREAD, NOW + 100, "FFCC_jolnar_getTech_gd");

        assertThat(StrategyCardRules.chooseTechnology(board.context(NOW + 200, list)))
                .isEmpty();
    }

    private static String pressed(Optional<AiDecision> decision) {
        return decision.map(AiTestGame::pressedId).orElse("");
    }
}
