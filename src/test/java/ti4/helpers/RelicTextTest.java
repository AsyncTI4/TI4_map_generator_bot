package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for row 1-7b: the explore handler, relic and /relic texts whose English is built from selects, plurals or
 * several arguments. Each expected value is the old concatenation, written as the old code built it.
 */
class RelicTextTest extends BaseTi4Test {

    private static final String P = "<@1> Player";

    @Test
    void fragmentsSentMatchesTheOldConcatenation() {
        for (int count : new int[] {1, 2, 3}) {
            String old = P + " sent " + count + " cultural " + "<:cf:1>" + " relic fragment" + (count == 1 ? "" : "s")
                    + " to " + "<@2> Other";
            assertThat(en(Msg.of("explore.relic.fragments.sent")
                            .with("sender", Arg.raw(P))
                            .with("receiver", Arg.raw("<@2> Other"))
                            .with("count", Arg.count(count))
                            .with("trait", Arg.raw("cultural"))
                            .with("emoji", Arg.raw("<:cf:1>"))))
                    .isEqualTo(old);
        }
    }

    @Test
    void purgedOneFragmentMatchesEveryTraitAndTheUnknownId() {
        String[][] traits = {{"cultural", " a "}, {"hazardous", " a "}, {"industrial", " an "}, {"unknown", " an "}};
        for (String[] trait : traits) {
            for (boolean supermassive : new boolean[] {false, true}) {
                // Old: rep + " purged " + article + (supermassive ? "supermassive " : "") + emoji + trait + " relic
                // fragment."
                String old = P + " purged " + trait[1] + (supermassive ? "supermassive " : "") + "<:e:1>" + trait[0]
                        + " relic fragment.";
                assertThat(en(purgedOne(trait[0], supermassive, "<:e:1>", "x"))).isEqualTo(old);
            }
        }
        // An unrecognized fragment id was appended after a space: " purged " + ' ' + id.
        assertThat(en(purgedOne("other", false, "", "oddfrag")))
                .isEqualTo(P + " purged " + ' ' + "oddfrag" + " relic fragment.");
    }

    @Test
    void purgedManyFragments() {
        assertThat(en(Msg.of("explore.relic.fragments.purgedMany")
                        .with("player", Arg.raw(P))
                        .with("fragments", Arg.raw("<:c:1><:c:1> odd"))))
                .isEqualTo(P + " purged " + "<:c:1><:c:1> odd" + " relic fragments.");
    }

    @Test
    void silverFlameRollMatchesTheOldFormat() {
        for (boolean marbles : new boolean[] {false, true}) {
            for (int buttons : new int[] {1, 2}) {
                String old = "## " + P + " rolled " + "<:d10:1>" + " for _The Silver Flame_! ";
                if (marbles) {
                    old += "\nEnjoy all the marbles.";
                }
                old += "\nPlease resolve with %s.";
                old = String.format(old, buttons == 1 ? "this button" : "these buttons");
                assertThat(en(Msg.of("explore.relic.silverFlame.rolled")
                                .with("player", Arg.raw(P))
                                .with("dice", Arg.raw("<:d10:1>"))
                                .with("marbles", marbles ? "yes" : "no")
                                .with("buttons", buttons == 1 ? "one" : "other")))
                        .isEqualTo(old);
            }
        }
    }

    @Test
    void silverFlamePurgeAndScore() {
        String base = "## " + "Flame" + " was used to purge the " + "<:f:1>" + " home system in " + "pbd1" + ".";
        assertThat(en(purged("no"))).isEqualTo(base);
        assertThat(en(purged("yes"))).isEqualTo(base + "\n" + "Also purged the following units from the game:");

        String flame = "The Silver Flame";
        assertThat(en(Msg.of("explore.relic.silverFlame.scored")
                        .with("player", Arg.raw(P))
                        .with("added", "no")))
                .isEqualTo(P + " scored \"" + flame + "\".");
        assertThat(en(Msg.of("explore.relic.silverFlame.scored")
                        .with("player", Arg.raw(P))
                        .with("added", "yes")))
                .isEqualTo("Custom PO \"" + flame + "\" has been added." + "\n" + P + " scored \"" + flame + "\".");
    }

    @Test
    void heartOfIxthExhaustForms() {
        String[][] uses = {
            {"none", "."}, {"plus", " to add one to a die roll."}, {"minus", " to subtract one from a die roll."}
        };
        for (String[] use : uses) {
            assertThat(en(Msg.of("explore.relic.heartOfIxth.exhausted")
                            .with("player", Arg.raw(P))
                            .with("relic", Arg.raw("Heart"))
                            .with("use", use[0])))
                    .isEqualTo(P + " exhausted " + "Heart" + use[1]);
        }
        assertThat(en(Msg.of("explore.relic.heartOfIxth.exhaustSuffix.button").with("label", Arg.raw("Gain 1 VP"))))
                .isEqualTo("Gain 1 VP" + " [Exhaust Heart of Ixth]");
        assertThat(en(Msg.of("explore.relic.heartOfIxth.warning")
                        .with("player", Arg.raw(P))
                        .with("heart", Arg.raw("<@3> Heart"))))
                .isEqualTo("### ATTENTION " + P + ":\n" + "<@3> Heart"
                        + " has access to _Heart of Ixth_ and is able to change the outcome of your die roll. "
                        + "Check with this player before resolving to make sure you choose the appropriate result.");
    }

    @Test
    void neuraloopDeckNames() {
        String[][] decks = {
            {"stage1", "stage 1 public objective"},
            {"stage2", "stage 2 public objective"},
            {"secret", "secret objective"},
            {"weird", "weird"}
        };
        for (String[] deck : decks) {
            assertThat(en(Msg.of("explore.relic.neuraloop.choosePurge")
                            .with("player", Arg.raw(P))
                            .with("deck", deck[0])))
                    .isEqualTo(
                            P + ", please choose the relic you wish to purge in order to replace the objective with a "
                                    + deck[1] + ".");
            for (boolean itself : new boolean[] {false, true}) {
                assertThat(en(Msg.of("explore.relic.neuraloop.using")
                                .with("gamePing", Arg.raw("<@&9>"))
                                .with("player", Arg.raw(P))
                                .with("purged", itself ? "itself" : "other")
                                .with("relic", Arg.raw(itself ? "" : "Shard"))
                                .with("deck", deck[0])))
                        .isEqualTo("## " + "<@&9>" + " " + P + " is using _Neuraloop_, purging "
                                + (itself ? "itself" : "Shard")
                                + ", to replace the recently revealed objective with a random " + deck[1] + ".");
            }
        }
    }

    @Test
    void relicGainAndObsidian() {
        for (String verb : new String[] {"drew", "gained"}) {
            assertThat(en(Msg.of("explore.relic.gained")
                            .with("player", Arg.raw(P))
                            .with("relic", Arg.raw("The Obsidian"))
                            .with("verb", verb)))
                    .isEqualTo(P + " " + verb + " the _" + "The Obsidian" + "_ relic.");
        }
        assertThat(en(Msg.of("explore.relic.obsidian.drawn").with("plausibleDeniability", "no")))
                .isEqualTo("A secret objective has been automatically drawn.");
        assertThat(en(Msg.of("explore.relic.obsidian.drawn").with("plausibleDeniability", "yes")))
                .isEqualTo("A secret objective has been automatically drawn."
                        + " Drew a second secret objective due to **Plausible Deniability**.");
        assertThat(en(Msg.of("explore.relic.shard.scored").with("player", Arg.raw(P))))
                .isEqualTo("Custom objective _Shard of the Throne_ has been added.\n" + P
                        + " scored _Shard of the Throne_.");
    }

    @Test
    void bookOfLatvinia() {
        String scored = P + " has scored the \"Book of Latvinia\" custom objective.";
        assertThat(en(Msg.of("explore.relic.bookOfLatvinia.scored")
                        .with("player", Arg.raw(P))
                        .with("added", "no")))
                .isEqualTo(scored);
        assertThat(en(Msg.of("explore.relic.bookOfLatvinia.scored")
                        .with("player", Arg.raw(P))
                        .with("added", "yes")))
                .isEqualTo("Custom objective \"Book of Latvinia\" has been added.\n" + scored);
        for (boolean from : new boolean[] {false, true}) {
            assertThat(en(Msg.of("explore.relic.bookOfLatvinia.groupSpeakerTaken")
                            .with("player", Arg.raw(P))
                            .with("group", Arg.raw("Alpha"))
                            .with("from", from ? "yes" : "no")
                            .with("previous", Arg.raw(from ? "<@4> Prev" : ""))
                            .with("emoji", Arg.raw("<:sp:1>"))))
                    .isEqualTo(P + " took the " + "Alpha" + " speaker token with the _Book of Latvinia_"
                            + (from ? " from " + "<@4> Prev" : "") + ". " + "<:sp:1>");
        }
    }

    @Test
    void relicPurgeCommand() {
        for (boolean discarded : new boolean[] {false, true}) {
            assertThat(en(Msg.of("explore.relic.command.purged")
                            .with("player", Arg.raw(P))
                            .with("discarded", discarded ? "yes" : "no")
                            .with("relic", Arg.raw("Relic"))
                            .with("text", Arg.raw("Text"))))
                    .isEqualTo(P + (discarded ? " discarded _" : " purged the relic _") + "Relic" + "_.\n> " + "Text");
        }
    }

    @Test
    void exploreHandlerTexts() {
        String[][] spends = {
            {"commodity", "commodity"},
            {"darkPact", "commodity (though you may wish to manually spend a trade good instead because of _Dark Pact_)"
            },
            {"tradeGood", "trade good"}
        };
        for (String[] spent : spends) {
            assertThat(en(Msg.of("explore.localFab.spent")
                            .with("player", Arg.raw("<:f:1>"))
                            .with("spent", spent[0])
                            .with("planet", Arg.raw("Jord"))))
                    .isEqualTo("<:f:1>" + " Spent a " + spent[1] + " for a mech on " + "Jord" + ".");
        }
        assertThat(en(Msg.of("explore.functioningBase.spent")
                        .with("player", Arg.raw("<:f:1>"))
                        .with("spent", "tradeGood")))
                .isEqualTo("<:f:1>" + " spent 1 " + "trade good" + " to resolve **Functioning Base**.");
        assertThat(en(Msg.of("explore.functioningBase.nothingToSpend").with("player", Arg.raw("<:f:1>"))))
                .isEqualTo("<:f:1>" + " didn't have any commodities or trade goods to spend, "
                        + "so no action card was drawn.");
        // The gain-token line starts with a space; the old code sent it that way.
        assertThat(en(Msg.of("explore.volatileFuelSource.gainToken").with("tokens", Arg.raw("3/3/2"))))
                .isEqualTo(" Please gain 1 command token. Your current command tokens are " + "3/3/2" + ".");
        assertThat(en(Msg.of("explore.volatileFuelSource.mech")
                        .with("player", Arg.raw(P))
                        .with("tokens", Arg.raw("3/3/2"))))
                .isEqualTo(P + " is using a mech to resolve _Volatile Fuel Source_."
                        + " Please gain 1 command token. Your current command tokens are " + "3/3/2" + ".");
        // Core Mine's infantry line kept its double space.
        assertThat(en(Msg.of("explore.coreMine.infantry")
                        .with("player", Arg.raw(P))
                        .with("change", Arg.raw("(0->1)"))))
                .isEqualTo(P + " is removing an infantry to resolve _Core Mine_. " + " Gained 1 trade good " + "(0->1)"
                        + ".");
        assertThat(en(Msg.of("explore.relic.stellarConverter.regret")
                        .with("player", Arg.raw(P))
                        .with("planet", Arg.raw("Jord"))))
                .isEqualTo(P + " we regret to inform you but " + "Jord" + " has been _Stellar Converter_'d.");
    }

    private static Msg purgedOne(String trait, boolean supermassive, String emoji, String id) {
        return Msg.of("explore.relic.fragments.purgedOne")
                .with("player", Arg.raw(P))
                .with("trait", trait)
                .with("supermassive", supermassive ? "yes" : "no")
                .with("emoji", Arg.raw(emoji))
                .with("id", Arg.raw(id));
    }

    private static Msg purged(String units) {
        return Msg.of("explore.relic.silverFlame.purged")
                .with("relic", Arg.raw("Flame"))
                .with("emoji", Arg.raw("<:f:1>"))
                .with("game", Arg.raw("pbd1"))
                .with("units", units);
    }

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }
}
