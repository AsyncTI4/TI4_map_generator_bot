package ti4.ai.l1z1x;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.prompt;

import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.tactical.CombatRules;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// When a defender loses its last ground force on a planet with structures, the bot gives it a Remove Structures
// button at the same time as the invader's Assimilate button. If an AI defender pressed it at once, the L1Z1X seat
// would lose the PDS and space dock Assimilate swaps for its own. The defender holds off while Assimilate can still
// happen, and removes as before once it is done, impossible or the grace window has passed.
class AssimilateRaceTest extends BaseTi4Test {

    private static final String LODOR = "lodor";
    private static final String REMOVE = "FFCC_sol_removeAllStructures_" + LODOR;
    private static final String ASSIMILATE = "FFCC_nekro_assimilate_" + LODOR;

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

    private static AiPrompt removePrompt() {
        return prompt("remove", PromptSource.COMBAT_THREAD, NOW, REMOVE, "deleteButtons");
    }

    private static AiPrompt assimilatePrompt() {
        return prompt("assimilate", PromptSource.COMBAT_THREAD, NOW, ASSIMILATE);
    }

    private Optional<String> defenderPress(long now) {
        return CombatRules.next(test.contextFor(test.sol, Set.of(), now, removePrompt()))
                .filter(AiDecision.Press.class::isInstance)
                .map(AiTestGame::pressedId);
    }

    @Test
    void defenderWaitsWhileTheInvaderCanStillAssimilate() {
        assertThat(defenderPress(NOW + 1000)).isEmpty();
    }

    // Order one: the L1Z1X seat assimilates first, then the defender clears up whatever is left.
    @Test
    void assimilateFirstThenTheDefenderRemoves() {
        assertThat(AssimilateRules.next(test.contextAt(NOW + 500, assimilatePrompt()))
                        .map(AiTestGame::pressedId))
                .contains(ASSIMILATE);
        lodor.removeUnit(LODOR, Units.getUnitKey(UnitType.Pds, test.sol.getColor()), 1);
        lodor.removeUnit(LODOR, Units.getUnitKey(UnitType.Spacedock, test.sol.getColor()), 1);
        test.units(lodor, LODOR, test.nekro, UnitType.Pds, 1);
        test.units(lodor, LODOR, test.nekro, UnitType.Spacedock, 1);

        assertThat(defenderPress(NOW + 1000)).contains(REMOVE);
    }

    // Order two: the defender is asked first; it holds off, and the L1Z1X seat still finds its structures to take.
    @Test
    void defenderAskedFirstLeavesTheStructuresForAssimilate() {
        assertThat(defenderPress(NOW + 200)).isEmpty();

        assertThat(AssimilateRules.next(test.contextAt(NOW + 500, assimilatePrompt()))
                        .map(AiTestGame::pressedId))
                .contains(ASSIMILATE);
    }

    @Test
    void defenderRemovesWhenAssimilateIsImpossible() {
        Tile far = test.place("27", "302");
        test.units(far, "newalbion", test.nekro, UnitType.Spacedock, 3);

        assertThat(defenderPress(NOW + 1000)).contains(REMOVE);
    }

    @Test
    void defenderRemovesWithoutAnAssimilatingInvader() {
        test.nekro.removeAbility(AssimilateRules.ABILITY);

        assertThat(defenderPress(NOW + 1000)).contains(REMOVE);
    }

    // A human L1Z1X may never press Assimilate; the defender must not stall forever.
    @Test
    void defenderRemovesOnceTheGraceWindowPasses() {
        assertThat(defenderPress(NOW + 200_000)).contains(REMOVE);
    }
}
