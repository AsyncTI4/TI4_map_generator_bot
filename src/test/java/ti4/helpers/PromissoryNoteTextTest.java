package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.service.emoji.CardEmojis;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the promissory note texts moved in 1-10b. Each expected value is the old concatenation from
 * PromissoryNoteHelper, SendPromissoryService, HubrisAllianceRule or the /pn and /transaction commands, with
 * placeholder strings standing in for player representations.
 */
class PromissoryNoteTextTest extends BaseTi4Test {

    private static final String P = "<@1> Sol";
    private static final String O = "<@2> Hacan";

    @Test
    void tradeAgreementMatchesTheOldPluralisation() {
        for (int oldTGs : new int[] {0, 1, 2}) {
            for (int comms : new int[] {0, 1, 3}) {
                String oldFog = P
                        + " you gained trade goods equal to the number of commodities the player had (your trade goods went from "
                        + StringHelper.pluralize(oldTGs, "trade good") + " to -> " + (oldTGs + comms)
                        + " trade good" + (oldTGs + comms == 1 ? "" : "s")
                        + "). Please follow up with the player if this number seems off.";
                assertThat(en(Msg.of("transaction.pn.tradeAgreement.gainedFog")
                                .with("player", Arg.raw(P))
                                .with("oldTg", Arg.count(oldTGs))
                                .with("newTg", Arg.count(oldTGs + comms))))
                        .isEqualTo(oldFog);

                String old = P + " played the _Trade Agreement_ belonging to " + O + ", taking their " + comms
                        + " commodit" + (comms == 1 ? "y" : "ies") + " (" + StringHelper.pluralize(oldTGs, "tg")
                        + " -> " + (oldTGs + comms) + "tg" + (oldTGs + comms == 1 ? "" : "s") + ").";
                assertThat(en(Msg.of("transaction.pn.tradeAgreement.gained")
                                .with("player", Arg.raw(P))
                                .with("owner", Arg.raw(O))
                                .with("commodities", Arg.count(comms))
                                .with("oldTg", Arg.count(oldTGs))
                                .with("newTg", Arg.count(oldTGs + comms))))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void cardInfoBlocksMatch() {
        assertThat(en(Msg.of("transaction.pn.info.empty"))).isEqualTo("## __Promissory notes__:\n> None");
        assertThat(en(Msg.of("transaction.pn.info.handHeader"))).isEqualTo("### __Promissory notes in your hand__:");
        assertThat(en(Msg.of("transaction.pn.info.playAreaHeader")))
                .isEqualTo("### __Promissory notes in your play area__:");
        assertThat(en(Msg.of("transaction.pn.info.playAreaEmpty"))).isEqualTo("> None");
        assertThat(en(Msg.of("transaction.pn.info.noOwner")
                        .with("player", Arg.raw(P))
                        .with("id", Arg.raw("red_ta"))
                        .with("number", Arg.raw("12"))))
                .isEqualTo(P + ", one of your promissory notes has no owner. The promissory note id is red_ta"
                        + " and number is 12.");
    }

    @Test
    void playLabelsMatch() {
        assertThat(en(Msg.of("transaction.pn.play.button").with("pn", Arg.raw("Trade Agreement"))))
                .isEqualTo("Play Trade Agreement");
        assertThat(en(Msg.of("transaction.pn.play.colored.button")
                        .with("color", Arg.raw("red"))
                        .with("pn", Arg.raw("Trade Agreement"))))
                .isEqualTo("Play " + "red" + " " + "Trade Agreement");
        assertThat(en(Msg.of("transaction.pn.played").with("player", Arg.raw(P)).with("pn", Arg.raw("Ceasefire"))))
                .isEqualTo(P + " played _" + "Ceasefire" + "_.");
    }

    @Test
    void quirksAreKept() {
        // No space between the player and "Please" on the Keleres Rider prompt.
        assertThat(en(Msg.of("transaction.pn.keleresRider.prompt").with("player", Arg.raw(P))))
                .isEqualTo(P + "Please choose your Rider target.");
        // The fragment purge prompt kept its trailing space.
        assertThat(en(Msg.of("transaction.pn.blackMarketForgery.prompt")))
                .isEqualTo("Please choose the fragments you wish to purge. ");
        assertThat(en(Msg.of("transaction.command.multipleMatchesFounds")))
                .isEqualTo("Multiple cards with similar name founds, please use ID.");
        assertThat(en(Msg.of("transaction.command.noSuchIdNoPeriod")))
                .isEqualTo("No such promissory note ID found, please retry");
        assertThat(en(Msg.of("transaction.pn.raghsCall.prompt").with("player", Arg.raw(P))))
                .isEqualTo(P + ", please choose a planet to _Ragh's Call_ on.");
    }

    @Test
    void sendReportsMatch() {
        String fmt = P + " sent %s of " + O + ".";
        assertThat(en(Msg.of("transaction.pn.send.toPlayArea")
                        .with("sender", Arg.raw(P))
                        .with("pn", Arg.raw("_Alliance_"))
                        .with("receiver", Arg.raw(O))))
                .isEqualTo(String.format(fmt, "_Alliance_" + " directly to the play area"));
        assertThat(en(Msg.of("transaction.pn.send.toHand")
                        .with("sender", Arg.raw(P))
                        .with("receiver", Arg.raw(O))))
                .isEqualTo(String.format(fmt, "a promissory note to the hand"));
        assertThat(en(Msg.of("transaction.pn.send.returned")
                        .with("sender", Arg.raw(P))
                        .with("pn", Arg.raw("_Alliance_"))
                        .with("receiver", Arg.raw(O))))
                .isEqualTo(P + " returned " + "_Alliance_" + " to " + O + ".");
        assertThat(en(Msg.of("transaction.pn.lost").with("player", Arg.raw(P)).with("pn", Arg.raw("Ceasefire"))))
                .isEqualTo("# " + P + " you lost the promissory note _" + "Ceasefire" + "_.");
        assertThat(en(Msg.of("transaction.pn.gained").with("player", Arg.raw(P)).with("pn", Arg.raw("Ceasefire"))))
                .isEqualTo("# " + P + " you gained the promissory note _" + "Ceasefire" + "_.");
        assertThat(en(Msg.of("transaction.pn.hubrisRefusal")
                        .with("player", Arg.raw(P))
                        .with("receiver", Arg.raw("red"))))
                .isEqualTo(
                        P + ", " + "red"
                                + " cannot receive this _Alliance_ promissory note, so it stays with you. Please choose another.");
    }

    @Test
    void commandRepliesMatch() {
        String pn = CardEmojis.PN.toString();
        assertThat(en(Msg.of("transaction.command.sentToPlayArea")
                        .with("player", Arg.raw(P))
                        .with("pnEmoji", Arg.emoji(CardEmojis.PN))
                        .with("pn", Arg.raw("Alliance"))
                        .with("target", Arg.raw(O))))
                .isEqualTo(P + " sent " + pn + "_" + "Alliance" + "_" + " directly to the play area of " + O + ".");
        assertThat(en(Msg.of("transaction.command.sentToHand")
                        .with("player", Arg.raw(P))
                        .with("pnEmoji", Arg.emoji(CardEmojis.PN))
                        .with("target", Arg.raw(O))))
                .isEqualTo(P + " sent " + pn + "a promissory note" + " to the hand of " + O + ".");
        assertThat(en(Msg.of("transaction.debt.iconSet")
                        .with("player", Arg.raw(P))
                        .with("pool", Arg.raw("Shark Loans"))
                        .with("icon", Arg.raw(":tg:"))))
                .isEqualTo(P + " is setting the \"" + "Shark Loans" + "\" icon to " + ":tg:" + ".");
        assertThat(en(Msg.of("transaction.pn.showAll.header")
                        .with("game", Arg.raw("pbd1"))
                        .with("name", Arg.raw("Alice"))))
                .isEqualTo("Game: pbd1\nPlayer: Alice\nShowed Promissory Notes:");
        assertThat(en(Msg.of("transaction.pn.showAll.entry")
                        .with("index", Arg.raw("1"))
                        .with("pn", Arg.raw("Ceasefire"))
                        .with("owner", Arg.raw("red"))))
                .isEqualTo("1" + ". " + "Ceasefire" + " (original owner " + "red" + ")");
    }

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }
}
