package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the commodity, trade good, Fracture roll and Nekro breakthrough texts, as the old English expressions. */
class StatsAndFractureTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void conversionMatches() {
        for (int amt : new int[] {0, 1, 3}) {
            String old = "onverted " + amt + " commodit" + (amt == 1 ? "y" : "ies") + " to "
                    + StringHelper.pluralize(amt, "trade good") + ".";
            Msg msg = Msg.of("common.stats.converted").with("player", P).with("count", amt);
            assertThat(en(msg.with("fog", "no"))).isEqualTo(P + " c" + old);
            assertThat(en(msg.with("fog", "yes"))).isEqualTo("C" + old);
        }
        Msg last = Msg.of("common.stats.convertedLast").with("player", P).with("count", 3);
        assertThat(en(last.with("fog", "no")))
                .isEqualTo(
                        P + " c" + "onverted their last remaining commodity (less than " + 3 + ") into 1 trade good.");
        Msg rest = Msg.of("common.stats.convertedRemaining")
                .with("player", P)
                .with("remaining", 2)
                .with("count", 4);
        assertThat(en(rest.with("fog", "yes")))
                .isEqualTo("C" + "onverted their " + 2 + " remaining commodities (less than " + 4 + ") into " + 2
                        + " trade goods.");
        assertThat(en(Msg.of("common.stats.dueToCombat").with("tile", "305")))
                .isEqualTo("This is due to a combat that occurred in " + "305" + ".");
    }

    @Test
    void gainsMatch() {
        for (int n : new int[] {0, 1, 2}) {
            Msg msg = Msg.of("common.stats.gainedComms")
                    .with("player", P)
                    .with("count", n)
                    .with("before", 1)
                    .with("after", "3/4");
            String tail = n + " commodit" + (n == 1 ? "y" : "ies") + " (" + 1 + "->" + "3/4" + ").";
            assertThat(en(msg.with("fog", "no"))).isEqualTo(P + " gained " + tail);
            assertThat(en(msg.with("fog", "yes"))).isEqualTo("Gained " + tail);
        }
        assertThat(en(Msg.of("common.stats.gainedCommsLimited").with("count", 5)))
                .isEqualTo("-# They would have gained " + 5 + " but were limited by their faction's commodity value.");
        Msg rep = Msg.of("common.stats.replenished")
                .with("player", P)
                .with("before", 1)
                .with("after", 4);
        String old = "Replenished commodities (" + 1 + "->" + 4 + ")";
        assertThat(en(rep.with("fog", "no"))).isEqualTo(P + " " + old);
        assertThat(en(rep.with("fog", "yes"))).isEqualTo(old);
        // The old text said "1 trade goods"; the key pluralizes properly.
        for (int n : new int[] {1, 2}) {
            Msg tg = Msg.of("common.stats.gainedTradeGoods")
                    .with("player", P)
                    .with("count", n)
                    .with("change", "(0 -> " + n + ")");
            String gained = "has gained " + StringHelper.pluralize(n, "trade good") + " " + "(0 -> " + n + ")";
            assertThat(en(tg.with("fog", "no"))).isEqualTo(P + " " + gained);
            assertThat(en(tg.with("fog", "yes"))).isEqualTo(gained);
        }
        assertThat(en(Msg.of("common.stats.axisOrders").with("player", P)))
                .isEqualTo(P + ", you have the opportunity to buy _Axis Orders_.");
        for (boolean redistribute : new boolean[] {true, false}) {
            String expected = P + ", your current command tokens are " + "3/3/2" + ". ";
            expected += "Use the buttons to gain" + (redistribute ? " and redistribute" : "") + " command tokens.";
            assertThat(en(Msg.of("common.stats.gainTokens")
                            .with("player", P)
                            .with("tokens", "3/3/2")
                            .with("redistribute", redistribute ? "yes" : "no")))
                    .isEqualTo(expected);
        }
    }

    @Test
    void fractureAndNekroMatch() {
        String hits = ":one:" + " or a " + ":zero:";
        Msg roll = Msg.of("faction.fracture.roll.prompt").with("one", ":one:").with("zero", ":zero:");
        assertThat(en(roll))
                .isEqualTo("It looks like The Fracture isn't in play yet. Use the button to roll for The Fracture!"
                        + "\n If you roll a " + hits + ", The Fracture will appear.");
        Msg cosmic = Msg.of("faction.fracture.roll.cosmicConvergence")
                .with("one", ":one:")
                .with("zero", ":zero:");
        assertThat(en(cosmic))
                .isEqualTo("_Cosmic Convergence_: use the button to roll 2 dice. If either is a " + hits
                        + ", The Fracture expands.");
        assertThat(en(Msg.of("faction.fracture.roll.button"))).isEqualTo("Roll For The Fracture");
        assertThat(en(Msg.of("faction.fracture.spawn.button"))).isEqualTo("Spawn Fracture");
        assertThat(en(Msg.of("faction.nekroBreakthrough.removeToken.button").with("faction", "Sol")))
                .isEqualTo("Remove " + "Sol" + " Token");
        assertThat(en(Msg.of("faction.nekroBreakthrough.addToken.button").with("faction", "Sol")))
                .isEqualTo("Add " + "Sol" + " Token");
        assertThat(en(Msg.of("faction.chooseTargetAgent").with("player", P)))
                .isEqualTo(P + ", please choose the target of your agent.");
    }
}
