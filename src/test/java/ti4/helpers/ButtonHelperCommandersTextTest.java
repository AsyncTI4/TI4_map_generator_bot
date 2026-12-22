package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the ButtonHelperCommanders texts with variants. Each expected value is the English string the code
 * built before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class ButtonHelperCommandersTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(String key, Map<String, Object> args) {
        Msg msg = Msg.of(key).with("player", Arg.raw(P));
        for (Map.Entry<String, Object> arg : args.entrySet()) {
            msg = msg.with(arg.getKey(), Arg.raw(arg.getValue().toString()));
        }
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }

    @Test
    void mentakHitMatches() {
        String tail =
                " S'ula Mentarion, the Mentak commander. Please choose the promissory note you would most like to send and/or least like to keep.";
        assertThat(en("leader.mentak.hit", Map.of("struck", "no"))).isEqualTo(P + " You've been hit by" + "" + tail);
        assertThat(en("leader.mentak.hit", Map.of("struck", "yes")))
                .isEqualTo(P + " You've been hit by" + ", you've been struck by" + tail);
    }

    @Test
    void optionalTradeGoodMessagesMatch() {
        String letnev = P + ", you have Rear Admiral Farran, the Letnev commander, unlocked,"
                + " so you __may__ gain 1 trade good";
        assertThat(en("leader.letnev.mayGain", Map.of("pillageRange", "no"))).isEqualTo(letnev + ".");
        assertThat(en("leader.letnev.mayGain", Map.of("pillageRange", "yes")))
                .isEqualTo(letnev + ", but since you are in **Pillage** range, this has not been done automatically.");
        String reason = "followed **Trade**";
        String muaat = P + ", you have Magmus, the Muaat Commander, unlocked,"
                + " so you __may__ gain 1 trade good when you " + reason;
        assertThat(en("leader.muaat.mayGain", Map.of("reason", reason, "pillageRange", "no")))
                .isEqualTo(muaat + ".");
        assertThat(en("leader.muaat.mayGain", Map.of("reason", reason, "pillageRange", "yes")))
                .isEqualTo(muaat + ", but since you are in **Pillage** range, this has not been done automatically.");
    }

    @Test
    void creussPlacementMatches() {
        assertThat(en("leader.creuss.placed", Map.of("system", "S", "method", "creussCommander")))
                .isEqualTo(P + " placed 1 fighter in " + "S" + " using " + "Sai Seravus, the Creuss commander" + ".");
        assertThat(en("leader.creuss.placed", Map.of("system", "S", "method", "iffSupportWing")))
                .isEqualTo(P + " placed 1 fighter in " + "S" + " using " + "IFF Support Wing" + ".");
        assertThat(en("leader.creuss.total", Map.of("count", 1)))
                .isEqualTo("-# " + P + " has placed a total of " + 1 + " fighters over the course of this game.");
    }

    @Test
    void yssarilLookMatches() {
        for (Map.Entry<String, String> type : Map.of(
                        "ac", "action card", "so", "secret objective", "pn", "promissory note")
                .entrySet()) {
            assertThat(en("leader.yssaril.looked", Map.of("type", type.getKey(), "target", "T")))
                    .isEqualTo(P + " used So Ata, the Yssaril commander, to look at the " + type.getValue()
                            + " hand of " + "T" + ".");
        }
    }

    @Test
    void sardakkLabelsMatch() {
        assertThat(en("leader.sardakk.move.button", Map.of("unit", "infantry", "origin", "A", "destination", "B")))
                .isEqualTo("1 Inf From " + "A" + " To " + "B" + " With Commander");
        assertThat(en("leader.sardakk.move.button", Map.of("unit", "mech", "origin", "A", "destination", "B")))
                .isEqualTo("1 Mech From " + "A" + " To " + "B" + " With Commander");
    }
}
