package ti4.ai.l1z1x;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.ai.tactical.TacticalRules;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// I48S (the L1Z1X agent): "After a player activates a system: exhaust this card to allow that player to replace 1 of
// their infantry in the active system with 1 mech from their reinforcements." It refreshes every round, so the seat
// spends it on its own activation, typically when it activates its home system to build. The rules gate on the
// leader, not on the faction, so the Nekro test seat stands in for L1Z1X here.
class I48sRulesTest extends BaseTi4Test {

    private static final String OFFER = "FFCC_nekro_exhaustAgent_l1z1xagent_" + AiTestGame.HOME + "_mordaiii";

    private AiTestGame test;
    private Tile home;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        home = test.nekroHome();
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 2);
        test.aiIsActive("action");
        test.game.setActiveSystem(AiTestGame.HOME);
        test.nekro.addLeader(I48sRules.AGENT);
        test.nekro.setTacticalCC(3);
    }

    private static AiPrompt offer(String... ids) {
        return prompt("i48s", PromptSource.PUBLIC, NOW, ids);
    }

    private Optional<AiDecision> next(AiPrompt... prompts) {
        return I48sRules.next(test.context(prompts));
    }

    private static String pressed(Optional<AiDecision> decision) {
        return decision.map(AiTestGame::pressedId).orElse("");
    }

    @Test
    void turnsAnInfantryIntoAMechWhenActivatingHome() {
        assertThat(pressed(next(offer(OFFER)))).isEqualTo(OFFER);
    }

    @Test
    void doesNothingWithTheAgentExhausted() {
        test.nekro.getLeader(I48sRules.AGENT).orElseThrow().setExhausted(true);

        assertThat(next(offer(OFFER))).isEmpty();
    }

    // The swap takes a mech from reinforcements; with every mech on the board there is nothing to place.
    @Test
    void doesNothingWithEveryMechOnTheBoard() {
        test.units(home, "mordaiii", test.nekro, UnitType.Mech, 4);

        assertThat(next(offer(OFFER))).isEmpty();
    }

    // LRR: the agent only replaces infantry in the active system, so an older offer for another system is stale.
    @Test
    void ignoresAnOfferForASystemThatIsNotActive() {
        test.game.setActiveSystem(AiTestGame.neighbourOf(AiTestGame.HOME));

        assertThat(next(offer(OFFER))).isEmpty();
    }

    @Test
    void waitsForItsOwnTurn() {
        test.isActive(test.sol, "action");

        assertThat(next(offer(OFFER))).isEmpty();
    }

    // The tactical plan carries both infantry off Mordai II, so converting one would break the plan's moves.
    @Test
    void keepsTheInfantryThePlanIsAboutToMove() {
        AiTurnContext context = test.context(offer(OFFER));
        TacticalRules.remember(
                context,
                new TacticalPlan(
                        Kind.EXPAND,
                        AiTestGame.neighbourOf(AiTestGame.HOME),
                        List.of(
                                new UnitMove(AiTestGame.HOME, "space", UnitType.Carrier, 1),
                                new UnitMove(AiTestGame.HOME, "mordaiii", UnitType.Infantry, 2)),
                        Map.of(),
                        3));

        assertThat(I48sRules.next(context)).isEmpty();
    }

    @Test
    void convertsTheInfantryThePlanLeavesBehind() {
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 1);
        AiTurnContext context = test.context(offer(OFFER));
        TacticalRules.remember(
                context,
                new TacticalPlan(
                        Kind.EXPAND,
                        AiTestGame.neighbourOf(AiTestGame.HOME),
                        List.of(new UnitMove(AiTestGame.HOME, "mordaiii", UnitType.Infantry, 2)),
                        Map.of(),
                        3));

        assertThat(pressed(I48sRules.next(context))).isEqualTo(OFFER);
    }

    @Test
    void neverPressesAnotherFactionsButton() {
        assertThat(next(offer("FFCC_sol_exhaustAgent_l1z1xagent_" + AiTestGame.HOME + "_mordaiii")))
                .isEmpty();
    }
}
