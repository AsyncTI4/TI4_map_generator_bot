package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the agenda "when"/"after" queue, rider, pre-vote, Ixthian Artifact and /agenda command texts (1-9b).
 * Each expected value is the string the old code built, written as its old expression; "<P>" stands in for the
 * player representation.
 */
class AgendaWhensAftersTextTest extends BaseTi4Test {

    private static final String P = "<P>";

    @Test
    void passAllOfferMatchesOldConcatenation() {
        for (int whens : new int[] {0, 1, 2}) {
            for (int afters : new int[] {0, 1, 3}) {
                String old = P
                        + " if you wish, to speed up the Agenda Phase, you can choose now to secretly pass on all \"when\"s and \"after\"s for both agendas in the upcoming Agenda Phase. "
                        + "You may currently play " + StringHelper.pluralize(whens, "\"when\"")
                        + " and " + StringHelper.pluralize(afters, "\"after\"")
                        + ". You will be able to change your mind during the agendas themselves if something unexpected occurs.";
                assertThat(en(Msg.of("agenda.whens.passAllOffer")
                                .with("player", Arg.raw(P))
                                .with("whens", Arg.count(whens))
                                .with("afters", Arg.count(afters))))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void possibleListHeadersMatch() {
        for (int n : new int[] {1, 2}) {
            assertThat(en(Msg.of("agenda.whens.possibleList").with("count", Arg.count(n))))
                    .isEqualTo("The possible \"when\"" + (n == 1 ? "" : "s") + " you may play "
                            + (n == 1 ? "is" : "are") + ":");
            assertThat(en(Msg.of("agenda.afters.possibleList").with("count", Arg.count(n))))
                    .isEqualTo("The possible \"after\"" + (n == 1 ? "" : "s") + " you may play "
                            + (n == 1 ? "is" : "are") + ":");
        }
    }

    @Test
    void decideNowAndReaskMatch() {
        for (int n : new int[] {0, 1, 2}) {
            assertThat(en(Msg.of("agenda.whens.decideNow")
                            .with("player", Arg.raw(P))
                            .with("count", Arg.count(n))))
                    .isEqualTo(P
                            + " now is the time to decide whether or not you will play a \"when\". If you do,"
                            + " the bot will queue your \"when\" to play in the proper order (after those before you in speaker order decline). You may currently"
                            + " play " + StringHelper.pluralize(n, "\"when\"") + ".");
            assertThat(en(Msg.of("agenda.afters.decideNow")
                            .with("player", Arg.raw(P))
                            .with("count", Arg.count(n))))
                    .isEqualTo(P
                            + " now is the time to decide whether or not you will play an \"after\". If you do,"
                            + " the bot will queue your after to play in the proper order (after those before you in speaker order decline). You may currently"
                            + " play " + StringHelper.pluralize(n, "\"after\"") + ".");
            // The old text had no space after the player representation; kept.
            assertThat(en(Msg.of("agenda.afters.reask")
                            .with("player", Arg.raw(P))
                            .with("count", Arg.count(n))))
                    .isEqualTo(P
                            + "due to the recent playing of an \"after\", you are now being asked to decide whether or not you will play an \"after\"."
                            + " You can currently play "
                            + StringHelper.pluralize(n, "\"after\"") + ".");
            assertThat(en(Msg.of("agenda.whens.waiting").with("count", Arg.count(n))))
                    .isEqualTo("The game is currently waiting on " + StringHelper.pluralize(n, "player")
                            + " to decide on \"when\"s.");
        }
    }

    @Test
    void queuedMessagesKeepTheQuotedLabel() {
        assertThat(en(Msg.of("agenda.whens.queued").with("label", Arg.raw("Veto"))))
                .isEqualTo("Successfully queued 'Veto'. You can use this button to unqueue it and pass on \"when\"s.");
        assertThat(en(Msg.of("agenda.afters.queued").with("label", Arg.raw("Galactic Threat"))))
                .isEqualTo("Successfully queued 'Galactic Threat'. You can use this button to unqueue it and pass on"
                        + " \"afters\".");
    }

    @Test
    void explainQueueMatchesTheOldTextBlock() {
        String old = """
            "When"s are any action card or ability that has a timing window of "when an agenda is revealed" and \
            "after"s are any action card or ability that has a timing window of "after an agenda is revealed". All "when"s need to be played (or declined to be played) \
            before any "after"s, and all "after"s need to be played (or declined to be played) before any votes are cast. The bot attempts to facilitate this process \
            via a queue system, so you can queue an "after" to automatically play later, while the game is still waiting on everyone to decline on "when"s. Or you can queue a pre-vote \
            or pre-abstain while the game is waiting on "when"s or "after"s to clear.

            Per rules, "when"s and "after"s get played in a certain order (speaker order). This order \
            can often be relevant (if someone plays a rider before you, that may influence where you play your rider, or even if you play a rider at all).

            This queue system is asking you "if no-one who was in front of you in speaker order played anything, would you play anything?". \
            If your answer is "yes", then it will play your chosen ability when everyone in front of you officially declines to play anything. \
            If someone else in front of you does decide to play something, then your answer will be discarded and you will be asked to reconsider if you wish to play something. \
            If your answer was "no" then by default the system will assume that your answer will remain no, but you can instruct it to ask you again. After you decide on "when"s \
            the system will ask you about "after"s.

            It should be understood that there is little benefit in stalling your decision here. \
            You have as much information as you need to answer the bot's queuestion, and if others provide more information (by playing any "when"s or "after"s) \
            you will be asked to privately decide again at that later point.""";
        assertThat(en(Msg.of("agenda.whens.explain"))).isEqualTo(old);
    }

    @Test
    void allPassedAftersMatch() {
        assertThat(en(Msg.of("agenda.afters.allPassed.voting")))
                .isEqualTo("# All players have passed on \"after\"s." + " Voting will now begin.");
        for (boolean hidden : new boolean[] {false, true}) {
            for (int n : new int[] {1, 3}) {
                String old = "# All players have passed on \"after\"s." + " Still need " + n + " players to prevote"
                        + (hidden ? " or pre-abstain" : "") + ".";
                assertThat(en(Msg.of("agenda.afters.allPassed.needPreVotes")
                                .with("count", Arg.count(n))
                                .with("hidden", hidden ? "yes" : "no")))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void pingNonrespondersMatches() {
        for (boolean voting : new boolean[] {false, true}) {
            for (int num : new int[] {1, 2}) {
                String old = P + " has chosen to issue a reminder ping"
                        + " to those who have not yet responded to \"when\"s or \"after\"s (a total of "
                        + StringHelper.pluralize(num, "player")
                        + "). They have been pinged in their private thread. ";
                if (voting) {
                    old += "The " + StringHelper.pluralize(num + 1, "player")
                            + " who still need to decide on voting were also reminded.";
                }
                assertThat(en(Msg.of("agenda.whens.pingedNonresponders")
                                .with("player", Arg.raw(P))
                                .with("count", Arg.count(num))
                                .with("voting", voting ? "yes" : "no")
                                .with("voters", Arg.count(num + 1))))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void notAskedAgainKeepsTheDoubleSpace() {
        assertThat(en(Msg.of("agenda.afters.notAskedAgain")))
                .isEqualTo(
                        "You will not be asked again by default if someone else plays an \"after\". You can change that "
                                + " and be asked to decide on \"after\"s again when someone else plays an \"after\" by pressing this button.");
    }

    @Test
    void preVoteZealOtherMatches() {
        for (String zeal : List.of("argent", "other")) {
            String since = "argent".equals(zeal) ? "Argent is in this game" : "a player has the **Zeal** ability";
            assertThat(en(Msg.of("agenda.preVote.omega.zealOther")
                            .with("player", Arg.raw(P))
                            .with("zeal", zeal)))
                    .isEqualTo(P
                            + " since this is game is in Omega Phase mode, all non-speaker players who can vote will need to pre-vote using this button before voting can begin. "
                            + "If you cannot vote due to playing a rider or having no votes, or if you are speaker, just ignore this button. "
                            + "Since " + since
                            + ", you can wait to pre-vote until you see what they vote (assuming they can vote).");
            assertThat(en(Msg.of("agenda.preVote.hidden.zealOther")
                            .with("player", Arg.raw(P))
                            .with("zeal", zeal)))
                    .isEqualTo(P
                            + " since this is game is in Hidden Agenda mode, all players will need to pre-vote (or pre-abstain) using these button before voting can begin."
                            + " If you cannot vote due to playing a rider or having no votes just ignore this button."
                            + " Since " + since
                            + ", you can wait to pre-vote until you see what they vote (assuming they can vote).");
        }
        assertThat(" " + en(Msg.of("agenda.preVote.checksAndBalances")))
                .isEqualTo(
                        " **Reminder: _Checks and Balances_ has resolved \"Against\" — you will only be able to ready 3 planets at the end of this agenda phase.**");
    }

    @Test
    void ridersMatch() {
        assertThat(en(Msg.of("agenda.rider.placed")
                        .with("player", Arg.raw(P))
                        .with("rider", Arg.raw("Leadership Rider"))
                        .with("choice", Arg.raw("For"))))
                .isEqualTo(P + " " + "chose to put a " + "Leadership Rider" + " on \"" + "For" + "\".");
        assertThat(en(Msg.of("agenda.rider.placedFog")
                        .with("rider", Arg.raw("Leadership Rider"))
                        .with("choice", Arg.raw("Mr"))))
                .isEqualTo("Chose to put a Leadership Rider on \"Mr\".");
        for (int page : new int[] {0, 2}) {
            String suffix = page > 0 ? " (page " + (page + 1) + ")" : "";
            assertThat(en(Msg.of("agenda.rider.planetOf")
                            .with("owner", Arg.raw("red"))
                            .with("paged", page > 0 ? "yes" : "no")
                            .with("page", String.valueOf(page + 1))))
                    .isEqualTo("Chose to Rider for one of " + "red" + "'s planets. Please choose which one." + suffix);
        }
        assertThat(en(Msg.of("agenda.rider.leaderType.button").with("type", "commander")))
                .isEqualTo("Commander");
        assertThat(en(Msg.of("agenda.rider.system.button").with("position", Arg.raw("304"))))
                .isEqualTo("System 304");
        assertThat(en(Msg.of("agenda.rider.noKeleresRider").with("player", Arg.raw(P))))
                .isEqualTo(P + ", you don't have the _Keleres Rider_.");
    }

    @Test
    void ixthianResultMatches() {
        String techs = "<T>";
        String booms = "<B>";
        for (boolean legacy : new boolean[] {false, true}) {
            for (boolean heart : new boolean[] {false, true}) {
                for (boolean success : new boolean[] {false, true}) {
                    String msg =
                            "## Rolled a " + "<D>" + " for " + (legacy ? "_Legacy of Ixth_" : "_Ixthian Artifact_");
                    if (!heart) {
                        msg += "!" + (success ? techs : booms);
                    } else {
                        msg += "............\n# But the _Heart of Ixth_ has changed the outcome!"
                                + (success ? booms : techs);
                    }
                    assertThat(en(Msg.of("agenda.ixthian.result")
                                    .with("heart", heart ? "yes" : "no")
                                    .with("die", Arg.raw("<D>"))
                                    .with("legacy", legacy ? "yes" : "no")
                                    .with("icons", Arg.raw(success ^ heart ? techs : booms))))
                            .isEqualTo(msg);
                }
            }
        }
    }

    @Test
    void lookHeaderMatches() {
        for (int count : new int[] {1, 2}) {
            assertThat(en(Msg.of("agenda.look.header")
                            .with("player", Arg.raw(P))
                            .with("count", Arg.count(count))))
                    .isEqualTo(P + " here " + (count == 1 ? "is" : "are") + " the agenda" + (count == 1 ? "" : "s")
                            + " you have looked at:");
        }
    }

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }
}
