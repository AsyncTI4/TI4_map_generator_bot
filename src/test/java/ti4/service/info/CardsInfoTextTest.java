package ti4.service.info;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the cards-info thread texts (1-11): each expected value is the old English literal or concatenation. */
class CardsInfoTextTest extends BaseTi4Test {

    private static final String REP = "<@123> 🟦";

    @Test
    void headerMatchesTheOldConcatenation() {
        // Old: player.getRepresentation() + " Somebody" + CommandHelper.getHeaderText(event)
        assertThat(header("slash", "/cards_info")).isEqualTo(REP + " Somebody" + " used `" + "/cards_info" + "`");
        assertThat(header("button", "cardsInfo")).isEqualTo(REP + " Somebody" + " pressed `" + "cardsInfo" + "`");
        assertThat(header("other", "")).isEqualTo(REP + " Somebody" + " used the force");
    }

    @Test
    void whisperHelpMatchesTheOldTextBlock() {
        String old = """
                You may whisper to people from here by starting a message with `to[color]` or `to[faction]`.\

                You may schedule a message to yourself (delivered at start of your next turn) by starting a message with `tofutureme`.\

                You may schedule a message to others (delivered at start of their next turn) by starting a message with `tofuture[color]` or `tofuture[faction]`.""";
        assertThat(en(Msg.of("cardsinfo.whisperHelp"))).isEqualTo(old);
    }

    @Test
    void agentLabelsMatch() {
        for (String faction : new String[] {"NRA", "Empyrean", "Keleres", "L1Z1X", "Hyper"}) {
            assertThat(en(Msg.of("cardsinfo.agentOnSomeoneElse.button").with("faction", Arg.raw(faction))))
                    .isEqualTo("Use " + faction + " Agent on Someone Else");
        }
        for (String faction : new String[] {"Saar", "Ghost", "Firmament"}) {
            assertThat(en(Msg.of("cardsinfo.useAgent.button").with("faction", Arg.raw(faction))))
                    .isEqualTo("Use " + faction + " Agent");
        }
    }

    @Test
    void apostrophesAndPromptsMatch() {
        assertThat(en(Msg.of("cardsinfo.genomeShatterReminder").with("player", Arg.raw(REP))))
                .isEqualTo(
                        REP
                                + ", a reminder that genomes can be _Shatter_'d! Use best judgement on whether that is likely to occur and whether you should wait for a _Shatter_ (usually it will not).");
        assertThat(en(Msg.of("cardsinfo.command.noThread")))
                .isEqualTo("Unable to find or create the player's cards info thread.");
        assertThat(en(Msg.of("cardsinfo.buttons.prompt"))).isEqualTo("You may use these buttons to do various things:");
        assertThat(en(Msg.of("cardsinfo.knownHands.header"))).isEqualTo("__Known Card Hands__");
    }

    private static String header(String kind, String command) {
        return en(Msg.of("cardsinfo.header")
                .with("player", Arg.raw(REP))
                .with("kind", kind)
                .with("command", Arg.raw(command)));
    }

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }
}
