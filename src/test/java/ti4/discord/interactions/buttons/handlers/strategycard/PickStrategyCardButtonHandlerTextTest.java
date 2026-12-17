package ti4.discord.interactions.buttons.handlers.strategycard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the strategy card pick texts, written as the old English expressions. */
class PickStrategyCardButtonHandlerTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String CARD = ":sc2: Diplomacy";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void publicDisgraceAndDeflectionMatch() {
        assertThat(en(Msg.of("scs.pick.disgrace.presetRemoved")
                        .with("player", P)
                        .with("card", 2)))
                .isEqualTo(P + " preset for _Public Disgrace_ was removed due to you picking " + 2 + " yourself.");
        assertThat(en(Msg.of("scs.pick.disgrace.picked").with("player", P).with("card", CARD)))
                .isEqualTo(P + " picked " + CARD + ".");
        assertThat(en(Msg.of("scs.pick.disgrace.hit").with("player", P).with("card", CARD)))
                .isEqualTo(
                        P
                                + " you have been _Public Disgrace_'d because someone preset it to occur when "
                                + CARD
                                + " was chosen. If this is a mistake or the _Public Disgrace_ is Sabo'd, feel free to pick the strategy card again. Otherwise, pick a different strategy card.");
        assertThat(en(Msg.of("scs.pick.deflection.blocked").with("player", P)))
                .isEqualTo(
                        P
                                + ", you can't pick this strategy card because it has been targeted by _Deflection_, and you don't have a command token in your strategy pool to spend.");
    }

    @Test
    void checksAndBalancesPickMatches() {
        for (int count : new int[] {1, 3}) {
            assertThat(en(Msg.of("scs.pick.gain")
                            .with("player", P)
                            .with("count", count)
                            .with("card", "Diplomacy")))
                    .isEqualTo(P + " gained " + StringHelper.pluralize(count, "trade good") + " from picking **"
                            + "Diplomacy" + "**.");
        }
        assertThat(en(Msg.of("scs.pick.busy").with("card", "Diplomacy")))
                .isEqualTo("Diplomacy" + " is already picked.");
        assertThat(en(Msg.of("scs.pick.checks.chooseRecipient").with("player", P)))
                .isEqualTo(P + " chose which player to give this strategy card to.");
    }
}
