package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the official action card resolutions of ButtonHelperActionCards (1-6c). Each expected value is the
 * text the old code concatenated, written as its old expression, so English stays byte-identical. "P" stands in for
 * a rendered player.
 */
class ActionCardResolveTextTest extends BaseTi4Test {

    @Test
    void repealLawKeepsTheLawIdWhenTheTitleChangesLanguage() {
        Game game = new Game();
        game.newGameSetup();
        game.getLaws().put("shared_research", 37);
        var english = ButtonHelperActionCards.getRepealLawButtons(game).getFirst();
        assertThat(english.getLabel()).isEqualTo("SHARED RESEARCH");
        game.setLanguage("ru");
        var russian = ButtonHelperActionCards.getRepealLawButtons(game).getFirst();
        assertThat(russian.getLabel()).isEqualTo("СОВМЕСТНЫЕ ИССЛЕДОВАНИЯ");
        assertThat(russian.getCustomId()).isEqualTo("repealLaw_37").isEqualTo(english.getCustomId());
    }

    @Test
    void damagedSelectsMatch() {
        for (boolean damaged : new boolean[] {false, true}) {
            assertThat(en(Msg.of("ac.resolve.luckyShot.removed")
                            .with("damaged", damaged ? "yes" : "no")
                            .with("unit", Arg.raw("<dd>"))
                            .with("owner", Arg.raw("red"))
                            .with("tile", Arg.raw("Jord (101)"))))
                    .isEqualTo((damaged ? "A damaged " : "") + "<dd>" + " owned by " + "red" + " in tile "
                            + "Jord (101)" + " was removed via the _Lucky Shot_ action card. How lucky!");
            assertThat(en(player(Msg.of("ac.resolve.scuttle.removed"))
                            .with("damaged", damaged ? "yes" : "no")
                            .with("unit", Arg.raw("<dd>"))
                            .with("tile", Arg.raw("Jord"))))
                    .isEqualTo((damaged ? "A damaged " : "") + "<dd>" + " in tile " + "Jord"
                            + " was removed via the _Scuttle_ action card by " + "P" + ".");
        }
    }

    @Test
    void courageousChosenMatches() {
        String plain =
                "P" + " has chosen the recently deceased " + "cruiser" + ", which hits on a " + "7" + ", to roll dice.";
        String valiant = "P" + " has chosen the recently deceased " + "cruiser" + ", which hits on a " + "7"
                + ", to have been the target of the _Valiant Genome_.";
        assertThat(en(courageous(false))).isEqualTo(plain);
        assertThat(en(courageous(true))).isEqualTo(valiant);
    }

    @Test
    void impersonationAndDiplomaticPressureMatch() {
        for (boolean plausible : new boolean[] {false, true}) {
            String old = "P" + " drew a secret objective"
                    + (plausible ? ", and then drew a second secret objective due to **Plausible Deniability**" : "")
                    + ".";
            assertThat(en(player(Msg.of("ac.resolve.impersonation.drew"))
                            .with("plausibleDeniability", plausible ? "yes" : "no")))
                    .isEqualTo(old);
        }
        assertThat(en(pressure(false)))
                .isEqualTo("P" + ", you are being forced to give a promissory note to " + "<hacan>"
                        + ". Please choose which promissory note you wish to send.");
        assertThat(en(pressure(true)))
                .isEqualTo(
                        "P"
                                + ", you are being forced to give a promissory note to somebody. Please choose which promissory note you wish to send.");
    }

    @Test
    void salvageCountsMatch() {
        for (int comm : new int[] {1, 2, 4}) {
            assertThat(en(player(Msg.of("ac.resolve.salvage.stole"))
                            .with("count", Arg.count(comm))
                            .with("target", Arg.raw("<mentak>"))))
                    .isEqualTo("P" + " has stolen " + comm + " commodit" + (comm == 1 ? "y" : "ies") + " from "
                            + "<mentak>" + " with _Salvage_.");
            assertThat(en(player(Msg.of("ac.resolve.salvage.stolePublic"))
                            .with("count", Arg.count(comm))
                            .with("target", Arg.raw("T"))))
                    .isEqualTo("P" + " has somehow managed to use _Salvage_ to steal " + comm + " commodit"
                            + (comm == 1 ? "y" : "ies") + " from " + "T" + ".");
        }
    }

    @Test
    void spyJokeLineMatches() {
        for (boolean struck : new boolean[] {false, true}) {
            assertThat(en(player(Msg.of("ac.resolve.spy.mustSend")).with("struck", struck ? "yes" : "no")))
                    .isEqualTo(
                            "P"
                                    + ", you've been hit by" + (struck ? ", you've been struck by" : "")
                                    + " an ability which forces you to send a random action card to another player. Press the button to send a random action card to that player.");
        }
    }

    @Test
    void prePlayOffersMatch() {
        String[][] cases = {
            {"Summit", "strategyPhase", "Start-of-strategy-phase"},
            {"Bounty Contracts", "statusPhase", "Start-of-status-phase"},
            {"Reverse", "splice", "Start of a splice"},
        };
        for (String[] c : cases) {
            assertThat(en(player(Msg.of("ac.resolve.prePlay.offer"))
                            .with("card", Arg.raw(c[0]))
                            .with("window", c[1])))
                    .isEqualTo("P"
                            + ", you have the option to pre-play _" + c[0] + "_."
                            + " " + c[2]
                            + " is an awkward timing window for async, so if you intend to play it, it's best to pre-play it now."
                            + " Feel free to ignore this message if you don't intend to play it any time soon.");
            assertThat(en(Msg.of("ac.resolve.prePlay.button").with("card", Arg.raw(c[0]))))
                    .isEqualTo("Pre-Play " + c[0]);
        }
        assertThat(en(player(Msg.of("ac.resolve.publicDisgrace.preAssignOffer"))))
                .isEqualTo(
                        "P"
                                + ", you have the option to pre-assign which strategy card you will Publicly Disgrace."
                                + " _Public Disgrace_ is an awkward timing window for async, so if you intend to play it, it's best to pre-play it now."
                                + " Feel free to ignore this message if you don't intend to play it any time soon or are unsure of the target. "
                                + " If you use these buttons, you will then be given the option for it to only trigger on a particular player.");
    }

    @Test
    void typeSelectLabelsMatch() {
        String[][] fragments = {
            {"cultural", "Cultural"}, {"industrial", "Industrial"}, {"hazardous", "Hazardous"}, {"unknown", "Unknown"}
        };
        for (String[] f : fragments) {
            assertThat(en(Msg.of("ac.resolve.seizeArtifact.seize.button")
                            .with("type", f[0])
                            .with("fragment", Arg.raw("crf1"))))
                    .isEqualTo("Seize " + f[1] + " (" + "crf1" + ")");
        }
        String[][] decks = {
            {"industrial", "Industrial"}, {"cultural", "Cultural"}, {"hazardous", "Hazardous"}, {"frontier", "Frontier"}
        };
        for (String[] d : decks) {
            assertThat(en(Msg.of("ac.resolve.professionalArcheologists.explore.button")
                            .with("type", d[0])))
                    .isEqualTo("Explore " + d[1]);
        }
    }

    @Test
    void unstablePlanetPublicMatches() {
        for (boolean didExhaust : new boolean[] {false, true}) {
            for (int amountToKill : new int[] {0, 1, 3}) {
                assertThat(en(player(Msg.of("ac.resolve.unstablePlanet.public"))
                                .with("planet", Arg.raw("Mehar Xull"))
                                .with("exhausted", didExhaust ? "yes" : "no")
                                .with("count", Arg.count(amountToKill))
                                .with("target", Arg.raw("T"))))
                        .isEqualTo("P" + " has destabilised " + "Mehar Xull" + ", "
                                + (didExhaust ? "exhausting it" : "which was already exhausted") + ", and "
                                + (amountToKill == 0 ? "did not kill any" : "killed " + amountToKill)
                                + " infantry belonging to " + "T" + ".");
            }
        }
    }

    @Test
    void plagueMatches() {
        String[][] severities = {
            {"none", ""},
            {"inconsequential", "n inconsequential"},
            {"catastrophic", " catastrophic"},
            {"minor", " minor"},
            {"major", " major"},
            {"typical", " typical"},
        };
        for (String[] sv : severities) {
            assertThat(en(player(Msg.of("ac.resolve.plague.target"))
                            .with("planet", Arg.raw("Jord"))
                            .with("severity", sv[0])
                            .with("count", Arg.raw("3"))))
                    .isEqualTo("P" + ", your planet " + "Jord" + " suffered a" + sv[1] + " _Plague_ and you lost " + 3
                            + " infantry.");
        }
        for (int hits : new int[] {0, 1, 2}) {
            assertThat(en(player(Msg.of("ac.resolve.plague.actor"))
                            .with("planet", Arg.raw("Jord"))
                            .with("count", Arg.count(hits))))
                    .isEqualTo("P" + ", you _Plague_'d " + "Jord" + " and got " + StringHelper.pluralize(hits, "hit"));
        }
        for (boolean nice : new boolean[] {false, true}) {
            assertThat(en(Msg.of("ac.resolve.plague.rolled")
                            .with("unit", Arg.raw("<inf>"))
                            .with("dice", Arg.raw("<d6><d9>"))
                            .with("nice", nice ? "yes" : "no")))
                    .isEqualTo("<inf>" + " rolled " + "<d6><d9>" + (nice ? " (nice)" : "") + ".");
        }
    }

    @Test
    void crippleMatches() {
        for (int amount : new int[] {0, 1, 2}) {
            assertThat(en(cripple("ac.resolve.cripple.actor", amount)))
                    .isEqualTo("P" + ", you crippled " + "Jord"
                            + (amount > 0 ? " and killed " + amount + " PDS." : ". There were no PDS to kill."));
            assertThat(en(cripple("ac.resolve.cripple.target", amount)))
                    .isEqualTo("P" + ", your planet " + "Jord" + " was crippled"
                            + (amount > 0 ? " killing " + amount + " of your PDS." : ". There were no PDS to kill."));
            assertThat(en(cripple("ac.resolve.cripple.public", amount).with("target", Arg.raw("T"))))
                    .isEqualTo("P" + ", you crippled " + "Jord" + " owned by " + "T"
                            + (amount > 0
                                    ? " and killed " + amount + " PDS."
                                    : ". There were no " + "T" + " PDS to kill."));
        }
    }

    @Test
    void stormAndTradeGoodCountsMatch() {
        for (int amount : new int[] {0, 1, 3}) {
            for (int hits : new int[] {0, 1, 2}) {
                assertThat(en(player(Msg.of("ac.resolve.micrometeoroidStorm.target"))
                                .with("fighters", Arg.count(amount))
                                .with("system", Arg.raw("S"))
                                .with("count", Arg.count(hits))))
                        .isEqualTo("P" + ", your fighter" + (amount == 1 ? "" : "s") + " in " + "S"
                                + " were hit by a storm and you lost " + StringHelper.pluralize(hits, "fighter")
                                + ".");
            }
        }
        for (int count : new int[] {0, 1, 4}) {
            assertThat(en(player(Msg.of("ac.resolve.uprising.gainedTradeGoods"))
                            .with("count", Arg.count(count))
                            .with("old", Arg.raw("2"))
                            .with("new", Arg.raw(String.valueOf(2 + count)))))
                    .isEqualTo("P" + " gained " + StringHelper.pluralize(count, "trade good") + " (" + 2 + "->"
                            + (2 + count) + ").");
            for (boolean tied : new boolean[] {false, true}) {
                assertThat(en(player(Msg.of("ac.resolve.miningInitiative.gained"))
                                .with("count", Arg.count(count))
                                .with("old", Arg.raw("2"))
                                .with("new", Arg.raw(String.valueOf(2 + count)))
                                .with("planet", Arg.raw("mr"))
                                .with("tied", tied ? "yes" : "no")))
                        .isEqualTo("P" + " gained " + StringHelper.pluralize(count, "trade good") + " (" + 2 + "->"
                                + (2 + count) + ") from mining " + "mr" + (tied ? " or whatever" : "") + ".");
            }
        }
    }

    @Test
    void explorationRiderMatches() {
        assertThat(en(player(Msg.of("ac.resolve.explorationRider.choose")).with("which", "first")))
                .isEqualTo("P" + ", choose a non-cultural planet to explore with _Exploration Rider_.");
        assertThat(en(player(Msg.of("ac.resolve.explorationRider.choose")).with("which", "last")))
                .isEqualTo("P" + ", choose " + "1 more different non-cultural planet"
                        + " to explore with _Exploration Rider_.");
        assertThat(en(player(Msg.of("ac.resolve.explorationRider.choose")).with("which", "another")))
                .isEqualTo("P" + ", choose " + "another different non-cultural planet"
                        + " to explore with _Exploration Rider_.");
        for (String trait : new String[] {"industrial", "hazardous"}) {
            for (boolean both : new boolean[] {false, true}) {
                assertThat(en(Msg.of("ac.resolve.explorationRider.explore.button")
                                .with("planet", Arg.raw("Jord"))
                                .with("trait", both ? trait : "none")))
                        .isEqualTo("Explore " + "Jord"
                                + (both ? " As " + Character.toUpperCase(trait.charAt(0)) + trait.substring(1) : ""));
            }
            assertThat(en(Msg.of("ac.resolve.explorationRider.exploreBreakthrough.button")
                            .with("trait", trait)
                            .with("planet", Arg.raw("Jord"))))
                    .isEqualTo("Explore " + trait + " Discard On " + "Jord" + " With Breakthrough");
        }
    }

    @Test
    void reverseSummaryKeepsItsNewlines() {
        assertThat(en(Msg.of("ac.resolve.reverse.picked")
                        .with("game", Arg.raw("pbd1"))
                        .with("user", Arg.raw("someone"))
                        .with("card", Arg.raw("<card>"))))
                .isEqualTo("Game: " + "pbd1" + " " + "Player: " + "someone" + "\n" + "Card picked from discards: "
                        + "<card>" + "\n");
    }

    @Test
    void everyAssassinateJokeExists() {
        // The handler picks ac.resolve.assassinateReps.joke.0 .. .14 at random; a missing key would render raw.
        for (int i = 0; i < 15; i++) {
            assertThat(en(player(Msg.of("ac.resolve.assassinateReps.joke." + i))))
                    .startsWith("P, ")
                    .doesNotContain("ac.resolve");
        }
    }

    private static Msg courageous(boolean valiant) {
        return player(Msg.of("ac.resolve.courageous.chosen"))
                .with("unit", Arg.raw("cruiser"))
                .with("hitsOn", Arg.raw("7"))
                .with("valiantGenome", valiant ? "yes" : "no");
    }

    private static Msg pressure(boolean fog) {
        return player(Msg.of("ac.resolve.diplomaticPressure.forced"))
                .with("fog", fog ? "yes" : "no")
                .with("receiver", Arg.raw("<hacan>"));
    }

    private static Msg cripple(String key, int amount) {
        return player(Msg.of(key)).with("planet", Arg.raw("Jord")).with("count", Arg.count(amount));
    }

    private static Msg player(Msg msg) {
        return msg.with("player", Arg.raw("P"));
    }

    private static String en(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }
}
