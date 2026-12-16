package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the ButtonHelperAgents texts with variants. Each expected value is the English string the code built
 * before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class ButtonHelperAgentsTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    @Test
    void cabalOfferMatchesForOneAndManyCommodities() {
        for (int count : new int[] {1, 3}) {
            assertThat(Msg.of("common.agents.cabal.offer")
                            .with("player", P)
                            .with("agent", "A")
                            .with("target", "T")
                            .with("count", count)
                            .build(SupportedLanguage.EN))
                    .isEqualTo(P + " you may use " + "A" + ", on " + "T" + " who has " + count + " commodit"
                            + (count == 1 ? "y" : "ies") + ".");
        }
    }

    @Test
    void arborecRemovedMatchesDamagedAndUndamaged() {
        for (boolean damaged : new boolean[] {false, true}) {
            assertThat(Msg.of("common.agents.arborec.removed")
                            .with("damaged", damaged ? "yes" : "no")
                            .with("unit", "U")
                            .with("emoji", "F")
                            .build(SupportedLanguage.EN))
                    .isEqualTo((damaged ? "A damaged " : "") + "U" + " was removed by " + "F"
                            + ". A ship costing up to 2 more than it may now be placed.");
        }
    }

    @Test
    void groundMoveMatchesWithAndWithoutIntrigue() {
        for (boolean intrigue : new boolean[] {false, true}) {
            String space = "F" + " moved 1 " + "mech" + " from the space area of " + "S" + " to " + "D";
            String planet = "F" + " moved 1 " + "mech" + " from " + "O" + " to " + "D";
            if (intrigue) {
                space += " into coexistence. They used _Professional Intrigue_ to do this";
                planet += " into coexistence. They used _Professional Intrigue_ to do this";
            }
            String flag = intrigue ? "yes" : "no";
            assertThat(Msg.of("common.agents.groundMove.fromSpace")
                            .with("system", "S")
                            .with("player", "F")
                            .with("unit", "mech")
                            .with("planet", "D")
                            .with("intrigue", flag)
                            .build(SupportedLanguage.EN))
                    .isEqualTo(space + ".");
            assertThat(Msg.of("common.agents.groundMove.fromPlanet")
                            .with("origin", "O")
                            .with("player", "F")
                            .with("unit", "mech")
                            .with("planet", "D")
                            .with("intrigue", flag)
                            .build(SupportedLanguage.EN))
                    .isEqualTo(planet + ".");
        }
    }

    @Test
    void artunoOfferMatchesForOneAndManyTradeGoods() {
        for (int tg : new int[] {1, 2}) {
            assertThat(Msg.of("common.agents.artuno.offer")
                            .with("player", P)
                            .with("agent", "A")
                            .with("count", tg)
                            .build(SupportedLanguage.EN))
                    .isEqualTo(P + " you have the opportunity to exhaust " + "A" + ", and place "
                            + StringHelper.pluralize(tg, "trade good") + " on her.");
        }
    }

    @Test
    void jolNarRemovedMatchesWithAndWithoutYssaril() {
        for (boolean yssaril : new boolean[] {false, true}) {
            assertThat(Msg.of("common.agents.jolnar.removed")
                            .with("emoji", "F")
                            .with("holder", "H")
                            .with("yssaril", yssaril ? "yes" : "no")
                            .build(SupportedLanguage.EN))
                    .isEqualTo("F" + " removed 1 infantry from " + "H" + " using "
                            + (yssaril ? "Clever Clever " : "") + "Doctor Sucaban, the Jol-Nar"
                            + (yssaril ? "/Yssaril" : "") + " agent.");
        }
    }
}
