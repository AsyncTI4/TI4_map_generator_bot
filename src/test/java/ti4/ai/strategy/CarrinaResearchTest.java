package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.AiTestGame.HOME;
import static ti4.ai.AiTestGame.NOW;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.component.FactionKits;
import ti4.ai.deepwrought.DoctorCarrina;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// An AI Deepwrought lends Doctor Carrina to an AI that is one prerequisite short of a clearly better technology.
class CarrinaResearchTest extends BaseTi4Test {

    private AiTestGame test;
    private Player deepwrought;
    private Player researcher;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        researcher = test.sol;
        Tile lodor = test.place("26", HOME);
        researcher.addPlanet("lodor");
        test.units(lodor, "lodor", researcher, UnitType.Infantry, 1);
        deepwrought = test.addSeat("7100000555555555", "deepwrought", "red");
        deepwrought.addLeader("deepwroughtagent");
    }

    @Test
    void helpsOnlyWhileTheAgentIsReadyAndCanCoexistSomewhere() {
        assertThat(DoctorCarrina.helps(test.game, researcher)).isTrue();
        assertThat(DoctorCarrina.helps(test.game, deepwrought)).isFalse();

        researcher.removePlanet("lodor");
        assertThat(DoctorCarrina.helps(test.game, researcher)).isFalse();
        researcher.addPlanet("lodor");
        deepwrought.getLeader("deepwroughtagent").orElseThrow().setExhausted(true);
        assertThat(DoctorCarrina.helps(test.game, researcher)).isFalse();
    }

    // Hyper Metabolism needs two green technologies and Sol owns one; Integrated Economy needs three yellow ones.
    @Test
    void coversExactlyOneMissingPrerequisite() {
        assertThat(PrerequisiteSkips.oneShort(test.game, researcher, "hm")).isTrue();
        assertThat(PrerequisiteSkips.oneShort(test.game, researcher, "ie")).isFalse();
        assertThat(PrerequisiteSkips.oneShort(test.game, researcher, "nm")).isFalse();
    }

    @Test
    void theAgentGoesToTheResearcherWhoAskedAndToNobodyElse() {
        AiPrompt offer = AiTestGame.prompt("agent", PromptSource.AI_THREAD, NOW, "getAgentSelection_deepwroughtagent");
        assertThat(choose(offer)).isEmpty();

        DoctorCarrina.request(test.game, researcher);
        assertThat(choose(offer)).isEqualTo("getAgentSelection_deepwroughtagent");
        AiPrompt targets = AiTestGame.prompt(
                "targets",
                PromptSource.AI_THREAD,
                NOW,
                "FFCC_deepwrought_exhaustAgent_deepwroughtagent_nekro",
                "FFCC_deepwrought_exhaustAgent_deepwroughtagent_sol");
        assertThat(choose(targets)).isEqualTo("FFCC_deepwrought_exhaustAgent_deepwroughtagent_sol");
        assertThat(choose(offer)).isEmpty();
    }

    private String choose(AiPrompt prompt) {
        return FactionKits.choose(test.contextFor(deepwrought, Set.of(), NOW, prompt))
                .map(AiTestGame::pressedId)
                .orElse("");
    }
}
