package ti4.discord.interactions.buttons.handlers.agenda;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the agenda handler and resolver texts (1-9c). Each expected value is the text the old code built,
 * written as its old expression, so English output stays byte-identical (typos and doubled words included).
 */
class AgendaResolveTextTest extends BaseTi4Test {

    private static final String REP = "<@P>";

    @Test
    void armsReductionMatchesTheOldConcatenation() {
        for (int cruisers = 0; cruisers <= 3; cruisers++) {
            for (int dreads = 0; dreads <= 3; dreads++) {
                if (cruisers == 0 && dreads == 0) continue;
                // The old code appended the second clause straight after the first, repeating the player.
                String old = "";
                if (cruisers > 0) {
                    old = REP + ", please remove " + StringHelper.pluralize(cruisers, "excess cruiser");
                }
                if (dreads > 0) {
                    if (old.isEmpty()) {
                        old = REP + ", please remove " + StringHelper.pluralize(dreads, "excess dreadnought");
                    } else {
                        old += REP + " and " + StringHelper.pluralize(dreads, "excess dreadnought");
                    }
                }
                old += ".";
                assertThat(en(Msg.of("agenda.resolve.armsReduction.remove")
                                .with("player", Arg.raw(REP))
                                .with("cruisers", Arg.count(cruisers))
                                .with("dreadnoughts", Arg.count(dreads))))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void secretMadePublicMatches() {
        for (boolean fow : new boolean[] {false, true}) {
            String old = "_Become a Martyr_ has been made in to a public objective (12).";
            if (!fow) {
                old += "\n-# " + REP
                        + " has been marked as having scored this, and it no longer counts towards their secret objective limit.";
            }
            assertThat(en(Msg.of("agenda.resolve.secret.madePublic")
                            .with("player", Arg.raw(REP))
                            .with("objective", Arg.raw("Become a Martyr"))
                            .with("index", Arg.raw("12"))
                            .with("fow", fow ? "yes" : "no")))
                    .isEqualTo(old);
        }
    }

    @Test
    void disarmamentMatches() {
        for (boolean fow : new boolean[] {false, true}) {
            for (int count : new int[] {0, 1, 3}) {
                String old = "Destroyed all ground forces (UU) on jord, and gave " + REP + " "
                        + StringHelper.pluralize(count, "trade good") + (fow ? "" : " in compensation") + ".";
                assertThat(en(Msg.of("agenda.resolve.disarmament.destroyed")
                                .with("player", Arg.raw(REP))
                                .with("units", Arg.raw("UU"))
                                .with("planet", Arg.raw("jord"))
                                .with("count", Arg.count(count))
                                .with("fow", fow ? "yes" : "no")))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void electSecretAndWarrantMatch() {
        for (boolean fow : new boolean[] {false, true}) {
            for (boolean second : new boolean[] {false, true}) {
                String old = fow
                        ? "The elected player drew a secret objective."
                        : REP + " drew a secret objective as the elected player.";
                if (second) old += " They drew a second secret objective due to **Plausible Deniability**.";
                assertThat(en(Msg.of("agenda.resolve.electSecret.drew")
                                .with("player", Arg.raw(REP))
                                .with("fow", fow ? "yes" : "no")
                                .with("second", second ? "yes" : "no")))
                        .isEqualTo(old);
            }
            String oldWarrant = (fow ? "The elected player" : REP)
                    + " has drawn 2 secret objectives, and their secret objective info is now public.";
            assertThat(en(Msg.of("agenda.resolve.warrant.drew")
                            .with("player", Arg.raw(REP))
                            .with("fow", fow ? "yes" : "no")))
                    .isEqualTo(oldWarrant);
        }
    }

    @Test
    void checksAndBalancesMatches() {
        for (boolean fow : new boolean[] {false, true}) {
            String old = REP + " was given Leadership" + (!fow ? " by :emoji:" : "") + ".";
            assertThat(en(Msg.of("agenda.checksAndBalances.given")
                            .with("recipient", Arg.raw(REP))
                            .with("card", Arg.raw("Leadership"))
                            .with("giver", Arg.raw(":emoji:"))
                            .with("fow", fow ? "yes" : "no")))
                    .isEqualTo(old);
        }
    }

    @Test
    void resolutionTextsMatch() {
        assertThat(en(Msg.of("agenda.resolve.resolving").with("outcome", Arg.raw("For"))))
                .isEqualTo("Resolving vote for \"For\".");
        assertThat(en(Msg.of("agenda.resolve.resolvingStrategyCard").with("card", Arg.raw("Warfare"))))
                .isEqualTo("Resolving vote for \"**Warfare**\".");
        assertThat(en(Msg.of("agenda.resolve.flipAgenda.button").with("number", Arg.raw("1234"))))
                .isEqualTo("Flip Agenda #1234");
        assertThat(en(Msg.of("agenda.resolve.nextSteps")))
                .isEqualTo("Click the buttons for next steps after you're done resolving Riders.");
        assertThat(en(Msg.of("agenda.resolve.riders.fogPinged"))).isEqualTo("Sent pings to all those who Rider'd.");
        assertThat(en(Msg.of("agenda.resolve.miscount.repealed").with("law", Arg.raw("Minister of War"))))
                .isEqualTo(
                        "# Repealed the _" + "Minister of War"
                                + "_ law.\nIt will will now be revealed for the purposes of revoting.\n-# It is technically still in effect during the revote, if relevant.");
        assertThat(en(Msg.of("agenda.resolve.artifact.roll").with("gamePing", Arg.raw("@game "))))
                .isEqualTo("@game " + "Click this button to roll for _Ixthian Artifact_! 🥁");
        assertThat(en(Msg.of("agenda.resolve.economicEquality.set")
                        .with("gamePing", Arg.raw("@game"))
                        .with("tg", Arg.raw("5"))))
                .isEqualTo("@game" + ", all players' trade goods have been set to " + 5 + ".");
        assertThat(en(Msg.of("agenda.resolve.loseFleetTokensTo")
                        .with("player", Arg.raw(REP))
                        .with("limit", Arg.raw("4"))))
                .isEqualTo(REP + ", please lose command tokens from your fleet pool until you are at 4 total.");
        assertThat(en(Msg.of("agenda.vote.planetOwnerChosen").with("owner", Arg.raw("red"))))
                .isEqualTo("Choosing to vote for one of " + "red"
                        + "'s planets. Please use the buttons to choose the planet you wish to vote for.");
        assertThat(en(Msg.of("agenda.vote.upToVote.planetOwner").with("player", Arg.raw(REP))))
                .isEqualTo(REP + " is up to vote."
                        + " Since there are too many planets in the game to represent all as buttons,"
                        + " please use the buttons to choose the player who controls the planet you wish to vote for."
                        + " You will then be given a list of their planets to vote for.");
        assertThat(en(Msg.of("agenda.resolve.redistribution.dmz").with("planet", Arg.raw("Hope's End"))))
                .isEqualTo("Because " + "Hope's End" + " is the _Demilitarized Zone_"
                        + ", there is no point in choosing a player to place an infantry."
                        + " Feel free to curry favour with another player by claiming you would have chosen them.");
    }

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }
}
