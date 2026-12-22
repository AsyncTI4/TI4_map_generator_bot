package ti4.service.breakthrough;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Resonance Generator and Data Skimmer texts, written as the old English expressions. */
class ResonanceSkimmerTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String DS = "Data Skimmer";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void resonanceTextsMatch() {
        assertThat(en(Msg.of("common.resonanceGenerator.place.button").with("tile", "305")))
                .isEqualTo("Place in " + "305");
        assertThat(en(Msg.of("common.resonanceGenerator.flip.button").with("tile", "305")))
                .isEqualTo("Flip in " + "305");
        assertThat(en(Msg.of("common.resonanceGenerator.remove.button").with("tile", "305")))
                .isEqualTo("Remove from " + "305");
        assertThat(en(Msg.of("tactical.modifyUnits.deleteTheseButtons.button"))).isEqualTo("Delete these buttons");
        String[][] flips = {{"inactive", "active"}, {"active", "inactive"}};
        for (String[] f : flips) {
            assertThat(en(Msg.of("common.resonanceGenerator.flipped")
                            .with("player", "Crimson")
                            .with("from", f[0])
                            .with("to", f[1])
                            .with("tile", "305")))
                    .isEqualTo("Crimson" + " flipped " + f[0] + " breach to " + f[1] + " in the " + "305" + " system.");
        }
        assertThat(en(Msg.of("common.resonanceGenerator.tooMany").with("player", P)))
                .isEqualTo(
                        P
                                + " There are more than 7 breaches on the board. You will need to remove an inactive one or the one you just placed.");
        for (boolean exile : new boolean[] {true, false}) {
            String source = exile ? "an Exile destroyer" : "_Resonance Generator_";
            assertThat(en(Msg.of("common.resonanceGenerator.placedActive")
                            .with("tile", "305 (Rift)")
                            .with("exile", exile ? "yes" : "no")
                            .with("name", exile ? "" : "_Resonance Generator_")))
                    .isEqualTo("Placed active breach in " + "305 (Rift)" + " using " + source + ".");
        }
        assertThat(en(Msg.of("common.resonanceGenerator.placedInactive").with("tile", "305")))
                .isEqualTo("Placed inactive breach in the " + "305" + " system using an Exile destroyer.");
    }

    @Test
    void skimmerTextsMatch() {
        assertThat(en(Msg.of("common.dataSkimmer.use.button").with("name", DS))).isEqualTo("Use Data Skimmer");
        assertThat(en(Msg.of("common.dataSkimmer.discard.button").with("name", DS)))
                .isEqualTo("Discard Cards on Data Skimmer");
        String base = "Use these buttons to interact with _Data Skimmer_.";
        assertThat(en(Msg.of("common.dataSkimmer.interact")
                        .with("warning", "no")
                        .with("name", DS)))
                .isEqualTo(base);
        assertThat(en(Msg.of("common.dataSkimmer.interact")
                        .with("warning", "yes")
                        .with("name", DS)))
                .isEqualTo(
                        "### __Warning!__ You are not passed, so you probably shouldn't be messing with _Data Skimmer_ yet.\n"
                                + base);
        assertThat(en(Msg.of("common.dataSkimmer.pick").with("name", DS)))
                .isEqualTo("Use these buttons to pick a card from _Data Skimmer_, to add to your hand.");
        assertThat(en(Msg.of("common.dataSkimmer.empty").with("name", DS)))
                .isEqualTo(
                        "There are no cards on Data Skimmer at the moment, and so you cannot use it to pick one up.");
        assertThat(en(Msg.of("common.dataSkimmer.picked")
                        .with("player", P)
                        .with("card", "Sabotage")
                        .with("name", DS)))
                .isEqualTo(P + " picked up _" + "Sabotage" + "_ from _Data Skimmer_ and added it to their hand.");
        assertThat(en(Msg.of("common.dataSkimmer.pickFailed").with("name", DS)))
                .isEqualTo("Error: Could not pick up action card from _Data Skimmer_."
                        + "\nUse `/breakthrough activate` to try again.");
        assertThat(en(Msg.of("common.dataSkimmer.holderOnly").with("name", DS)))
                .isEqualTo("Only the holder of _Data Skimmer_ can see the cards on it.");
    }
}
