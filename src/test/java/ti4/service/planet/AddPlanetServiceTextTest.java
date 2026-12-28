package ti4.service.planet;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the AddPlanetService texts with variants or quirks. Each expected value is the English string the code
 * built before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class AddPlanetServiceTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static Msg msg(String key) {
        return Msg.of(key);
    }

    @Test
    void lostControlMatches() {
        for (boolean neutral : new boolean[] {true, false}) {
            String en = msg("planet.addPlanet.lostControl")
                    .with("player", P)
                    .with("planet", "Arc Prime")
                    .with("neutral", neutral ? "yes" : "no")
                    .build(SupportedLanguage.EN);
            assertThat(en)
                    .isEqualTo(P + " lost control of " + "Arc Prime"
                            + (neutral ? "" : " (and could perhaps resolve some applicable ability)") + ".");
        }
    }

    @Test
    void objectiveMessagesMatch() {
        String marrow = "A Song Like Marrow";
        assertThat(msg("planet.addPlanet.objective.scored")
                        .with("player", P)
                        .with("objective", marrow)
                        .build(SupportedLanguage.EN))
                .isEqualTo(P + " scored '" + marrow + "'");
        assertThat(msg("planet.addPlanet.objective.addedAndScored")
                        .with("player", P)
                        .with("objective", marrow)
                        .build(SupportedLanguage.EN))
                .isEqualTo("Custom public objective \"_" + marrow + "_\" has been added.\n" + P + " scored \"_" + marrow
                        + "_\".");
    }

    @Test
    void tradeGoodGainsMatch() {
        int tg = 1234;
        String fac = "F";
        assertThat(msg("planet.addPlanet.scavenge")
                        .with("faction", fac)
                        .with("before", String.valueOf(tg))
                        .with("after", String.valueOf(tg + 1))
                        .build(SupportedLanguage.EN))
                .isEqualTo(
                        fac + " gained 1 trade good from **Scavenge** (" + tg + "->" + (tg + 1)
                                + "). Reminder that you do not legally have this trade good prior to exploring, and that this was mandatory.");
        assertThat(msg("planet.addPlanet.ministerExploration")
                        .with("faction", fac)
                        .with("before", String.valueOf(tg))
                        .with("after", String.valueOf(tg + 1))
                        .build(SupportedLanguage.EN))
                .isEqualTo(fac + " gained 1 trade good from _Minister of Exploration_ (" + tg + "->" + (tg + 1) + ").");
    }

    @Test
    void saarMechPromptKeepsItsQuotes() {
        assertThat(msg("planet.addPlanet.saarMech.prompt").with("player", P).build(SupportedLanguage.EN))
                .isEqualTo(
                        P
                                + " you may pay 1 trade good to place 1 Scavenger mech here. Do not do this prior to exploring. It is an \"after\", while exploring is a \"when\".");
    }
}
