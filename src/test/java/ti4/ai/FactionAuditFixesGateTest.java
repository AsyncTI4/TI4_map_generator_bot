package ti4.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.FlagshipRating;
import ti4.ai.expedition.BreakthroughValue;
import ti4.ai.jolnar.Analytical;
import ti4.ai.l1z1x.HelmsmanPlan;
import ti4.ai.l1z1x.HelmsmanRules;
import ti4.ai.promissory.NoteGiving;
import ti4.ai.strategy.StrategyCardRules;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// FACTION_AUDIT_FIXES gates every AI change made after the faction audit (a947afa2eb..f86e195093). A control seat in
// an A/B game has it switched off and must behave as it did before those changes; these checks pin a few
// representative gate sites to their pre-audit values.
class FactionAuditFixesGateTest extends BaseTi4Test {

    private static final Set<Experiment> AUDIT_FIXES = Set.of(Experiment.FACTION_AUDIT_FIXES);

    private AiTestGame test;
    private Player jolnar;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        jolnar = test.addSeat(AiTestGame.SECOND_AI_ID, "jolnar", "purple");
    }

    @Test
    void theFlagIsOnByDefault() {
        assertThat(AiExperiments.auditFixes(jolnar)).isTrue();
        assertThat(AiExperiments.offByDefault()).doesNotContain(Experiment.FACTION_AUDIT_FIXES);
    }

    // The audit moved the J.N.S. Hylarim from B tier (0.6) to A tier (0.8).
    @Test
    void theHylarimIsBTierAgainWithTheFlagOff() {
        assertThat(FlagshipRating.of(jolnar)).isCloseTo(0.8, within(1e-9));

        AiExperiments.disable(jolnar, AUDIT_FIXES);

        assertThat(FlagshipRating.of(jolnar)).isCloseTo(0.6, within(1e-9));
    }

    // Brilliant made following Technology free for Jol-Nar; before, it cost the usual 4 resources.
    @Test
    void followingTechnologyCostsFourAgainWithTheFlagOff() {
        assertThat(StrategyCardRules.followTechCost(jolnar)).isZero();

        AiExperiments.disable(jolnar, AUDIT_FIXES);

        assertThat(StrategyCardRules.followTechCost(jolnar)).isEqualTo(4);
    }

    @Test
    void analyticalWaivesNothingWithTheFlagOff() {
        assertThat(Analytical.waivesOne(jolnar, Mapper.getTech("hm"))).isTrue();

        AiExperiments.disable(jolnar, AUDIT_FIXES);

        assertThat(Analytical.waivesOne(jolnar, Mapper.getTech("hm"))).isFalse();
    }

    // N'orr Supremacy got its own value (above the priority floor) after the audit; before, Sardakk's breakthrough
    // fell back to the win-rate table, well below that floor.
    @Test
    void sardakkBreakthroughFallsBackToTheTableWithTheFlagOff() {
        Player sardakk = test.addSeat("200000000000000011", "sardakk", "orange");
        sardakk.addBreakthrough("sardakkbt");
        double withFixes = BreakthroughValue.of(test.game, sardakk);

        AiExperiments.disable(sardakk, AUDIT_FIXES);
        double before = BreakthroughValue.of(test.game, sardakk);

        assertThat(withFixes).isGreaterThan(BreakthroughValue.PRIORITY_FLOOR);
        assertThat(before).isLessThan(BreakthroughValue.PRIORITY_FLOOR).isGreaterThan(0);
    }

    @Test
    void theHelmsmanIsNeverReadyWithTheFlagOff() {
        Player l1z1x = test.addSeat("200000000000000012", "l1z1x", "red");
        l1z1x.unsafeGetLeader(HelmsmanPlan.HERO).setLocked(false);
        assertThat(HelmsmanRules.ready(l1z1x)).isTrue();

        AiExperiments.disable(l1z1x, AUDIT_FIXES);

        assertThat(HelmsmanRules.ready(l1z1x)).isFalse();
    }

    // The audit made the seller keep its own War Funding back for paid combat-window sales; before, it was given away
    // like any other faction note.
    @Test
    void warFundingIsNotWithheldWithTheFlagOff() {
        Player letnev = test.addSeat("200000000000000013", "letnev", "green");
        letnev.addOwnedPromissoryNoteByID(NoteGiving.WAR_FUNDING);
        letnev.setPromissoryNote(NoteGiving.WAR_FUNDING);
        assertThat(NoteGiving.withheld(letnev, NoteGiving.WAR_FUNDING)).isTrue();

        AiExperiments.disable(letnev, AUDIT_FIXES);

        assertThat(NoteGiving.withheld(letnev, NoteGiving.WAR_FUNDING)).isFalse();
    }

    // The flag is read per seat: switching it off for one seat leaves the others on.
    @Test
    void switchingItOffForOneSeatLeavesTheOthersOn() {
        AiExperiments.disable(test.nekro, AUDIT_FIXES);

        assertThat(AiExperiments.auditFixes(test.nekro)).isFalse();
        assertThat(FlagshipRating.of(jolnar)).isCloseTo(0.8, within(1e-9));
    }
}
