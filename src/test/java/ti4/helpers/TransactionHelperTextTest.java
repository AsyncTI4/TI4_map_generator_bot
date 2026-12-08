package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the transaction texts of TransactionHelper (1-10a). Each expected value is written as the
 * concatenation the old code built, so the English output stays byte-identical, quirks included.
 */
class TransactionHelperTextTest extends BaseTi4Test {

    private static final String P1 = "<@1> Red";
    private static final String P2 = "<@2> Blue";

    @Test
    void offeredDebtUsesThePluralOfTheOldLoop() {
        for (int amount : new int[] {1, 2}) {
            String tokens = " debt token" + (amount == 1 ? "" : "s");
            assertThat(en(Msg.of("transaction.item.sendDebt").with("count", amount)))
                    .isEqualTo("Send " + amount + tokens + ", for their \"Debt Account\" pool");
            assertThat(en(Msg.of("transaction.item.clearDebt").with("count", amount)))
                    .isEqualTo("Clear " + amount + tokens + ", from their \"Debt Account\" pool");
        }
    }

    @Test
    void sentTradeGoodsAndCommoditiesMatchTheOldLines() {
        for (int amount : new int[] {1, 3}) {
            assertThat(en(sent("transaction.sent.tradeGoods").with("count", amount)))
                    .isEqualTo(P1 + " sent " + StringHelper.pluralize(amount, "trade good") + " to " + P2 + ".");
            assertThat(en(sent("transaction.sent.commodities").with("count", amount)))
                    .isEqualTo(P1 + " sent " + amount + " commodit" + (amount == 1 ? "y" : "ies") + " to " + P2 + ".");
            assertThat(en(sent("transaction.sent.debtCleared").with("count", amount)))
                    .isEqualTo(P1 + " cleared " + StringHelper.pluralize(amount, "debt token") + " owned by " + P2
                            + ", from their \"Debt Account\" pool.");
            assertThat(en(sent("transaction.sent.tradeGoodsInsteadOfCommodities")
                            .with("count", amount)))
                    .isEqualTo(P1 + " sent " + amount + " trade good" + (amount == 1 ? "" : "s") + " to " + P2
                            + " because they didn't have enough commodities to cover the full amount.");
        }
    }

    @Test
    void washUsesTheCorrectCommodityPlural() {
        for (int amount : new int[] {1, 2}) {
            Msg wash = Msg.of("transaction.sent.wash")
                    .with("player", Arg.raw(P1))
                    .with("count", amount)
                    .with("partner", Arg.raw(":blue:"))
                    .with("self", Arg.raw(":red:"))
                    .with("before", "3")
                    .with("after", "5");
            assertThat(en(wash))
                    .isEqualTo(P1 + " washed their " + amount + (amount == 1 ? " commodity" : " commodities")
                            + " with :blue:; :red: trade goods went from 3 to 5.");
        }
    }

    @Test
    void secretObjectiveSpoilerIsASelect() {
        assertThat(en(sent("transaction.sent.secretObjective").with("spoiler", "yes")))
                .isEqualTo(P1 + " sent ||a secret objective|| to " + P2 + ".");
        assertThat(en(sent("transaction.sent.secretObjective").with("spoiler", "no")))
                .isEqualTo(P1 + " sent a secret objective to " + P2 + ".");
    }

    @Test
    void clickPromptMatchesAllFourOldVariants() {
        for (boolean offering : new boolean[] {true, false}) {
            for (boolean more : new boolean[] {true, false}) {
                String old = "### Click something" + (more ? " else" : "") + " that you wish to "
                        + (offering ? "__offer to__ " : "__request from__ ") + "Blue";
                Msg click = Msg.of("transaction.offer.click")
                        .with("player", Arg.raw("Blue"))
                        .with("direction", offering ? "offer" : "request")
                        .with("more", more ? "yes" : "no");
                assertThat(en(click)).isEqualTo(old);
            }
        }
    }

    @Test
    void refusalAssemblesTheOldOptionalSentences() {
        for (boolean cannotCover : new boolean[] {true, false}) {
            for (boolean theirSide : new boolean[] {true, false}) {
                StringBuilder old = new StringBuilder(P1 + ", this offer from Blue can't be accepted.");
                if (cannotCover) old.append("\nYou can't cover:\n- a\n- b");
                if (theirSide) {
                    old.append("\nIt can no longer be completed as it stands on their side; ask them for a new one.");
                }
                old.append("\nPlease reject it, or reject and counter-offer.");
                Msg refusal = Msg.of("transaction.refuse.accepter")
                        .with("player", Arg.raw(P1))
                        .with("offerer", Arg.raw("Blue"))
                        .with("cannotCover", cannotCover ? "yes" : "no")
                        .with("items", Arg.raw("a\n- b"))
                        .with("theirSide", theirSide ? "yes" : "no");
                assertThat(en(refusal)).isEqualTo(old.toString());
            }
        }
    }

    @Test
    void pillageLineJoinsOneOrTwoVictims() {
        assertThat(en(pillage("Red", ""))).isEqualTo("> • :tg: possibly pillaged from Red by Mentak");
        assertThat(en(pillage("Red", "Blue"))).isEqualTo("> • :tg: possibly pillaged from Red and Blue by Mentak");
    }

    @Test
    void quirksAreKept() {
        assertThat(en(Msg.of("transaction.rescind.sent")
                        .with("player", Arg.raw(P1))
                        .with("target", Arg.raw("Blue"))))
                .isEqualTo(P1 + "you rescinded the latest offer to Blue");
        assertThat(en(Msg.of("transaction.old.relics"))).isEqualTo(" Click the relics you wish to send.");
        assertThat(en(Msg.of("transaction.old.planet").with("period", "no")))
                .isEqualTo("Please choose the planet you wish to send");
        assertThat(en(Msg.of("transaction.promissoryNotes.noSwap").with("period", "no")))
                .isEqualTo("A reminder that you cannot swap _Supports For The Thrones_ in this game");
        assertThat(en(Msg.of("transaction.item.unknown").with("item", Arg.raw("x"))))
                .isEqualTo(" some odd thing: `x`");
        assertThat(en(Msg.of("transaction.button.washComms"))).isEqualTo("Wash Both Players' Commodities");
        assertThat(en(Msg.of("transaction.details.valueOffer"))).isEqualTo("The deal is that I ");
    }

    @Test
    void offerHeadersKeepTheirCapitalisation() {
        assertThat(en(Msg.of("transaction.offer.current").with("offer", Arg.raw("x"))))
                .isEqualTo("Current Transaction Offer is:\nx");
        assertThat(en(Msg.of("transaction.offer.currentLowercase").with("offer", Arg.raw("x"))))
                .isEqualTo("Current transaction offer is:\nx");
    }

    private static Msg sent(String key) {
        return Msg.of(key).with("player", Arg.raw(P1)).with("target", Arg.raw(P2));
    }

    private static Msg pillage(String first, String second) {
        return Msg.of("transaction.pillage.line")
                .with("tg", Arg.raw(":tg:"))
                .with("first", Arg.raw(first))
                .with("second", Arg.raw(second))
                .with("hasSecond", second.isEmpty() ? "no" : "yes")
                .with("pillager", Arg.raw("Mentak"));
    }

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }
}
