package ti4.discord.interactions.buttons.handlers.planet;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.SupportedLanguage;

class PlanetExhaustRefreshTest {

    private static final String PROMPT = "<@1234>, please choose the planets you wish to ready.";
    private static final String EMOJI = "<:hacan:1>";
    private static final String MECATOL = "Mecatol Rex <:resources_1:2><:influence_6:3>";
    private static final String JORD = "Jord <:resources_4:4><:influence_2:5>";

    // The handler before EditedPrompts, copied as the oracle: it decided from the message text alone.
    private static String oldTally(String content, String emoji, String planetRep) {
        String totalVotesSoFar = content;
        if (totalVotesSoFar.contains("Readied")) {
            totalVotesSoFar += ", " + planetRep;
        } else {
            totalVotesSoFar = emoji + " Readied " + planetRep;
        }
        return totalVotesSoFar;
    }

    @Test
    void firstClickReplacesThePromptLikeBefore() {
        // An untouched prompt never says "Readied" (checked across every refresh_ producer), so it is not edited yet.
        String expected = oldTally(PROMPT, EMOJI, MECATOL);

        assertThat(PlanetExhaustButtonHandler.readiedTally(PROMPT, false, EMOJI, MECATOL, SupportedLanguage.EN))
                .isEqualTo(expected)
                .isEqualTo("<:hacan:1> Readied Mecatol Rex <:resources_1:2><:influence_6:3>");
    }

    @Test
    void laterClicksAppendLikeBefore() {
        String afterFirst =
                PlanetExhaustButtonHandler.readiedTally(PROMPT, false, EMOJI, MECATOL, SupportedLanguage.EN);
        String afterSecond =
                PlanetExhaustButtonHandler.readiedTally(afterFirst, true, EMOJI, JORD, SupportedLanguage.EN);

        assertThat(afterSecond).isEqualTo(oldTally(afterFirst, EMOJI, JORD));
        assertThat(PlanetExhaustButtonHandler.readiedTally(afterSecond, true, EMOJI, MECATOL, SupportedLanguage.EN))
                .isEqualTo(oldTally(afterSecond, EMOJI, MECATOL));
    }

    @Test
    void colourFallbackWhenTheFactionEmojiIsHidden() {
        assertThat(PlanetExhaustButtonHandler.readiedTally(PROMPT, false, "red", JORD, SupportedLanguage.EN))
                .isEqualTo(oldTally(PROMPT, "red", JORD));
    }
}
