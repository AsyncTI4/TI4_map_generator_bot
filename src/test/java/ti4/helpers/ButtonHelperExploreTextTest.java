package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the fragment purge and Freelancers texts, written as the old English expressions. */
class ButtonHelperExploreTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void singleFragmentPurgeMatches() {
        String[][] traits = {{"cultural", " a "}, {"hazardous", " a "}, {"industrial", " an "}, {"unknown", " an "}};
        for (String[] trait : traits) {
            for (String fragId : new String[] {"crf1", "supermassive" + trait[0]}) {
                String old = P + " purged " + trait[1] + (fragId.contains("supermassive") ? "supermassive " : "")
                        + ":frag:" + trait[0] + " relic fragment.";
                String now = en(Msg.of("common.explore.purged").with("player", P))
                        + en(Msg.of("common.explore.purged.one")
                                .with("supermassive", fragId.contains("supermassive") ? "yes" : "no")
                                .with("emoji", ":frag:")
                                .with("trait", trait[0]))
                        + en(Msg.of("common.explore.purged.oneEnd"));
                assertThat(now).isEqualTo(old);
            }
        }
    }

    @Test
    void manyFragmentsAndFreelancersMatch() {
        assertThat(en(Msg.of("common.explore.purged").with("player", P)) + ":c::h:"
                        + en(Msg.of("common.explore.purged.manyEnd")))
                .isEqualTo(P + " purged " + ":c::h:" + " relic fragments.");
        assertThat(en(Msg.of("common.explore.freelancers.produce").with("player", P)))
                .isEqualTo(P + " Use the buttons to produce 1 unit. ");
    }
}
