package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.tech.ListTechService;
import ti4.testUtils.BaseTi4Test;

// The research plan routes towards Quantum Datahub Node (Hacan) and Yin Spinner (Yin): faction technologies with
// two or three prerequisites, which the one-step stepping-stone value alone never reached. The audit of 80 self-play
// games had Hacan research Quantum Datahub Node in 0 of 32 games (69% of human games) and Yin research Yin Spinner in
// 19% (87% of human games). The test table is round 2 of a ten point game, so five researches are left.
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

    // Quantum Datahub Node needs three yellow technologies (YYY). Hacan starts with Sarween Tools, so the route is two
    // yellow fillers and then the Node itself.
    @Test
    void hacanPlansTwoYellowFillersAndThenQuantumDatahubNode() {
        ResearchPlan plan = ResearchPlan.of(test.game, hacan);

        assertThat(plan.goals()).anySatisfy(goal -> {
            assertThat(goal.id()).isEqualTo(ResearchPlan.FACTION_TECH_REASON + "qdn");
            assertThat(goal.status()).isEqualTo(ResearchPlan.Status.FEASIBLE);
            assertThat(goal.needed()).isEqualTo(3);
        });
        List<String> path = plan.steps().stream().map(ResearchPlan.Step::alias).toList();
        assertThat(path).hasSize(3).last().isEqualTo("qdn");
        assertThat(path.subList(0, 2))
                .allSatisfy(
                        alias -> assertThat(Mapper.getTech(alias).getTypes()).contains(TechnologyType.CYBERNETIC));
        assertThat(ListTechService.isTechResearchable(Mapper.getTech(plan.next()), hacan))
                .isTrue();
    }

    // With three yellow technologies the Node is researchable. Before the fix it was valued 1.0 (half the default
    // faction technology), so Sling Relay, a plain 2.5 blue technology, beat it.
    @Test
    void aResearchableQuantumDatahubNodeBeatsAMiddlingTechnology() {
        hacan.addTech("sdn");
        hacan.addTech("gls");
        assertThat(ListTechService.isTechResearchable(Mapper.getTech("qdn"), hacan))
                .isTrue();

        assertThat(ResearchPolicy.baseValue(Mapper.getTech("qdn"))).isEqualTo(3.0);
        assertThat(ResearchPlan.of(test.game, hacan).next()).isEqualTo("qdn");
        assertThat(ResearchPolicy.best(test.game, hacan, List.of("qdn", "sr"))).hasValue("qdn");
    }

    @Test
    void aResearchedFactionTechnologyLeavesThePlan() {
        hacan.addTech("qdn");

        assertThat(ResearchPlan.of(test.game, hacan).goals())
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
