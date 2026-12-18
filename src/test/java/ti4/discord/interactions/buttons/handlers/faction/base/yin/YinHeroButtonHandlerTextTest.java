package ti4.discord.interactions.buttons.handlers.faction.base.yin;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Yin hero texts, written as the old English expressions. */
class YinHeroButtonHandlerTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String PLANET = "Jord";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void heroTextsMatch() {
        assertThat(en(Msg.of("common.yinHero.mallice.button"))).isEqualTo("Invade Mallice");
        assertThat(en(Msg.of("common.yinHero.unowned.button"))).isEqualTo("Take Unowned Planet");
        assertThat(en(Msg.of("common.yinHero.invading").with("player", P).with("planet", PLANET)))
                .isEqualTo(P + " is invading " + PLANET + ".");
        for (int x = 1; x < 4; x++) {
            assertThat(en(Msg.of("common.yinHero.land.button").with("count", x)))
                    .isEqualTo("Land " + x + " infantry");
            assertThat(en(Msg.of("common.yinHero.landed")
                            .with("player", ":yin:")
                            .with("count", x)
                            .with("planet", PLANET)))
                    .isEqualTo(":yin:" + " Chose to land " + x + " infantry on " + PLANET);
        }
        assertThat(en(Msg.of("common.yinHero.defenderNotice").with("player", P).with("planet", PLANET)))
                .isEqualTo(P + ", infantry landed on your planet " + PLANET + ".");
        assertThat(en(Msg.of("common.yinHero.skipSpaceCannon").with("player", P)))
                .isEqualTo(
                        P + ", reminder that Dannel of the Tenth, the Yin hero, skips the space cannon defense step.");
        assertThat(en(Msg.of("common.yinHero.mapCaption").with("planet", PLANET)))
                .isEqualTo("Yin hero landing on " + PLANET);
    }
}
