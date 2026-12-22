package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the ButtonHelperTwilightsFallActionCards texts with variants. Each expected value is the English string
 * the code built before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class ButtonHelperTwilightsFallActionCardsTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static Msg msg(String key) {
        return Msg.of(key).with("player", P);
    }

    @Test
    void locustHitMatches() {
        String en = msg("tf.actionCards.locust.hit")
                .with("color", "red")
                .with("infantry", "INF")
                .with("tile", "301")
                .with("holder", "space")
                .with("roll", 7)
                .build(SupportedLanguage.EN);
        assertThat(en)
                .isEqualTo(P + " chose to hit the " + "red" + " " + "INF" + " in the " + "301" + " system on " + "space"
                        + ", and rolled " + 7 + ".");
    }

    @Test
    void manipulateSplicedInMatches() {
        assertThat(splicedIn("ability")).isEqualTo(P + " has spliced in the _" + "C" + "_ ability.");
        assertThat(splicedIn("genome")).isEqualTo(P + " has spliced in the " + "C" + " genome.");
        assertThat(splicedIn("unitUpgrade")).isEqualTo(P + " has spliced in the " + "C" + " unit upgrade.");
    }

    private static String splicedIn(String kind) {
        return msg("tf.actionCards.manipulate.splicedIn")
                .with("kind", kind)
                .with("card", "C")
                .build(SupportedLanguage.EN);
    }

    @Test
    void giveAbilityPromptsMatch() {
        String coerce = P + ", please choose the ability you wish to give to " + "T" + ".";
        assertThat(give("tf.actionCards.coerce.chooseAbility", "no")).isEqualTo(coerce);
        assertThat(give("tf.actionCards.coerce.chooseAbility", "yes"))
                .isEqualTo(coerce + " (The red buttons are for veiled abilities.)");
        String transpose = P + ", please choose the ability you wish to give to " + "T";
        assertThat(give("tf.actionCards.transpose.chooseGive", "no")).isEqualTo(transpose);
        assertThat(give("tf.actionCards.transpose.chooseGive", "yes"))
                .isEqualTo(transpose + " (The red buttons are for veiled abilities.)");
    }

    private static String give(String key, String veiled) {
        return msg(key).with("target", "T").with("veiled", veiled).build(SupportedLanguage.EN);
    }

    @Test
    void scarabMatches() {
        for (int max : new int[] {0, 1, 3}) {
            String en = msg("tf.actionCards.scarab.gained")
                    .with("tg", max * 2)
                    .with("gain", "(0->2)")
                    .with("count", max)
                    .with("faction", "sol")
                    .build(SupportedLanguage.EN);
            assertThat(en)
                    .isEqualTo(P + " gained " + (max * 2) + " trade goods " + "(0->2)" + " from having "
                            + StringHelper.pluralize(max, "faction symbol") + " from " + "sol" + ".");
        }
    }

    @Test
    void irradiateSearchMatches() {
        assertThat(searched("no", "", "no"))
                .isEqualTo(P + " searched through the following cards and found " + "nothing applicable");
        String found = "U" + ". It has been automatically gained.";
        assertThat(searched("yes", "U", "no"))
                .isEqualTo(P + " searched through the following cards and found " + found);
        assertThat(searched("yes", "U", "yes"))
                .isEqualTo(
                        P + " searched through the following cards and found " + found
                                + " (It was gained face-down and may be put into play with a button in the `#cards-info` thread.)");
    }

    private static String searched(String found, String card, String veiled) {
        return msg("tf.actionCards.irradiate.searched")
                .with("found", found)
                .with("card", card)
                .with("veiled", veiled)
                .build(SupportedLanguage.EN);
    }

    @Test
    void unravelAndStarFlareMatch() {
        assertThat(msg("tf.actionCards.unravel.chosen")
                        .with("relic", "R")
                        .with("owner", "O")
                        .build(SupportedLanguage.EN))
                .isEqualTo(P + " has chosen for _" + "R" + "_, owned by " + "O" + ", to be _Unravel_'d.");
        List<String> tiles = List.of("41", "42");
        assertThat(msg("tf.actionCards.starFlareTk.drew")
                        .with("list", tiles.toString())
                        .build(SupportedLanguage.EN))
                .isEqualTo(P + " drew 1 red back tile from this list:\n> " + tiles);
        assertThat(Msg.of("tf.actionCards.locust.space.button")
                        .with("color", "Red")
                        .with("system", "S")
                        .build(SupportedLanguage.EN))
                .isEqualTo("(" + "Red" + ") Space Area of " + "S");
    }
}
