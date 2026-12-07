package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the action card play flow, Sabotage window and hand texts moved onto ac.* keys (1-6a). Each expected
 * value is the old concatenation, written as the old code built it, so English output stays byte-identical.
 */
class ActionCardPlayTextTest extends BaseTi4Test {

    private static final String PLAYER = "@Alice";
    private static final String CARD = "Sabotage";

    @Test
    void drawLineMatchesPluralizeAndScheming() {
        for (int count : new int[] {1, 2, 3}) {
            for (boolean scheming : new boolean[] {false, true}) {
                String old = PLAYER + " drew " + StringHelper.pluralize(count, "action card")
                        + (scheming ? " (including one extra because of **Scheming**)" : "") + ".";
                assertThat(en(player(Msg.of("ac.draw.drew"))
                                .with("count", Arg.count(count))
                                .with("scheming", scheming ? "yes" : "no")))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void drawTwoReactionKeepsItsCapitals() {
        assertThat(en(Msg.of("ac.draw.drewTwo").with("scheming", "yes")))
                .isEqualTo("drew 3 Action Cards (**Scheming**) - please discard 1 action card from your hand");
        assertThat(en(Msg.of("ac.draw.drewTwo").with("scheming", "no"))).isEqualTo("drew 2 Action cards");
    }

    @Test
    void randomDiscardMatchesPluralize() {
        for (int count : new int[] {1, 2}) {
            assertThat(en(player(Msg.of("ac.discard.discardedRandom")).with("count", Arg.count(count))))
                    .isEqualTo(PLAYER + " discarded " + StringHelper.pluralize(count, "random action card") + ".");
        }
    }

    @Test
    void handButtonIsValueThenName() {
        assertThat(en(card(Msg.of("ac.hand.card.button")).with("value", Arg.raw("12"))))
                .isEqualTo("(" + 12 + ") " + CARD);
    }

    @Test
    void playedLinePingsOnlyWhenCancelable() {
        for (boolean cancelable : new boolean[] {false, true}) {
            String old = (cancelable ? "@everyone" + ", " : "") + PLAYER + " played " + "the action card _" + CARD + "_"
                    + ".";
            assertThat(en(player(card(Msg.of("ac.play.played")))
                            .with("ping", cancelable ? "yes" : "no")
                            .with("gamePing", Arg.raw("@everyone"))))
                    .isEqualTo(old);
        }
    }

    @Test
    void sabotageButtonsNameTheCancel() {
        for (boolean twilight : new boolean[] {false, true}) {
            String cancelName = twilight ? "Shatter" : "Sabotage";
            String cancel = twilight ? "shatter" : "sabotage";
            assertThat(en(Msg.of("ac.sabotage.no.button").with("cancel", cancel)))
                    .isEqualTo("No " + cancelName);
            assertThat(en(Msg.of("ac.sabotage.pauseTimer.button").with("cancel", cancel)))
                    .isEqualTo("Pause Timer While Waiting For " + cancelName);
            assertThat(en(Msg.of("ac.sabotage.allDiscarded").with("cancel", cancel)))
                    .isEqualTo(
                            twilight
                                    ? "All _Shatter_ cards are in the discard."
                                    : "All _Sabotages_ are in the discard.");
        }
    }

    @Test
    void canceledLineMatchesEachMethod() {
        String prefix = "@everyone, the action card _" + CARD + "_ played by " + "@Bob" + " has been canceled by "
                + PLAYER + " with ";
        assertThat(en(canceled("watcher", "none")))
                .isEqualTo(
                        prefix
                                + "a Watcher (Empyrean mech)! The relevant Watcher should now be removed by the owner. Note that the bot offers buttons to remove any mech, but the owner should remove one that was next to the player who played the action card.");
        // The old code appended " three" to "with ", leaving two spaces.
        assertThat(en(canceled("triune", "none")))
                .isEqualTo(
                        prefix + " three Triune fighters! The relevant fighters should now be removed by the owner.");
        String instinct = prefix + "_Instinct Training_! A command token was removed from strategy pool.";
        assertThat(en(canceled("instinctTraining", "none"))).isEqualTo(instinct);
        assertThat(en(canceled("instinctTraining", "yes"))).isEqualTo(instinct + " The technology is now exhausted.");
        assertThat(en(canceled("instinctTraining", "twilight")))
                .isEqualTo(instinct + " (the Twilight's Fall version of _Instinct Training_ does not exhaust).");
        assertThat(en(canceled("sabotage", "none"))).isEqualTo(prefix + "a _Sabotage_!");
        assertThat(en(canceled("none", "none"))).isEqualTo(prefix);
        assertThat(en(canceled("sabotage", "none").with("targetKnown", "no").with("target", Arg.raw("somebody"))))
                .isEqualTo(prefix.replace("@Bob", "somebody") + "a _Sabotage_!");
    }

    @Test
    void noSaboReasonsNamePlayerOrFog() {
        for (boolean fog : new boolean[] {false, true}) {
            String name = fog ? "Player" : PLAYER;
            assertThat(en(player(Msg.of("ac.sabotage.noSabo.crafty"))
                            .with("fog", fog ? "yes" : "no")
                            .with("emoji", Arg.raw(":yssaril:"))))
                    .isEqualTo(name + " has " + ":yssaril:" + " _Crafty_, and all other players have passed.");
            assertThat(en(player(Msg.of("ac.sabotage.noSabo.nipAndTuck"))
                            .with("fog", fog ? "yes" : "no")
                            .with("commander", Arg.raw("Nip and Tuck"))))
                    .isEqualTo(name + " has access to the Last Bastion commander, " + "Nip and Tuck" + ".");
        }
    }

    @Test
    void reverseEngineerAndTwinningOffers() {
        assertThat(en(player(card(Msg.of("ac.reverseEngineer.offer"))).with("many", "no")))
                .isEqualTo(PLAYER + " you can use _Reverse Engineer_ on " + CARD + ".");
        assertThat(en(player(card(Msg.of("ac.reverseEngineer.offer"))).with("many", "yes")))
                .isEqualTo(PLAYER + " you can use _Reverse Engineer_ on " + "one of the following cards:");
        assertThat(en(player(card(Msg.of("ac.twinning.offer"))).with("many", "no")))
                .isEqualTo(PLAYER + ", you may use _Twinning_ on " + "_" + CARD + "_.");
        assertThat(en(player(card(Msg.of("ac.twinning.offer"))).with("many", "yes")))
                .isEqualTo(PLAYER + ", you may use _Twinning_ on " + "one of the following cards.");
    }

    @Test
    void predictOutcomeDropsTheNameInFog() {
        String tail =
                "lease decide now which outcome you are predicting. If a Sabo occurs, it will automatically erase it. Reminder to also decide on other \"after\"s now.";
        assertThat(en(player(Msg.of("ac.play.predictOutcome")).with("fog", "yes")))
                .isEqualTo("P" + tail);
        assertThat(en(player(Msg.of("ac.play.predictOutcome")).with("fog", "no")))
                .isEqualTo(PLAYER + ", p" + tail);
    }

    @Test
    void forciblyTakeNamesTheVictimWhenKnown() {
        assertThat(en(player(Msg.of("ac.steal.cannotForciblyTake"))
                        .with("known", "yes")
                        .with("victim", Arg.raw("Bob"))))
                .isEqualTo(PLAYER + ", you cannot forcibly take " + "Bob" + "'s" + " Action Cards.");
        assertThat(en(player(Msg.of("ac.steal.cannotForciblyTake"))
                        .with("known", "no")
                        .with("victim", Arg.raw(""))))
                .isEqualTo(PLAYER + ", you cannot forcibly take " + "that player's" + " Action Cards.");
    }

    @Test
    void manipulateInvestmentsCountsTradeGoods() {
        for (int count : new int[] {1, 2}) {
            boolean useSingular = count == 1;
            String old = "Added 1 trade good to **" + "Leadership" + "**. There " + (useSingular ? "is" : "are")
                    + " now " + count + " trade good" + (useSingular ? "" : "s") + " on it.";
            assertThat(en(Msg.of("ac.manipulateInvestments.added")
                            .with("strategyCard", Arg.raw("Leadership"))
                            .with("count", Arg.count(count))))
                    .isEqualTo(old);
        }
    }

    @Test
    void fighterConscriptionAsksForChecksOnlyWhenPlaced() {
        for (int count : new int[] {0, 1, 3}) {
            String old = "Added " + StringHelper.pluralize(count, "fighter") + ".";
            if (count > 0) old += " Please check fleet size and capacity in each of the systems: ";
            assertThat(en(Msg.of("ac.fighterConscription.added")
                            .with("count", Arg.count(count))
                            .with("any", count > 0 ? "yes" : "no")))
                    .isEqualTo(old);
        }
    }

    @Test
    void showAllHeadersMatch() {
        assertThat(en(Msg.of("ac.show.shownTo").with("fog", "yes").with("viewer", Arg.raw("bob"))) + "\n")
                .isEqualTo(
                        "Your action cards were shown to: " + "Someone" + '\n'
                                + "Action cards were presented in the order below. You may reference the number listed when discussing the cards:\n");
        assertThat(en(Msg.of("ac.show.shownToYou").with("game", Arg.raw("pbd1")).with("owner", Arg.raw("alice")))
                        + "\n")
                .isEqualTo("Game: " + "pbd1" + '\n' + "Player: " + "alice" + '\n'
                        + "Showed Action Cards, they were also presented the cards in the order you see them so you may reference the number when talking to them:"
                        + '\n');
    }

    @Test
    void specificDrawFailureMatchesTheOldTextBlock() {
        assertThat(en(Msg.of("ac.draw.specificNotDrawn"))).isEqualTo("""
                Card not drawn. It could be in someone's hand, or you could be using the wrong ID.\

                Remember, you need the word ID (e.g. `scramble` for _Scramble Frequency_) and not the number ID. You may find the word ID with the `/search action_cards` command.\

                -# If it is in the discard, you need a different command, try `/ac pick_from_discard`.""");
    }

    @Test
    void fogPingPromptListsTheTargets() {
        for (boolean cardScope : new boolean[] {false, true}) {
            String scope = cardScope ? "a planet this card can target." : "any planet, including your own.";
            String old = PLAYER + ", ping a target for _" + CARD + "_?\n"
                    + "> " + "P" + " " + scope + "\n"
                    + "> " + "S" + " any system.\n"
                    + "> " + "T" + " any other player.\n"
                    + "> Anything else: pick _No Target_ and use `/fow announce` instead.";
            assertThat(en(player(card(Msg.of("ac.ping.prompt")))
                            .with("planetEmoji", Arg.raw("P"))
                            .with("systemEmoji", Arg.raw("S"))
                            .with("playerEmoji", Arg.raw("T"))
                            .with("scope", cardScope ? "card" : "any")))
                    .isEqualTo(old);
        }
        assertThat(en(player(Msg.of("ac.ping.routeQuestion")).with("audience", "player")))
                .isEqualTo(PLAYER + ", announce this in the main channel, or " + "tell only the targeted player" + "?");
        assertThat(en(player(Msg.of("ac.ping.routeQuestion")).with("audience", "viewers")))
                .isEqualTo(PLAYER + ", announce this in the main channel, or "
                        + "tell only the players who can currently see the targeted system" + "?");
    }

    @Test
    void riseOfAMessiahAndInstinctTraining() {
        String planets = "\n> Jord\n> Moll Primus";
        assertThat(en(player(Msg.of("ac.riseOfAMessiah.added"))
                        .with("infantry", Arg.raw(":inf:"))
                        .with("planets", Arg.raw(planets))))
                .isEqualTo(PLAYER + " added one " + ":inf:" + " to each of: " + planets);
        assertThat(en(Msg.of("ac.sabotage.noInstinctTraining").with("twilight", "yes")))
                .isEqualTo("You clicked the _Instinct Training_ button but you do not have the " + "ability" + ".");
        assertThat(en(Msg.of("ac.sabotage.noInstinctTraining").with("twilight", "no")))
                .isEqualTo("You clicked the _Instinct Training_ button but you do not have the " + "technology" + ".");
    }

    private static Msg canceled(String method, String exhaust) {
        return player(card(Msg.of("ac.sabotage.canceled")))
                .with("gamePing", Arg.raw("@everyone"))
                .with("targetKnown", "yes")
                .with("target", Arg.raw("@Bob"))
                .with("method", method)
                .with("exhaust", exhaust);
    }

    private static Msg player(Msg msg) {
        return msg.with("player", Arg.raw(PLAYER));
    }

    private static Msg card(Msg msg) {
        return msg.with("card", Arg.raw(CARD));
    }

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }
}
