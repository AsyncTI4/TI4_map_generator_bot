package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the agenda voting texts of AgendaHelper (1-9a). Each expected value is the text the old code built,
 * written as its old expression, so English output stays byte-identical.
 */
class AgendaHelperTextTest extends BaseTi4Test {

    @Test
    void debtTextsMatch() {
        for (int amount : new int[] {1, 3}) {
            assertThat(en(Msg.of("agenda.debt.cleared")
                            .with("amount", raw(amount))
                            .with("debtor", raw("<D>"))
                            .with("creditor", raw("<C>"))
                            .with("remaining", raw(2))))
                    .isEqualTo(amount + " debt owed by <D> to <C> was cleared. 2 debt remains.");
            assertThat(en(sent("agenda.debt.sentTradeGoods", amount)))
                    .isEqualTo("<S> sent " + StringHelper.pluralize(amount, "trade good") + " to <R>.");
            assertThat(en(sent("agenda.debt.sentCommodities", amount)))
                    .isEqualTo("<S> sent " + amount + " commodit" + (amount == 1 ? "y" : "ies") + " to <R>.");
        }
    }

    @Test
    void voteChoiceButtonsMatch() {
        assertThat(en(AgendaHelper.chooseToVoteButton("Sol"))).isEqualTo("Sol Choose To Vote");
        assertThat(en(AgendaHelper.chooseToAbstainButton("Sol", false, false))).isEqualTo("Sol Choose To Abstain");
        assertThat(en(AgendaHelper.chooseToAbstainButton("Sol", false, true))).isEqualTo("Sol Choose To Abstain");
        assertThat(en(AgendaHelper.chooseToAbstainButton("Sol", true, false)))
                .isEqualTo("Sol Choose To Abstain (You have Future Sight)");
        assertThat(en(AgendaHelper.chooseToAbstainButton("Sol", true, true)))
                .isEqualTo("Sol Choose To Abstain (You Have Future Sight)");
        assertThat(en(AgendaHelper.forceAbstainButton(false))).isEqualTo("(For Others) Abstain for this player");
        assertThat(en(AgendaHelper.forceAbstainButton(true))).isEqualTo("(For Others) Abstain For This Player");
    }

    @Test
    void choseOutcomeMatches() {
        String tail = ". Click buttons to exhaust planets and use abilities for votes.";
        assertThat(en(Msg.of("agenda.vote.choseOutcome")
                        .with("outcome", raw("For"))
                        .with("bold", "no")))
                .isEqualTo("Chose to vote for For" + tail);
        assertThat(en(Msg.of("agenda.vote.choseOutcome")
                        .with("outcome", raw("Trade"))
                        .with("bold", "yes")))
                .isEqualTo("Chose to vote for **Trade**" + tail);
        assertThat(en(Msg.of("agenda.vote.choseOutcomeOnly")
                        .with("outcome", raw("Trade"))
                        .with("bold", "yes")))
                .isEqualTo("Chose to vote for **Trade**");
    }

    @Test
    void finalizingVoteMatches() {
        for (boolean prevoting : new boolean[] {false, true}) {
            for (String votes : new String[] {"1", "7"}) {
                String old = "<P> you are currently " + (prevoting ? "pre-" : "") + "voting " + votes + " vote"
                        + ("1".equals(votes) ? "" : "s")
                        + (prevoting
                                ? ". You __must__ confirm this to have your pre-vote logged, or you may modify this number if the bot missed something."
                                : ". You may confirm this, or you may modify this number if the bot missed something.");
                assertThat(en(Msg.of("agenda.vote.finalizing")
                                .with("player", raw("<P>"))
                                .with("prevoting", prevoting ? "yes" : "no")
                                .with("votes", raw(votes))
                                .with("single", "1".equals(votes) ? "yes" : "no")))
                        .isEqualTo(old);
                assertThat(en(Msg.of("agenda.vote.confirm.button")
                                .with("votes", raw(votes))
                                .with("single", "1".equals(votes) ? "yes" : "no")))
                        .isEqualTo("Confirm " + votes + " vote" + ("1".equals(votes) ? "" : "s"));
            }
        }
    }

    @Test
    void ridersMatch() {
        for (boolean scheming : new boolean[] {false, true}) {
            StringBuilder sb = new StringBuilder("<P>");
            sb.append(" due to having a winning _Keleres Rider_, you have been given");
            if (scheming) {
                sb.append(" 2 action cards  (**Scheming** increases this from the normal")
                        .append(" 1 action card; discard buttons have been sent to")
                        .append(" your `#cards-info` thread)");
            } else {
                sb.append(" 1 action card");
            }
            sb.append(" and 2 trade goods ").append("<TG>").append(".");
            assertThat(en(Msg.of("agenda.rider.keleres.won")
                            .with("player", raw("<P>"))
                            .with("scheming", scheming ? "yes" : "no")
                            .with("tg", raw("<TG>"))))
                    .isEqualTo(sb.toString());

            String message = "<P> due to having a winning _Politics Rider_, you have been given ";
            if (scheming) {
                message += "4 action cards (**Scheming** increases this from the normal 1 action ";
                message += "card; discard buttons have been sent to your `#cards-info` thread)";
            } else {
                message += "3 action cards";
            }
            message += " and the <S> Speaker Token";
            assertThat(en(Msg.of("agenda.rider.politics.won")
                            .with("player", raw("<P>"))
                            .with("scheming", scheming ? "yes" : "no")
                            .with("speakerToken", raw("<S>"))))
                    .isEqualTo(message);
        }
        assertThat(en(Msg.of("agenda.rider.gainedTradeGoods")
                        .with("count", Arg.count(3))
                        .with("before", raw(2))
                        .with("after", raw(5))))
                .isEqualTo("Gained " + StringHelper.pluralize(3, "trade good") + " (2 -> **5**).");
    }

    @Test
    void drawAndRevealMatch() {
        for (int count : new int[] {1, 2}) {
            assertThat(en(Msg.of("agenda.draw.drawn").with("player", raw("<P>")).with("count", Arg.count(count))))
                    .isEqualTo("<P> here " + (count == 1 ? "is" : "are") + " the agenda" + (count == 1 ? "" : "s")
                            + " you have drawn:");
        }
        for (String holder : new String[] {"", "<H>"}) {
            String old = !holder.isEmpty()
                    ? "## " + holder + " had **Politics** and placed the agendas in this order: top, bottom."
                    : "## The **Politics** player placed the agendas in this order: top, bottom.";
            assertThat(en(Msg.of("agenda.reveal.politicsOrder")
                            .with("holder", raw(holder))
                            .with("known", holder.isEmpty() ? "no" : "yes")
                            .with("order", raw("top, bottom"))))
                    .isEqualTo(old);
        }
        for (String inDiscard : new String[] {"Confounding", "Confusing"}) {
            assertThat(en(Msg.of("agenda.shenanigans.legalTextInDiscard").with("card", inDiscard)))
                    .isEqualTo("_" + inDiscard + " Legal Text_ was found in the discard pile.");
        }
        assertThat(en(Msg.of("agenda.reveal.electLawNoLaws")
                        .with("ping", raw("@G"))
                        .with("agenda", raw("Minister"))))
                .isEqualTo("@GAn \"elect law\" agenda (Minister) was revealed with no laws in play."
                        + " As such, the agenda has been discarded, and the next agenda is being flipped.");
    }

    @Test
    void voteCountPiecesMatch() {
        Msg count = Msg.of("agenda.voteCount.count")
                .with("emoji", raw("<I>"))
                .with("count", raw(5))
                .with("additional", raw(3))
                .with("sources", raw("(+3 for X)"));
        assertThat(en(count.with("extra", "none"))).isEqualTo("vote count: **<I> 5" + "**");
        assertThat(en(count.with("extra", "votes")))
                .isEqualTo("vote count: **<I> 5" + " + 3** additional votes from: " + "  " + "(+3 for X)");
        assertThat(en(count.with("extra", "notes").with("sources", raw("(X)"))))
                .isEqualTo("vote count: **<I> 5" + "**  " + "(X)");
        assertThat(en(Msg.of("agenda.voteCount.cannotVote").with("text", raw("vote count: **<I> 0**"))))
                .isEqualTo("~~vote count: **<I> 0**~~ (can't vote)");
        assertThat(en(Msg.of("agenda.voteCount.representativeGovernment").with("count", raw(1))))
                .isEqualTo("vote count (_Representative Government_): **1**");
    }

    @Test
    void forcefulAbstentionMatches() {
        for (boolean fog : new boolean[] {false, true}) {
            assertThat(en(Msg.of("agenda.vote.forcefullyAbstained")
                            .with("fog", fog ? "yes" : "no")
                            .with("target", raw(fog ? "" : "<T>"))
                            .with("player", raw("<P>"))))
                    .isEqualTo((fog ? "A player" : "<T>") + " was forcefully abstained by <P>.");
        }
    }

    private static Msg sent(String key, int amount) {
        return Msg.of(key)
                .with("sender", raw("<S>"))
                .with("count", Arg.count(amount))
                .with("receiver", raw("<R>"));
    }

    private static Arg.Value raw(Object value) {
        return Arg.raw(String.valueOf(value));
    }

    private static String en(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }
}
