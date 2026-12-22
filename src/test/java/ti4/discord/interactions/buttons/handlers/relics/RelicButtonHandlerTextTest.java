package ti4.discord.interactions.buttons.handlers.relics;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the official relic texts, written as the old English expressions. */
class RelicButtonHandlerTextTest extends BaseTi4Test {

    private static final String P = ":sol:";
    private static final String EMOJI = ":relic:";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void relicMessagesMatch() {
        assertThat(en(Msg.of("explore.relicUse.notReady").with("player", P).with("relic", "dominusorb")))
                .isEqualTo(P + " doesn't have an unexhausted " + "dominusorb" + ".");
        assertThat(en(Msg.of("explore.relicUse.exhausted").with("player", P).with("relic", "Shard of the Throne")))
                .isEqualTo(P + " exhausted " + "Shard of the Throne");
        assertThat(en(Msg.of("explore.relicUse.deckEmpty").with("emoji", EMOJI)))
                .isEqualTo("The " + EMOJI + " relic deck & discard is empty - nothing to look at.");
        assertThat(en(Msg.of("explore.relicUse.lookedTop").with("player", P).with("emoji", EMOJI)))
                .isEqualTo(P + " looked at top card of the " + EMOJI
                        + " relic deck. The card has been sent to their `#cards-info` thread.");
        assertThat(en(Msg.of("explore.relicUse.sawTop").with("emoji", EMOJI).with("relic", "The Obsidian")))
                .isEqualTo("You looked at the top of the " + EMOJI + " relic deck and saw _" + "The Obsidian" + "_.");
        assertThat(en(Msg.of("common.chooseSystemMove"))).isEqualTo("Please choose a system to move from.");
    }

    @Test
    void namedRelicMessagesMatchTheCardNames() {
        // The old texts hard-coded these names; the keys now read them from the relic models.
        String orb = Mapper.getRelic("dominusorb").localizedName(SupportedLanguage.EN);
        String crown = Mapper.getRelic("emphidia").localizedName(SupportedLanguage.EN);
        assertThat(en(Msg.of("explore.relicUse.dominusPurged").with("player", P).with("relic", orb)))
                .isEqualTo(P + " has purged _Dominus Orb_.");
        assertThat(en(Msg.of("explore.relicUse.crownExhausted")
                        .with("player", P)
                        .with("relic", crown)))
                .isEqualTo(P + " Exhausted _The Crown of Emphidia_.");
    }
}
