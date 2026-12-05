package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.service.tech.ListTechService;
import ti4.testUtils.BaseTi4Test;

// The research plan routes towards Yin Spinner (Yin): a faction technology with two prerequisites, which the one-step
// stepping-stone value alone never reached. The audit of 80 self-play games had Yin research Yin Spinner in 19% (87% of
// human games). Quantum Datahub Node (Hacan) is not forced: it keeps the value from the expert technology list and no
// route. The test table is round 2 of a ten point game, so five researches are left.
class FactionTechRouteTest extends BaseTi4Test {

    private static final String YIN_ASCENDANT = "yinbt";
    private static final String BROTHER_OMAR = "yincommander";

    private AiTestGame test;
    private Player hacan;
    private Player yin;

    @BeforeEach
    void setUp() {
        ResearchPlan.forgetAll();
        test = new AiTestGame();
        hacan = test.addSeat(AiTestGame.SECOND_AI_ID, "hacan", "yellow");
        yin = test.addSeat("yin-test-user", "yin", "green");
    }

    @AfterEach
    void tearDown() {
        ResearchPlan.forgetAll();
    }

    // Quantum Datahub Node is left to the ordinary research value, at the expert list value of 1.0.
    @Test
    void quantumDatahubNodeIsNotRouted() {
        assertThat(ResearchPolicy.baseValue(Mapper.getTech("qdn"))).isEqualTo(1.0);
        assertThat(ResearchPlan.of(test.game, hacan).goals())
                .noneMatch(goal -> goal.id().equals(ResearchPlan.FACTION_TECH_REASON + "qdn"));
    }

    @Test
    void aResearchedFactionTechnologyLeavesThePlan() {
        yin.addTech("yso");

        assertThat(ResearchPlan.of(test.game, yin).goals())
                .noneMatch(goal -> goal.id().startsWith(ResearchPlan.FACTION_TECH_REASON));
    }

    // Yin starts with only Sarween Tools (yellow), and Yin Spinner needs two green technologies (GG): two green
    // fillers and then the Spinner.
    @Test
    void aFreshYinNeedsTwoGreenFillers() {
        assertThat(spinnerResearches()).isEqualTo(3);
    }

    // Yin Ascendant gives a yellow-green synergy, so Sarween Tools counts as one of the two greens.
    @Test
    void yinAscendantsSynergyCountsSarweenToolsAsGreen() {
        unlockYinAscendant();

        assertThat(spinnerResearches()).isEqualTo(2);
    }

    // Brother Omar "satisfies a green technology prerequisite" while unlocked.
    @Test
    void brotherOmarSatisfiesOneGreenPrerequisite() {
        unlockBrotherOmar();

        assertThat(spinnerResearches()).isEqualTo(2);
    }

    // Both together remove every prerequisite: the bot offers Yin Spinner straight away, and the plan says the next
    // research is the Spinner, which then beats Antimass Deflectors and Neural Motivator.
    @Test
    void synergyAndBrotherOmarTogetherMakeYinSpinnerResearchableNow() {
        unlockYinAscendant();
        unlockBrotherOmar();

        assertThat(spinnerResearches()).isEqualTo(1);
        assertThat(ListTechService.isTechResearchable(Mapper.getTech("yso"), yin))
                .isTrue();
        assertThat(ResearchPlan.of(test.game, yin).next()).isEqualTo("yso");
        assertThat(ResearchPolicy.best(test.game, yin, List.of("yso", "amd", "nm")))
                .hasValue("yso");
    }

    // A fresh Yin's first green technology is the first step towards the Spinner, which the plan bonus lifts over
    // Antimass Deflectors (worth slightly more on its own).
    @Test
    void aFreshYinTakesAGreenStepTowardsTheSpinner() {
        assertThat(ResearchPolicy.researchValue(test.game, yin, "amd"))
                .isGreaterThan(ResearchPolicy.researchValue(test.game, yin, "nm"));

        assertThat(ResearchPolicy.best(test.game, yin, List.of("amd", "nm"))).hasValue("nm");
    }

    // Unlocking Brother Omar changes the routes, so the cached plan must not survive it.
    @Test
    void unlockingBrotherOmarChangesThePlan() {
        ResearchPlan before = ResearchPlan.of(test.game, yin);

        unlockBrotherOmar();
        ResearchPlan after = ResearchPlan.of(test.game, yin);

        assertThat(after.changedParts(before)).containsExactly("brother omar");
    }

    private int spinnerResearches() {
        return ResearchPlan.of(test.game, yin).goals().stream()
                .filter(goal -> goal.id().equals(ResearchPlan.FACTION_TECH_REASON + "yso"))
                .findFirst()
                .orElseThrow()
                .needed();
    }

    private void unlockYinAscendant() {
        yin.addBreakthrough(YIN_ASCENDANT);
        yin.setBreakthroughUnlocked(YIN_ASCENDANT, true);
    }

    private void unlockBrotherOmar() {
        yin.unsafeGetLeader(BROTHER_OMAR).setLocked(false);
    }
}
