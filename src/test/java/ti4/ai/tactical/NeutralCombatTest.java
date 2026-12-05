package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.pressedId;
import static ti4.ai.AiTestGame.prompt;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Neutral units in the Fracture never press their own buttons; the next AI seat (the roller) does. Self-play aiab9921a
// round 7: a Letnev fleet fired Assault Cannon into Styx. The engine showed the neutral units the
// buttons to destroy one of their non-fighter ships (dummyPlayerSpoofneutral_assignHits_frac4_1_dd_...), but nobody
// pressed them, so the neutral garrison fought at full strength while StrikeEvaluator had already removed the
// destroyer. The AI seat that rolls for the neutral units now picks the cheapest ship and closes the prompt.
class NeutralCombatTest extends BaseTi4Test {

    private static final String LETNEV_AI_ID = "7100000555555555";

    private AiTestGame test;
    private Player letnev;
    private Player neutral;
    private String position;

    @BeforeEach
    void setUp() {
        test = AiTestGame.withSolAi();
        test.nekroHome();
        letnev = test.addSeat(LETNEV_AI_ID, "letnev", "red");
        letnev.addTech("asc");
        neutral = test.game.getNeutral();
        position = AiTestGame.neighbourOf(AiTestGame.HOME);
        Tile styx = test.place("26", position);
        test.units(styx, "space", neutral, UnitType.Dreadnought, 2);
        test.units(styx, "space", neutral, UnitType.Destroyer, 1);
        test.units(styx, "space", letnev, UnitType.Dreadnought, 3);
        test.isActive(letnev, "action");
    }

    private String lossButton(String unit) {
        return "dummyPlayerSpoofneutral_assignHits_" + position + "_1_" + unit + "_" + neutral.getColor();
    }

    private AiPrompt assaultCannonPrompt() {
        return prompt(
                "assault-cannon",
                PromptSource.COMBAT_THREAD,
                NOW,
                lossButton("dn"),
                lossButton("dd"),
                "dummyPlayerSpoofneutral_assignHits_" + position + "_AllShips",
                "deleteButtons");
    }

    private Player roller() {
        return NeutralCombat.roller(test.game, letnev).orElseThrow();
    }

    @Test
    void theRollerDestroysTheNeutralDestroyerAndClosesThePrompt() {
        test.game.setStoredValue(neutral.getFaction() + "latestAssignHits", "assaultcannoncombat");
        AiPrompt loss = assaultCannonPrompt();

        AiDecision first =
                CombatRules.next(test.contextFor(roller(), Set.of(), NOW, loss)).orElseThrow();
        assertThat(pressedId(first)).isEqualTo(lossButton("dd"));

        AiDecision second =
                CombatRules.next(test.contextFor(roller(), Set.of(), NOW, loss)).orElseThrow();
        assertThat(pressedId(second)).isEqualTo("deleteButtons");
    }

    // The attacker itself only stands in for the neutral units after the grace period, as with the neutral dice.
    @Test
    void theAttackerStandsInOnlyAfterTheGrace() {
        test.game.setStoredValue(neutral.getFaction() + "latestAssignHits", "assaultcannoncombat");
        AiPrompt loss = assaultCannonPrompt();

        assertThat(CombatRules.next(test.contextFor(letnev, Set.of(), NOW, loss))
                        .filter(AiDecision.Press.class::isInstance))
                .isEmpty();
        AiDecision late = CombatRules.next(test.contextFor(letnev, Set.of(), NOW + CombatRules.ROLL_GRACE_MILLIS, loss))
                .orElseThrow();
        assertThat(pressedId(late)).isEqualTo(lossButton("dd"));
    }

    // Other single-unit prompts for the neutral units (not a forced ship loss) are left alone.
    @Test
    void ignoresSingleUnitButtonsWithoutAForcedShipLoss() {
        test.game.setStoredValue(neutral.getFaction() + "latestAssignHits", "combat");

        assertThat(CombatRules.next(test.contextFor(roller(), Set.of(), NOW, assaultCannonPrompt()))
                        .filter(AiDecision.Press.class::isInstance))
                .isEmpty();
    }

    // Bombardment hits on the neutral units arrive in the main channel (not the combat thread) as a dummy auto-assign
    // button. Nobody pressed it, so the landing went in against the full garrison while StrikeEvaluator counted the
    // bombardment kills. The roller now assigns them.
    @Test
    void theRollerAssignsBombardmentHitsOnTheNeutralGarrison() {
        test.game.setActiveSystem(position);
        test.units(test.game.getTileByPosition(position), "lodor", neutral, UnitType.Infantry, 3);
        String assign = "dummyPlayerSpoofneutral_autoAssignGroundHits_lodor_1";
        AiPrompt hits = prompt(
                "bombardment", PromptSource.PUBLIC, NOW, assign, "getDamageButtons_" + position + "_bombardment");

        AiDecision decision =
                CombatRules.next(test.contextFor(roller(), Set.of(), NOW, hits)).orElseThrow();
        assertThat(pressedId(decision)).isEqualTo(assign);
    }

    @Test
    void leavesBombardmentHitsOutsideTheActiveSystemAlone() {
        test.units(test.game.getTileByPosition(position), "lodor", neutral, UnitType.Infantry, 3);
        test.game.setActiveSystem("");
        AiPrompt hits = prompt(
                "bombardment",
                PromptSource.PUBLIC,
                NOW,
                "dummyPlayerSpoofneutral_autoAssignGroundHits_lodor_1",
                "getDamageButtons_" + position + "_bombardment");

        assertThat(CombatRules.next(test.contextFor(roller(), Set.of(), NOW, hits))
                        .filter(AiDecision.Press.class::isInstance))
                .isEmpty();
    }
}
