package ti4.discord.interactions.commands.planet;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the PlanetExhaustAbility texts with variants. Each expected value is the English string the code built
 * before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class PlanetExhaustAbilityTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    @Test
    void faunusMatchesWithAndWithoutFog() {
        for (boolean fow : new boolean[] {false, true}) {
            String output = P
                    + ", please choose a planet to gain control of, that is non-home, non-legendary planet, with no units, and has no attachments.";
            if (fow) output += " Additionally, in Fog of War, you need vision of the planet.";
            assertThat(Msg.of("planet.planetAbility.faunus")
                            .with("player", P)
                            .with("fog", fow ? "yes" : "no")
                            .build(SupportedLanguage.EN))
                    .isEqualTo(output);
        }
    }

    @Test
    void malliceConvertMatches() {
        int commCount = 1000;
        assertThat(Msg.of("planet.planetAbility.mallice.convert")
                        .with("count", String.valueOf(commCount))
                        .build(SupportedLanguage.EN))
                .isEqualTo("Use buttons to gain 2 trade goods or to convert all " + commCount
                        + " of your commodities to trade goods.");
    }

    @Test
    void usedHeaderMatches() {
        assertThat(Msg.of("planet.planetAbility.used")
                        .with("faction", "F")
                        .with("planet", "Mallice")
                        .build(SupportedLanguage.EN))
                .isEqualTo("F" + " used the " + "Mallice" + " ability:");
    }
}
