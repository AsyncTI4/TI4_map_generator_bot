package ti4.ai.l1z1x;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.NOW;
import static ti4.ai.AiTestGame.pressedId;
import static ti4.ai.AiTestGame.prompt;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiDecision;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.tactical.TacticalRules;
import ti4.game.Tile;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// tirules2 Assimilate I: a space dock placed by Assimilate during a tactical action may produce in that action's
// Production step. The bot posts an owned "Build in This System" button in the combat thread once the swap is done
// (ButtonHelperModifyUnits.infiltratePlanet). The AI must assimilate before it concludes the action, wait for that
// button rather than conclude in the tick after the swap, and build from the new dock.
class AssimilateProductionTest extends BaseTi4Test {

    private static final String LODOR = "lodor";
    private static final String DONE = "FFCC_nekro_doneWithTacticalAction";
    private static final String ASSIMILATE = "FFCC_nekro_assimilate_" + LODOR;

    private AiTestGame test;
    private Tile lodor;
    private String build;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.nekroHome();
        test.nekro.addAbility(AssimilateRules.ABILITY);
        lodor = test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        build = "FFCC_nekro_tacticalActionBuild_" + lodor.getPosition();
        // The ground combat on Lodor is over: Sol's structures are left, its ground forces are gone.
        test.units(lodor, LODOR, test.sol, UnitType.Pds, 1);
        test.units(lodor, LODOR, test.sol, UnitType.Spacedock, 1);
        test.units(lodor, LODOR, test.nekro, UnitType.Infantry, 2);
        test.units(lodor, "space", test.nekro, UnitType.Carrier, 1);
        test.nekro.addPlanet(LODOR);
        test.nekro.exhaustPlanet(LODOR);
        test.nekro.setTg(6);
        test.nekro.setFleetCC(5);
        test.aiIsActive("action");
        test.game.setStoredValue("currentActionSummarynekro", " Activated " + lodor.getPosition() + " (Lodor).");
        test.game.setActiveSystem(lodor.getPosition());
    }

    // The "Landed troops" message with the conclude button, posted before the ground combat.
    private static AiPrompt landed() {
        return prompt("landed", PromptSource.PUBLIC, NOW - 500, DONE);
    }

    private static AiPrompt assimilatePrompt() {
        return prompt("assimilate", PromptSource.COMBAT_THREAD, NOW - 400, ASSIMILATE);
    }

    private AiPrompt dockBuildPrompt() {
        return prompt("dockBuild", PromptSource.COMBAT_THREAD, NOW + 1500, build);
    }

    private void swapStructures() {
        lodor.removeUnit(LODOR, Units.getUnitKey(UnitType.Pds, test.sol.getColor()), 1);
        lodor.removeUnit(LODOR, Units.getUnitKey(UnitType.Spacedock, test.sol.getColor()), 1);
        test.units(lodor, LODOR, test.nekro, UnitType.Pds, 1);
        test.units(lodor, LODOR, test.nekro, UnitType.Spacedock, 1);
    }

    private Optional<AiDecision> continueAt(long now, AiPrompt... prompts) {
        return TacticalRules.continueAction(test.contextAt(now, prompts));
    }

    @Test
    void theActionIsNotConcludedBeforeAssimilateIsOffered() {
        // The combat thread's Assimilate button has not reached the seat yet; concluding now would forfeit it.
        assertThat(continueAt(NOW, landed())).containsInstanceOf(AiDecision.Wait.class);
    }

    @Test
    void aMissingAssimilateButtonStopsHoldingTheActionAfterTheGraceWindow() {
        assertThat(continueAt(NOW, landed())).containsInstanceOf(AiDecision.Wait.class);

        assertThat(continueAt(NOW + AssimilateRules.GRACE_MILLIS, landed()).map(AiTestGame::pressedId))
                .contains(DONE);
    }

    @Test
    void theAssimilatedDockBuildsInTheSameTacticalAction() {
        assertThat(AssimilateRules.next(test.contextAt(NOW, landed(), assimilatePrompt()))
                        .map(AiTestGame::pressedId))
                .contains(ASSIMILATE);
        swapStructures();
        assertThat(Helper.getProductionValue(test.nekro, test.game, lodor, false))
                .isGreaterThan(0);

        // The tick after the swap: the build button is still on its way, so the seat waits instead of concluding.
        assertThat(continueAt(NOW + 1000, landed())).containsInstanceOf(AiDecision.Wait.class);

        AiDecision decision =
                continueAt(NOW + 2000, landed(), dockBuildPrompt()).orElseThrow();
        assertThat(pressedId(decision)).isEqualTo(build);
        assertThat(TacticalRules.builtThisAction(test.contextAt(NOW + 2000))).isTrue();
    }

    @Test
    void aSecondBuildButtonIsNotPressedAfterBuilding() {
        AssimilateRules.next(test.contextAt(NOW, landed(), assimilatePrompt()));
        swapStructures();
        assertThat(pressedId(continueAt(NOW + 2000, landed(), dockBuildPrompt()).orElseThrow()))
                .isEqualTo(build);

        // The place prompt arrives and the seat finishes producing.
        assertThat(continueAt(NOW + 4000, landed(), placePrompt()).map(AiTestGame::pressedId))
                .contains(donePlacing());

        // Units placed and paid for; an older build button for the system is still on screen.
        AiPrompt older = prompt("olderBuild", PromptSource.PUBLIC, NOW - 600, build);
        assertThat(continueAt(NOW + 9000, landed(), older).map(AiTestGame::pressedId))
                .contains(DONE);
    }

    @Test
    void theBuildButtonJustPressedDoesNotConcludeTheAction() {
        AssimilateRules.next(test.contextAt(NOW, landed(), assimilatePrompt()));
        swapStructures();
        assertThat(pressedId(continueAt(NOW + 2000, landed(), dockBuildPrompt()).orElseThrow()))
                .isEqualTo(build);

        // The next tick: the engine's queued sends have not landed, so the pressed build button is still visible and
        // no Done Producing prompt has arrived. Concluding now would lose the production.
        assertThat(continueAt(NOW + 3500, landed(), dockBuildPrompt())).containsInstanceOf(AiDecision.Wait.class);
    }

    @Test
    void aBuildThatNeverOpensItsPlacePromptStopsHoldingTheAction() {
        AssimilateRules.next(test.contextAt(NOW, landed(), assimilatePrompt()));
        swapStructures();
        continueAt(NOW + 2000, landed(), dockBuildPrompt());

        assertThat(continueAt(NOW + 2000 + 60_000, landed(), dockBuildPrompt()).map(AiTestGame::pressedId))
                .contains(DONE);
    }

    private String donePlacing() {
        return "FFCC_nekro_deleteButtons_tacticalAction_" + lodor.getPosition();
    }

    private AiPrompt placePrompt() {
        return prompt(
                "place",
                PromptSource.COMBAT_THREAD,
                NOW + 3000,
                List.of(donePlacing()),
                List.of("Done Producing Units"));
    }

    @Test
    void withoutAssimilateTheActionConcludesAtOnce() {
        test.nekro.removeAbility(AssimilateRules.ABILITY);

        assertThat(continueAt(NOW, landed()).map(AiTestGame::pressedId)).contains(DONE);
    }
}
