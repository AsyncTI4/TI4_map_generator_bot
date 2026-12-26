package ti4.ai.l1z1x;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Assimilate (L1Z1X): "When you gain control of a planet, replace each PDS and space dock that is on that planet with
// a matching unit from your reinforcements." tirules2 (docs/rules/factions/l1z1x.md, Assimilate IV) says the swap is
// mandatory, so the seat always presses the bot's button, but only once the ground combat is won: pressing it while
// the defender still has ground forces would hand the structures over before control changes.
class AssimilateRulesTest extends BaseTi4Test {

    private static final String LODOR = "lodor";
    private static final String BUTTON = "FFCC_nekro_assimilate_" + LODOR;

    private AiTestGame test;
    private Tile lodor;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.nekroHome();
        test.nekro.addAbility(AssimilateRules.ABILITY);
        lodor = test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.units(lodor, LODOR, test.sol, UnitType.Pds, 1);
        test.units(lodor, LODOR, test.sol, UnitType.Spacedock, 1);
        test.units(lodor, LODOR, test.nekro, UnitType.Infantry, 2);
        test.nekro.addPlanet(LODOR);
        test.aiIsActive("action");
    }

    private static AiPrompt combatStart() {
        return prompt("groundCombat", PromptSource.COMBAT_THREAD, NOW, "combatRoll_x_lodor", BUTTON);
    }

    private Optional<AiDecision> next() {
        return AssimilateRules.next(test.context(combatStart()));
    }

    @Test
    void assimilatesTheStructuresOnAPlanetItWon() {
        assertThat(next().map(AiTestGame::pressedId)).contains(BUTTON);
    }

    @Test
    void waitsWhileTheDefenderStillHasGroundForces() {
        test.units(lodor, LODOR, test.sol, UnitType.Infantry, 1);

        assertThat(next()).isEmpty();
    }

    @Test
    void doesNothingAfterLosingTheGroundCombat() {
        lodor.removeUnit(LODOR, ti4.helpers.Units.getUnitKey(UnitType.Infantry, test.nekro.getColor()), 2);

        assertThat(next()).isEmpty();
    }

    @Test
    void doesNothingOnceTheStructuresAreGone() {
        lodor.removeUnit(LODOR, ti4.helpers.Units.getUnitKey(UnitType.Pds, test.sol.getColor()), 1);
        lodor.removeUnit(LODOR, ti4.helpers.Units.getUnitKey(UnitType.Spacedock, test.sol.getColor()), 1);

        assertThat(next()).isEmpty();
    }

    // The bot's handler adds the docks regardless of the unit cap; with every dock on the board the seat leaves the
    // button alone rather than place a fourth one (Assimilate IV: not forced without reinforcements).
    @Test
    void leavesTheButtonAloneWithoutADockInReinforcements() {
        Tile far = test.place("27", "302");
        test.units(far, "newalbion", test.nekro, UnitType.Spacedock, 2);

        assertThat(next()).isEmpty();
    }

    @Test
    void needsTheAbility() {
        test.nekro.removeAbility(AssimilateRules.ABILITY);

        assertThat(next()).isEmpty();
    }
}
