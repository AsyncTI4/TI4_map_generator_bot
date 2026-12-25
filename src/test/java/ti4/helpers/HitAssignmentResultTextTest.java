package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the hit assignment results in ButtonHelperModifyUnits moved to combat.assign.* keys. Each expected
 * value is the English string the code built before the move, written as the old expression.
 */
class HitAssignmentResultTextTest extends BaseTi4Test {

    private static final String P = "<:sol:1>";
    private static final String UNIT = "<:dreadnought:2>";
    private static final int[] COUNTS = {0, 1, 2, 3, 12};

    private static String en(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }

    private static String line(String key, int amount) {
        return en(Msg.of(key).with("count", Arg.count(amount)).with("unit", Arg.raw(UNIT)));
    }

    @Test
    void headersMatch() {
        for (int hits : COUNTS) {
            assertThat(en(Msg.of("combat.assign.header")
                            .with("player", Arg.raw(P))
                            .with("count", Arg.count(hits))))
                    .isEqualTo(P + " assigned " + (hits == 1 ? "the hit" : "hits") + " in the following way:");
            assertThat(en(Msg.of("combat.assign.summaryHeader").with("count", Arg.count(hits))))
                    .isEqualTo("The hit" + (hits == 1 ? "" : "s") + " would be assigned in the following way:");
        }
        assertThat(en(Msg.of("combat.assign.noHits").with("player", Arg.raw(P))))
                .isEqualTo(P + " suffered no hits:");
    }

    @Test
    void unitLinesMatch() {
        for (int min : COUNTS) {
            assertThat(line("combat.assign.sustained", min)).isEqualTo("Sustained " + min + ' ' + UNIT);
            assertThat(line("combat.assign.wouldSustain", min)).isEqualTo("Would sustain " + min + ' ' + UNIT);
            assertThat(line("combat.assign.destroyed", min)).isEqualTo("Destroyed " + min + ' ' + UNIT);
            assertThat(line("combat.assign.wouldDestroy", min)).isEqualTo("Would destroy " + min + ' ' + UNIT);
            assertThat(line("combat.assign.removed", min)).isEqualTo("Removed " + min + ' ' + UNIT);
            assertThat(line("combat.assign.wouldRemove", min)).isEqualTo("Would remove " + min + ' ' + UNIT);
            assertThat(line("combat.assign.madeSustained", min)).isEqualTo("Made " + min + ' ' + UNIT + " sustained");
            assertThat(line("combat.assign.booBoo", min)).isEqualTo(min + " " + UNIT + " got a boo boo 🤕");
            assertThat(en(Msg.of("combat.assign.valkyrieExoskeleton").with("count", Arg.count(min))))
                    .isEqualTo("Valkyrie Exoskeleton mech generated " + min + " hit" + (min == 1 ? "" : "s"));
            assertThat(en(Msg.of("combat.assign.destroyedMechs").with("count", Arg.count(min))))
                    .isEqualTo("Destroyed " + min + " mech" + (min == 1 ? "" : "s"));
        }
        assertThat(line("combat.assign.repairedDuranium", 1))
                .isEqualTo("Repaired 1 " + UNIT + " due to _Duranium Armor_");
        assertThat(line("combat.assign.wouldRepairDuranium", 1))
                .isEqualTo("Would repair 1 " + UNIT + " due to _Duranium Armor_");
    }

    @Test
    void messagesMatch() {
        String planet = "Jord";
        assertThat(en(Msg.of("combat.assign.unknownPlanet")))
                .isEqualTo(
                        "Unable to determine the planet the ground combat is occurring on. This may be a bug to report?");
        assertThat(en(Msg.of("combat.assign.endOfGroundCombat"))).isEqualTo("## End of Ground Combat");
        assertThat(en(Msg.of("combat.assign.pictureOfSystem"))).isEqualTo("Picture of system");
        assertThat(en(Msg.of("combat.assign.removeStructures").with("player", Arg.raw(P))))
                .isEqualTo(
                        P
                                + " you should remove structures if your opponent is not playing _Infiltrate_ or using **Assimilate**. Use buttons to resolve.");
        assertThat(en(Msg.of("common.opportunityDacxiveAnimatorsClickConfirmCombat")
                        .with("player", Arg.raw(P))
                        .with("planet", Arg.raw(planet))))
                .isEqualTo(P + " you may have an opportunity to use _Dacxive Animators_ on " + planet
                        + ". Click to confirm a combat occurred and to add 1 infantry or delete these buttons.");
        assertThat(en(Msg.of("combat.assign.claimOrFightCoexisters")
                        .with("player", Arg.raw(P))
                        .with("planet", Arg.raw(planet))))
                .isEqualTo(P + " you may have an opportunity to claim the planet of " + planet
                        + " or fight the coexisters. Click a button to decide.");
        assertThat(en(Msg.of("combat.assign.claimPlanet.button"))).isEqualTo("Claim Planet");
        assertThat(en(Msg.of("combat.assign.fightCoexisters.button"))).isEqualTo("Fight Coexisters");
        assertThat(en(Msg.of("combat.start.removeStructures.button"))).isEqualTo("Remove Structures");
        assertThat(en(Msg.of("combat.start.keepStructures.button"))).isEqualTo("Don't Remove Structures");
        assertThat(en(Msg.of("combat.assign.opponentFinished").with("player", Arg.raw(P))))
                .isEqualTo(P + ", your opponent has finished assigning hits.");
    }
}
