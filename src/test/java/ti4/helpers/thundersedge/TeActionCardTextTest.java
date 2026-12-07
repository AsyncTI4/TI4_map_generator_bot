package ti4.helpers.thundersedge;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the Thunder's Edge and Twilight's Fall action cards of TeHelperActionCards (1-6d). Each expected value
 * is the text the old code concatenated, written as its old expression.
 */
class TeActionCardTextTest extends BaseTi4Test {

    private static final String REP = "<@123> (red)";
    private static final String OTHER = "Blue (blue)";
    private static final String PLANET = "Jord";
    private static final String SYSTEM = "Sol (1a)";

    @Test
    void pleaseResolveAndDeleteIfSabod() {
        for (String card : new String[] {"Crisis", "Stasis", "Extreme Duress"}) {
            assertThat(en(player("ac.resolve.te.pleaseResolve").with("card", Arg.raw(card))))
                    .isEqualTo(REP + ", please resolve _" + card + "_.");
        }
        assertThat(en(Msg.of("ac.resolve.te.deleteIfSabod.button").with("card", Arg.raw("Crisis"))))
                .isEqualTo("Delete These (If Crisis Was Sabo'd)");
        assertThat(en(Msg.of("ac.resolve.te.deleteIfSabod.button").with("card", Arg.raw("Stasis"))))
                .isEqualTo("Delete These (If Stasis Was Sabo'd)");
    }

    @Test
    void extremeDuressConceded() {
        for (int ac : new int[] {0, 1, 4}) {
            for (int tg : new int[] {0, 1, 3}) {
                for (int so : new int[] {0, 1, 2}) {
                    String old = REP + " discarded their " + StringHelper.pluralize(ac, "action card")
                            + ", gave their " + StringHelper.pluralize(tg, "trade good") + " to "
                            + OTHER + ", and showed their "
                            + StringHelper.pluralize(so, "unscored secret objective") + " to them as well.";
                    assertThat(en(player("ac.resolve.te.extremeDuress.conceded")
                                    .with("acs", Arg.count(ac))
                                    .with("tgs", Arg.count(tg))
                                    .with("secrets", Arg.count(so))
                                    .with("target", Arg.raw(OTHER))))
                            .isEqualTo(old);
                }
            }
        }
        assertThat(en(player("ac.resolve.te.extremeDuress.played").with("target", Arg.raw(OTHER))))
                .isEqualTo(REP + " played _Extreme Duress_ on " + OTHER + ".");
    }

    @Test
    void crashLanding() {
        for (String unit : new String[] {"infantry", "mech"}) {
            String unitMessage = "infantry".equals(unit) ? "an infantry" : "a mech";
            assertThat(en(player("ac.resolve.te.crashLanding.crashed")
                            .with("unit", unit)
                            .with("planet", Arg.raw(PLANET))))
                    .isEqualTo(REP + " crashed " + unitMessage + " onto the planet of " + PLANET + ".");
        }
        assertThat(en(Msg.of("ac.resolve.te.crashLanding.mech.button").with("planet", Arg.raw(PLANET))))
                .isEqualTo("Crash Mech on " + PLANET);
        assertThat(en(Msg.of("ac.resolve.te.crashLanding.infantry.button").with("planet", Arg.raw(PLANET))))
                .isEqualTo("Crash Infantry on " + PLANET);
    }

    @Test
    void exchangeProgramPlaced() {
        String base = REP + " placed an infantry into coexistence on the planet of " + PLANET + ". ";
        assertThat(en(player("ac.resolve.te.exchangeProgram.placed")
                        .with("planet", Arg.raw(PLANET))
                        .with("ownerPing", "no")
                        .with("owner", Arg.raw(""))))
                .isEqualTo(base);
        assertThat(en(player("ac.resolve.te.exchangeProgram.placed")
                        .with("planet", Arg.raw(PLANET))
                        .with("ownerPing", "yes")
                        .with("owner", Arg.raw(OTHER))))
                .isEqualTo(base + OTHER + " since this is your planet, you are getting a ping here to let you know.");
        // The partner's prompt keeps its old "reaching and agreement" typo.
        assertThat(en(player("ac.resolve.te.exchangeProgram.choosePlanetPartner")))
                .isEqualTo(REP + ", after reaching and agreement, please choose the planet that you will coexist on.");
    }

    @Test
    void piratesChooseSystem() {
        String start = REP + " choose a system to place the pirates! 🦜☠";
        assertThat(en(pirates("none", 3, 5))).isEqualTo(start);
        assertThat(en(pirates("free", 0, 5))).isEqualTo(start + "\n-# This one is free :)");
        assertThat(en(pirates("cannotDeduct", 3, 1)))
                .isEqualTo(start
                        + "\n-# Could not automatically deduct trade goods, please resolve that manually or undo.");
        for (int cost : new int[] {1, 3}) {
            int tg = 5;
            String old = start + "\n-# Automatically deducted " + cost + " trade good" + (cost > 1 ? "s " : " ") + "("
                    + tg + "->" + (tg - cost) + ")";
            assertThat(en(pirates("deducted", cost, tg))).isEqualTo(old);
        }
    }

    @Test
    void rescueAndPaidNotices() {
        assertThat(en(player("ac.resolve.te.rescue.chooseShip")
                        .with("from", Arg.raw("A"))
                        .with("to", Arg.raw("B"))))
                .isEqualTo(REP + ", please choose the one ship you wish to move from A to B"
                        + " (along with any units it transports).");
        assertThat(en(player("ac.resolve.te.rescue.chooseSystem")))
                .isEqualTo(
                        REP
                                + ", please choose the system that you wish to move the ship from. Reminder that it can't contain a command counter.");
        assertThat(en(player("ac.resolve.te.pirateFleet.paid").with("system", Arg.raw(SYSTEM))))
                .isEqualTo(REP + " paid a fleet of pirates to post up at " + SYSTEM + ".");
        assertThat(en(player("ac.resolve.te.mercenaryContract.paid").with("planet", Arg.raw(PLANET))))
                .isEqualTo(REP + " paid some mercenaries 2 trade goods to post up at " + PLANET + ".");
    }

    @Test
    void brillianceLabels() {
        assertThat(en(Msg.of("ac.resolve.te.brilliance.unlockOneFog.button").with("color", Arg.raw("red"))))
                .isEqualTo("Unlock 1 Breakthrough (red)");
        assertThat(en(Msg.of("ac.resolve.te.brilliance.unlockNamed.button").with("name", Arg.raw("Valefar"))))
                .isEqualTo("Unlock Valefar");
        for (int count : new int[] {2, 3}) {
            assertThat(en(Msg.of("ac.resolve.te.brilliance.unlockMany.button")
                            .with("count", Arg.count(count))
                            .with("name", Arg.raw("Sol"))))
                    .isEqualTo("Unlock " + count + " Sol Breakthroughs");
        }
        assertThat(en(Msg.of("ac.resolve.te.brilliance.ready.button").with("planet", Arg.raw(PLANET))))
                .isEqualTo("Ready " + PLANET);
    }

    private static Msg pirates(String note, int cost, int tg) {
        return player("ac.resolve.te.pirates.chooseSystem")
                .with("note", note)
                .with("cost", Arg.count(cost))
                .with("old", Arg.raw(String.valueOf(tg)))
                .with("new", Arg.raw(String.valueOf(tg - cost)));
    }

    private static Msg player(String key) {
        return Msg.of(key).with("player", Arg.raw(REP));
    }

    private static String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, null);
    }
}
