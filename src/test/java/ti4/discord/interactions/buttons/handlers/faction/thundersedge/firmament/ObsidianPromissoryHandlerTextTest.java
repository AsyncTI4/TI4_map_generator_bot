package ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Malevolency texts, written as the old English expressions. */
class ObsidianPromissoryHandlerTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(String key) {
        return Msg.of(key).with("player", P).build(SupportedLanguage.EN);
    }

    @Test
    void malevolencyMessagesMatch() {
        assertThat(en("faction.obsidianPromissory.received"))
                .isEqualTo("## " + P + ", you received _Malevolency_. At the end of the"
                        + " status phase, you will remove 1 command token from your fleet pool. At the end of one of"
                        + " your tactical actions, you may spend 1 influence to give it to one of your neighbors.");
        assertThat(en("faction.obsidianPromissory.statusReminder"))
                .isEqualTo("## " + P + ", a reminder you should gain 1 fewer command token"
                        + " here due to _Malevolency_.");
        assertThat(en("faction.obsidianPromissory.mahactReminder"))
                .isEqualTo("## " + P + " you should gain your normal amount of tokens now, and"
                        + " then you will have the option to lose your own or another player's command token from your"
                        + " fleet pool due to _Malevolency_. Plan accordingly.");
        assertThat(en("faction.obsidianPromissory.passWindow"))
                .isEqualTo(P + ", a reminder you have _Malevolency_ promissory note; now is"
                        + " the window to cackle evilly and pass it on if you so wish.");
        assertThat(en("faction.obsidianPromissory.paying"))
                .isEqualTo(P + " is paying 1 influence to pass _Malevolency_ to a neighbor.");
        assertThat(en("faction.obsidianPromissory.chooseNeighbor"))
                .isEqualTo(P + ", please choose the neighbor to pass the note to.");
        assertThat(en("faction.obsidianPromissory.notInHand"))
                .isEqualTo(P + ", you do not have _Malevolency_ in your hand to pass.");
    }

    @Test
    void playButtonMatches() {
        assertThat(Msg.of("transaction.pn.play.button")
                        .with("pn", Mapper.getPromissoryNote("malevolency").localizedName(SupportedLanguage.EN))
                        .build(SupportedLanguage.EN))
                .isEqualTo("Play Malevolency");
    }
}
