package ti4.ai.scoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiTestGame;
import ti4.ai.perception.PromptButton;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;
import ti4.testUtils.BaseTi4Test;

// Sardakk seed 20261127: in round five the seat qualified for Develop Weaponry (two unit upgrades) and Explore Deep
// Space (units in three systems without planets), scored Develop Weaponry, and never got Deep Space back once its ships
// moved. Unit upgrades are permanent, so humans score the board-state objective first and keep the tech one for later.
class DurableObjectivesLaterTest extends BaseTi4Test {

    private static final List<String> EMPTY_SYSTEMS = List.of("46", "47", "48");

    private AiTestGame test;
    private List<PromptButton> buttons;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setVp(10);
        test.game.setRound(5);
        test.aiIsActive("statusScoring");
        test.nekroHome();
        test.nekro.addTech("dd2");
        test.nekro.addTech("cv2");
        List<String> beside = MapPositionMapper.getAdjacentTilePositions(AiTestGame.HOME).stream()
                .filter(position -> !"x".equals(position) && test.game.getTileByPosition(position) == null)
                .toList();
        for (int index = 0; index < EMPTY_SYSTEMS.size(); index++) {
            Tile tile = test.place(EMPTY_SYSTEMS.get(index), beside.get(index));
            test.units(tile, "space", test.nekro, UnitType.Destroyer, 1);
        }
        // The durable objective is revealed first so that button order alone would pick it.
        test.game.getRevealedPublicObjectives().put("develop", 1);
        test.game.getRevealedPublicObjectives().put("deep_space", 2);
        buttons = List.of(scoringButton(0, 1), scoringButton(1, 2));
    }

    private static PromptButton scoringButton(int index, int number) {
        String id = "po_scoring_" + number;
        return new PromptButton(index, id, id, null, "Score " + number, false);
    }

    private String choice() {
        return ObjectivePolicy.bestScorablePublic(test.game, test.nekro, buttons)
                .orElseThrow()
                .objectiveId();
    }

    @Test
    void bothObjectivesQualify() {
        assertThat(ObjectivePolicy.scorablePublics(test.game, test.nekro))
                .containsExactlyInAnyOrder("develop", "deep_space");
    }

    @Test
    void scoresTheBoardStateObjectiveAndSavesTheTechOne() {
        assertThat(choice()).isEqualTo("deep_space");
    }

    @Test
    void withoutTheExperimentButtonOrderDecides() {
        AiExperiments.disable(test.nekro, Set.of(AiExperiments.Experiment.DURABLE_OBJECTIVES_LATER));

        assertThat(choice()).isEqualTo("develop");
    }

    @Test
    void victoryPointsStillComeFirst() {
        test.nekro.addTech("ws");
        test.game.getRevealedPublicObjectives().put("revolutionize", 3);
        buttons = List.of(scoringButton(0, 1), scoringButton(1, 2), scoringButton(2, 3));

        assertThat(choice()).isEqualTo("revolutionize");
    }

    @Test
    void techTokenAndTradeGoodObjectivesAreDurable() {
        assertThat(List.of(
                        "develop",
                        "diversify",
                        "revolutionize",
                        "master_science",
                        "lead",
                        "galvanize",
                        "trade_routes",
                        "centralize_trade"))
                .allMatch(ObjectiveCatalog::isDurable);
        assertThat(List.of("deep_space", "expand_borders", "corner", "intimidate", "monument"))
                .noneMatch(ObjectiveCatalog::isDurable);
    }
}
