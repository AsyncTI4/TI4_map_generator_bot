package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the hit assignment texts in CombatRollService moved to combat.hits.* keys. Each expected value is the
 * English string the code built before the move, written as the old expression.
 */
class CombatHitAssignmentTextTest extends BaseTi4Test {

    private static final String P = "<@123> Player";
    private static final String SOURCE = "_Self-Assembly Routines_";
    private static final int[] HITS = {0, 1, 2, 3, 12};

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }

    private static String en(String key, int hits) {
        return en(Msg.of(key).with("player", Arg.raw(P)).with("count", Arg.count(hits)));
    }

    private static String enRound(String key, int hits, int round) {
        return en(Msg.of(key)
                .with("player", Arg.raw(P))
                .with("count", Arg.count(hits))
                .with("round", Arg.raw(String.valueOf(round))));
    }

    @Test
    void hitCountButtonsMatch() {
        for (int h : HITS) {
            assertThat(en("combat.hits.autoAssign.button", h)).isEqualTo("Auto-assign Hit" + (h == 1 ? "" : "s"));
            assertThat(en("combat.hits.manualAssign.button", h)).isEqualTo("Manually Assign Hit" + (h == 1 ? "" : "s"));
            assertThat(en("combat.hits.assign.button", h)).isEqualTo("Assign Hit" + (h == 1 ? "" : "s"));
            // Most dummy sites built this form; two said "Auto-assign Hit" alone at 1 hit and one said
            // "Auto-assign hits for Dummy", and those now match the rest.
            assertThat(en("combat.hits.autoAssignForDummy.button", h))
                    .isEqualTo("Auto-assign Hit" + (h == 1 ? "" : "s") + " For Dummy");
        }
        assertThat(en(Msg.of("combat.hits.cancel.button"))).isEqualTo("Cancel a Hit");
        assertThat(en(Msg.of("combat.hits.duraniumRepair.button"))).isEqualTo("Repair With Duranium Armor");
        assertThat(en(Msg.of("combat.hits.thalnos.button"))).isEqualTo("Roll Thalnos");
    }

    @Test
    void roundButtonsMatch() {
        for (int round : new int[] {2, 3, 10}) {
            assertThat(en(Msg.of("combat.hits.rollNextRound.button").with("round", Arg.raw(String.valueOf(round)))))
                    .isEqualTo("Roll Dice For Combat Round #" + round);
            assertThat(en(Msg.of("combat.hits.rollNextRoundForDummy.button")
                            .with("round", Arg.raw(String.valueOf(round)))))
                    .isEqualTo("Roll Dice For Dummy for Combat Round #" + round);
        }
    }

    @Test
    void hitMessagesMatch() {
        for (int h : HITS) {
            assertThat(en("combat.hits.sufferedSpaceCannon", h))
                    .isEqualTo(P + " suffered " + StringHelper.pluralize(h, "hit")
                            + " from SPACE CANNON against your ships.");
            assertThat(enRound("combat.hits.sufferedInRound", h, 3))
                    .isEqualTo(P + ", you suffered " + StringHelper.pluralize(h, "hit") + " in round #" + 3 + ".");
            assertThat(en("combat.hits.suffered", h))
                    .isEqualTo(P + ", you suffered " + StringHelper.pluralize(h, "hit") + ".");
            assertThat(en("combat.hits.mayAutomaticallyAssign", h))
                    .isEqualTo(P + ", you may automatically assign " + (h == 1 ? "the hit" : "hits") + ".");
            assertThat(en("combat.hits.mayAutomaticallyAssignAfb", h))
                    .isEqualTo(P + ", you may automatically assign " + (h == 1 ? "the hit" : "hits") + " from AFB.");
            assertThat(en("combat.hits.mayAutoassign", h))
                    .isEqualTo(P + " you may autoassign " + StringHelper.pluralize(h, "hit") + ".");
            assertThat(en("combat.hits.assignSpaceCannonDefence", h))
                    .isEqualTo(P + ", assign the SPACE CANNON DEFENCE hit" + (h == 1 ? "" : "s") + ".");
            assertThat(en(Msg.of("combat.hits.assignProducedBy")
                            .with("player", Arg.raw(P))
                            .with("count", Arg.count(h))
                            .with("source", Arg.raw(SOURCE))))
                    .isEqualTo(P + ", please assign " + (h == 1 ? "the hit" : "the hits") + " produced by " + SOURCE);
            assertThat(en("combat.hits.assignBombardment", h))
                    .isEqualTo(P + ", please assign the BOMBARDMENT hit" + (h == 1 ? "" : "s") + ".");
            assertThat(en("combat.hits.assignBombardmentForDummy", h))
                    .isEqualTo(
                            P + ", please assign the BOMBARDMENT hit" + (h == 1 ? "" : "s") + " for the dummy player.");
        }
    }

    @Test
    void fixedMessagesMatch() {
        Msg withP = Msg.of("combat.hits.mayRollNextRound")
                .with("player", Arg.raw(P))
                .with("round", Arg.raw("4"));
        assertThat(en(withP)).isEqualTo(P + " you may roll dice for Combat Round #" + 4 + ".");
        assertThat(en(Msg.of("combat.hits.valkyrieParticleWeave").with("player", Arg.raw(P))))
                .isEqualTo(P + " you got hit by _Valkyrie Particle Weave_. You may autoassign 1 hit.");
        assertThat(en(Msg.of("combat.hits.sufferedValkyrieParticleWeave").with("player", Arg.raw(P))))
                .isEqualTo(P + " suffered 1 hit due to _Valkyrie Particle Weave_.");
        assertThat(en(Msg.of("combat.hits.fowRollResultSent").with("player", Arg.raw(P))))
                .isEqualTo("Roll result was sent to " + P);
        assertThat(en(Msg.of("combat.hits.fowBombardmentNotRelayed").with("player", Arg.raw(P))))
                .isEqualTo(
                        P
                                + " This roll result is not automatically relayed. Please communicate the hits to the opponent manually.");
        assertThat(en(Msg.of("combat.hits.duraniumRepair").with("player", Arg.raw(P))))
                .isEqualTo(
                        P + ", you may repair 1 damaged unit with _Duranium Armor_ even though you suffered no hits.");
        assertThat(en(Msg.of("combat.hits.thalnos")))
                .isEqualTo(
                        "Use this button to roll for Thalnos.\n-# Note that if it matters, the dice were just rolled in the following format: (normal dice for unit 1)+(normal dice for unit 2)...etc...+(extra dice for unit 1)+(extra dice for unit 2)...etc.\n-# Sol and Letnev agents automatically are given as extra dice for unit 1.");
    }
}
