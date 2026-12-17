package ti4.service.fow;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the FoW+ texts moved to bundle keys, written as the old English expressions. */
class FOWPlusServiceTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String GRAVITY = ":rift:";
    private static final String FIGHTER = ":ff:";
    private static final String INFANTRY = ":gf:";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void voidAndVortexMatch() {
        assertThat(en(Msg.of("fow.fOWPlus.void").with("emoji", GRAVITY)))
                .isEqualTo("## Your ships continued their journey into The Void " + GRAVITY
                        + " never to be seen again...");
        int nonCarriedFF = 3;
        assertThat(en(Msg.of("fow.fOWPlus.vortex.fightersLost")
                        .with("player", P)
                        .with("count", String.valueOf(nonCarriedFF))
                        .with("emoji", FIGHTER)))
                .isEqualTo(P + " You lost " + nonCarriedFF + " " + FIGHTER + " Fighters to the Vortex.");
    }

    @Test
    void gravityWaveMatchesWithAndWithoutInfantryLeft() {
        String targetPos = "305";
        for (int infs : new int[] {0, 2}) {
            String old = P
                    + " Units ejected to " + targetPos + " due to Gravity Wave."
                    + (infs > 0 ? " " + infs + " " + StringUtils.repeat(INFANTRY, infs) + " was left behind." : "");
            assertThat(en(Msg.of("fow.fOWPlus.wave.ejected")
                            .with("player", P)
                            .with("position", targetPos)
                            .with("left", infs > 0 ? "yes" : "no")
                            .with("count", String.valueOf(infs))
                            .with("emoji", StringUtils.repeat(INFANTRY, infs))))
                    .isEqualTo(old);
        }
    }

    @Test
    void sacrificeMatches() {
        String planet = "Mecatol Rex";
        assertThat(en(Msg.of("fow.fOWPlus.sacrifice.prompt").with("player", P)))
                .isEqualTo(P + " Use buttons to resolve Founder's Sacrifice");
        assertThat(en(Msg.of("fow.fOWPlus.sacrifice.dock.button").with("planet", planet)))
                .isEqualTo("Place 1 space dock on " + planet);
        assertThat(en(Msg.of("fow.fOWPlus.sacrifice.destroy.button").with("planet", planet)))
                .isEqualTo("Destroy ground forces on " + planet);
    }

    @Test
    void reusedPositionErrorMatches() {
        String position = "999";
        assertThat(en(Msg.of("common.faction.creussIff.invalidPosition").with("position", position)))
                .isEqualTo("Position " + position + " is invalid.");
    }
}
