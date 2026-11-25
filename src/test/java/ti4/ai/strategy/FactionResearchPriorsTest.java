package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

// FACTION_RESEARCH_PRIORS switches on the research tables for L1Z1X, Naalu, Jol-Nar, Yin, Winnu and Nekro, and the
// nudge on techs Nekro copies. The five older tables (Sol, Hacan, Xxcha, Sardakk, Letnev) stay on either way.
class FactionResearchPriorsTest extends BaseTi4Test {

    private AiTestGame test;
    private Player jolnar;
    private Player sol;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        jolnar = test.addSeat("200000000000000011", "jolnar", "blue");
        sol = test.addSeat("200000000000000012", "sol", "green");
    }

    @Test
    void usesTheNewTablesWhileTheFlagIsOn() {
        assertThat(ResearchPrior.nudge(jolnar, "ers")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.nudge(test.nekro, "gd")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.copyNudge(test.nekro, "gd")).isEqualTo(ResearchPrior.WEIGHT);
    }

    @Test
    void dropsOnlyTheNewTablesWhenTheFlagIsOff() {
        AiExperiments.disable(jolnar, Set.of(Experiment.FACTION_RESEARCH_PRIORS));
        AiExperiments.disable(test.nekro, Set.of(Experiment.FACTION_RESEARCH_PRIORS));
        AiExperiments.disable(sol, Set.of(Experiment.FACTION_RESEARCH_PRIORS));

        assertThat(ResearchPrior.nudge(jolnar, "ers")).isZero();
        assertThat(ResearchPrior.nudge(test.nekro, "gd")).isZero();
        assertThat(ResearchPrior.copyNudge(test.nekro, "gd")).isZero();
        assertThat(ResearchPrior.nudge(sol, "ac2")).isEqualTo(ResearchPrior.WEIGHT);
        assertThat(ResearchPrior.copyNudge(sol, "ac2")).isZero();
    }
}
