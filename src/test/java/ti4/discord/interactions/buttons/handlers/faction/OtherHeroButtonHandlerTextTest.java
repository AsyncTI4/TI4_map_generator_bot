package ti4.discord.interactions.buttons.handlers.faction;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the official hero texts, written as the old English expressions. */
class OtherHeroButtonHandlerTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void heroPromptsMatch() {
        assertThat(en(Msg.of("leader.otherHero.sardakk.continue").with("player", P)))
                .isEqualTo(P + ", all ships have been removed, please continue to invasion.");
        // The Orlando prompt stretches "Apollo" with a random number of extra p's.
        assertThat(en(Msg.of("leader.otherHero.orlando.choose")
                        .with("player", P)
                        .with("p", "ppp")))
                .isEqualTo(P + ", please choose the unit that recently died, with which you wish to resolve _A" + "ppp"
                        + "ollo Protocol_.");
        assertThat(en(Msg.of("leader.otherHero.bastion.choose").with("player", P)))
                .isEqualTo(
                        P
                                + ", please choose the galvanized unit that recently died, with which you wish to resolve _Intelligence Unshackled_.");
    }
}
