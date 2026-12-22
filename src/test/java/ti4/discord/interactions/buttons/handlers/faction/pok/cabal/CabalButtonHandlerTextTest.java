package ti4.discord.interactions.buttons.handlers.faction.pok.cabal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Vuil'raith texts, written as the old English expressions. */
class CabalButtonHandlerTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void captureAndBlockadeMatch() {
        assertThat(en(Msg.of("faction.cabal.agentCaptured")
                        .with("victim", P)
                        .with("unit", "infantry")
                        .with("agent", "The Stillness of Stars")
                        .with("commodities", 3)))
                .isEqualTo(P + " a " + "infantry" + " of yours has been captured by " + "The Stillness of Stars" + ". "
                        + "Rejoice, for your " + 3 + " commodities been washed.");
        assertThat(en(Msg.of("faction.cabal.heroBlockaded").with("player", P).with("victim", "<@2>")))
                .isEqualTo(
                        P + " has failed to eat units owned by " + "<@2>" + " because they were blockaded. Womp Womp.");
    }

    @Test
    void overLimitMatchesAllThreeLimits() {
        String tile = "Jord (102)";
        for (boolean mixed : new boolean[] {true, false}) {
            assertThat(en(Msg.of("faction.cabal.overLimit")
                            .with("player", P)
                            .with("limit", mixed ? "both" : "fleet")
                            .with("tile", tile)))
                    .isEqualTo(P + ", you are exceeding your fleet pool " + (mixed ? "and capacity limits" : "limit")
                            + " in tile " + tile + ". Please remove some units.");
        }
        assertThat(en(Msg.of("faction.cabal.overLimit")
                        .with("player", P)
                        .with("limit", "capacity")
                        .with("tile", tile)))
                .isEqualTo(
                        P + ", you are exceeding your capacity limit in tile " + tile + ". Please remove some units.");
    }

    @Test
    void removeUnitButtonMatches() {
        assertThat(en(CabalButtonHandler.removeUnitLabel(ti4.helpers.Units.UnitType.Fighter, "102")
                        .with("tile", "102")))
                .isEqualTo("Fighter" + " from " + "102" + " in Space");
    }
}
