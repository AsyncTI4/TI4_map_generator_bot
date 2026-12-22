package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the gravity rift texts. Each expected value is the English string RiftUnitsHelper built before the text
 * moved to bundle keys, written as the old expression, so its quirks stay (the "A " prefix glued to the faction emoji
 * and the lowercase "damaged ").
 */
class RiftUnitsHelperTextTest extends BaseTi4Test {

    private static final String UNIT = ":carrier:";
    private static final String TILE = "304";
    private static final String DIE = ":die3:";
    private static final String DIE2 = ":die1:";
    private static final String IDENT = ":sol:";

    private static final Map<String, String> OUTCOMES = Map.of(
            "common.riftUnits.survived", " and survived. May you always be so lucky.",
            "common.riftUnits.failed", " and failed. Condolences for your loss.",
            // The rift set mode used to strip "Condolences for your loss." and append its own line.
            "common.riftUnits.failedNoDebris", " and failed. " + "Mysteriously, not even debris was left behind...",
            "common.riftUnits.gholaPending",
                    " and would fail; resolve the _Ghola_ prompt before resolving the gravity-rift outcome.");

    private static String oldRoll(boolean damaged) {
        String msg = UNIT + " in tile " + TILE + " rolled a " + DIE;
        if (damaged) {
            msg = "damaged " + msg;
        }
        return msg;
    }

    private static Msg roll(boolean damaged, Msg outcome) {
        return Msg.of("common.riftUnits.roll")
                .with("damaged", damaged ? "yes" : "no")
                .with("unit", UNIT)
                .with("tile", TILE)
                .with("die", DIE)
                .with("outcome", outcome);
    }

    @Test
    void everyOutcomeMatchesTheOldRollLine() {
        for (boolean damaged : new boolean[] {false, true}) {
            for (Map.Entry<String, String> outcome : OUTCOMES.entrySet()) {
                assertThat(roll(damaged, Msg.of(outcome.getKey())).build(SupportedLanguage.EN))
                        .isEqualTo(oldRoll(damaged) + outcome.getValue());
            }
        }
    }

    @Test
    void kaltrimRerollMatches() {
        Msg reroll = Msg.of("common.riftUnits.kaltrimReroll")
                .with("die", DIE2)
                .with("outcome", Msg.of("common.riftUnits.failed"));
        String old = oldRoll(false) + " but due to Kaltrim's leadership, it rerolls!" + " It now rolled a " + DIE2
                + " and failed. Condolences for your loss.";
        assertThat(roll(false, reroll).build(SupportedLanguage.EN)).isEqualTo(old);
    }

    @Test
    void sentLinesMatch() {
        Msg roll = roll(true, Msg.of("common.riftUnits.survived"));
        String rollText = oldRoll(true) + " and survived. May you always be so lucky.";
        assertThat(Msg.of("common.riftUnits.rolled.single")
                        .with("faction", IDENT)
                        .with("roll", roll)
                        .build(SupportedLanguage.EN))
                .isEqualTo(IDENT + " " + rollText);
        assertThat(Msg.of("common.riftUnits.rolled.inSystem")
                        .with("faction", IDENT)
                        .with("roll", roll)
                        .build(SupportedLanguage.EN))
                .isEqualTo("A " + IDENT + rollText);
    }

    @Test
    void riftButtonLabelsMatch() {
        for (int x = 1; x <= 2; x++) {
            assertThat(Msg.of("common.riftUnits.rift.button")
                            .with("count", String.valueOf(x))
                            .with("damaged", "yes")
                            .with("unit", "carrier")
                            .build(SupportedLanguage.EN))
                    .isEqualTo("Rift " + x + " Damaged " + "carrier");
            assertThat(Msg.of("common.riftUnits.rift.button")
                            .with("count", String.valueOf(x))
                            .with("damaged", "no")
                            .with("unit", "carrier")
                            .build(SupportedLanguage.EN))
                    .isEqualTo("Rift " + x + " " + "carrier");
        }
    }

    @Test
    void weirdWormholeRollsKeepTheResultAndLocalizeTheControls() {
        var outcome = Msg.of("common.wormhole.changed").with("newUnit", "<carrier>");
        var message = Msg.of("common.wormhole.single").with("faction", IDENT).with("roll", roll(true, outcome));
        assertThat(message.build(SupportedLanguage.EN))
                .isEqualTo(IDENT + " damaged " + UNIT + " in tile " + TILE + " rolled a " + DIE
                        + " and changed into a <carrier>.");
        assertThat(message.build(SupportedLanguage.RU))
                .contains("Повреждённый отряд", "Отряд превратился в <carrier>.");
        var ships = Msg.of("common.wormhole.ship.button")
                .with("count", 2)
                .with("damaged", "yes")
                .with("unit", "carrier");
        assertThat(ships.build(SupportedLanguage.EN)).isEqualTo("Wormhole 2 Damaged carrier");
        assertThat(ships.build(SupportedLanguage.RU)).isEqualTo("Червоточина: 2 × транспортник (повреждён)");
    }

    @Test
    void russianRollReadsAsOneSentence() {
        assertThat(roll(true, Msg.of("common.riftUnits.failed")).build(SupportedLanguage.RU))
                .isEqualTo("Повреждённый отряд " + UNIT + " в системе " + TILE + ": выпало " + DIE
                        + ". Отряд уничтожен. Соболезнуем вашей потере.");
        assertThat(Msg.of("common.riftUnits.rift.button")
                        .with("count", "2")
                        .with("damaged", "yes")
                        .with("unit", "carrier")
                        .build(SupportedLanguage.RU))
                .isEqualTo("Разлом: 2 × транспортник (повреждён)");
    }
}
