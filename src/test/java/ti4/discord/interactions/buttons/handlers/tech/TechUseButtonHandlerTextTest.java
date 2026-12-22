package ti4.discord.interactions.buttons.handlers.tech;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the TechUseButtonHandler texts, written as the old English expressions and lists. */
class TechUseButtonHandlerTextTest extends BaseTi4Test {

    // The four tiers of Sarween Tools quips, copied from the lists the handler used to pick from.
    private static final List<List<String>> OLD_QUIPS = List.of(
            List.of(
                    "Not too impressive.",
                    "The technology has not yet proven its worth.",
                    "There better be more savings to come.",
                    "Your faction's stockholders are so far unimpressed.",
                    "Perhaps _AI Development Algorithm_ or _Scanlink Drone Network_ might have been more useful?"),
            List.of(
                    "Not too shabby.",
                    "The technology is finally starting to justify its existence.",
                    "Hopefully there are still even more savings to come.",
                    "Your faction's stockholders are satisfied with the results of this technology.",
                    "Some folks still think _Scanlink Drone Network_ might have been more useful."),
            List.of(
                    "Very impressive.",
                    "If only all technology was this productive.",
                    "Surely there can't be even more savings to come?",
                    "Your faction's stockholders are ecstatic.",
                    "The _Scanlink Drone Network_ stans have been thoroughly shamed."),
            List.of(
                    "Words cannot adequately express how impressive this is.",
                    "Is _Sarween Tools_ the best technology‽",
                    "Is this much saving even legal? The international IRS will be doing an audit on your paperwork sometime soon.",
                    "Your faction's stockholders have erected a statue of you in the city center.",
                    "Keep this up and we'll have to make a new channel, called \"Sarween Streaks\", just for your numbers."));

    private static final String FACTION = ":sol:";

    @Test
    void everySarweenQuipMatchesItsTier() {
        // A saved count inside each old tier: < 6, < 11, < 16, and the rest.
        int[] countInTier = {3, 8, 13, 20};
        for (int tier = 0; tier < 4; tier++) {
            for (int pick = 0; pick < 5; pick++) {
                int count = countInTier[tier];
                String old = FACTION + " has used _Sarween Tools_ to save " + StringHelper.pluralize(count, "resource")
                        + " in this game so far. " + OLD_QUIPS.get(tier).get(pick);
                assertThat(Msg.of("common.techUse.sarween.saved")
                                .with("faction", FACTION)
                                .with("count", count)
                                .with("quip", TechUseButtonHandler.sarweenQuip(count, pick))
                                .build(SupportedLanguage.EN))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void sarweenWithoutQuipKeepsTheTrailingSpace() {
        assertThat(Msg.of("common.techUse.sarween.saved")
                        .with("faction", FACTION)
                        .with("count", 1)
                        .with("quip", Msg.EMPTY)
                        .build(SupportedLanguage.EN))
                .isEqualTo(FACTION + " has used _Sarween Tools_ to save " + StringHelper.pluralize(1, "resource")
                        + " in this game so far. ");
    }

    @Test
    void juggernautDockButtonsMatch() {
        String tile = "Jord (102)";
        String planet = "Jord";
        assertThat(Msg.of("common.techUse.juggernaut.dock.button")
                        .with("tile", tile)
                        .with("where", "space")
                        .with("planet", "")
                        .build(SupportedLanguage.EN))
                .isEqualTo(tile + " " + "in space");
        assertThat(Msg.of("common.techUse.juggernaut.dock.button")
                        .with("tile", tile)
                        .with("where", "planet")
                        .with("planet", planet)
                        .build(SupportedLanguage.EN))
                .isEqualTo(tile + " " + "on " + planet);
    }

    @Test
    void freeTechButtonsMatch() {
        assertThat(TechUseButtonHandler.freeTechLabel("propulsion").build(SupportedLanguage.EN))
                .isEqualTo("Get a Propulsion Technology");
        assertThat(TechUseButtonHandler.freeTechLabel("biotic").build(SupportedLanguage.EN))
                .isEqualTo("Get a Biotic Technology");
        assertThat(TechUseButtonHandler.freeTechLabel("cybernetic").build(SupportedLanguage.EN))
                .isEqualTo("Get a Cybernetic Technology");
        assertThat(TechUseButtonHandler.freeTechLabel("warfare").build(SupportedLanguage.EN))
                .isEqualTo("Get a Warfare Technology");
    }
}
