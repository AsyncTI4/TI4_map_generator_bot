package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the ComponentActionHelper texts with variants or quirks. Each expected value is the English string the
 * code built before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class ComponentActionHelperTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static Msg msg(String key) {
        return Msg.of(key);
    }

    @Test
    void infernoKeepsItsTrailingSpaceAndNewline() {
        int cc = 3;
        String spent = msg("turn.componentAction.inferno.spent")
                .with("faction", "F")
                .with("muaat", "M")
                .with("flagship", "FS")
                .with("before", String.valueOf(cc))
                .with("after", String.valueOf(cc - 1))
                .build(SupportedLanguage.EN);
        assertThat(spent)
                .isEqualTo("F" + " spent 1 strategy token using " + "M" + "FS" + "The Inferno (" + cc + "->" + (cc - 1)
                        + ") \n");
        String produced = msg("turn.componentAction.inferno.produced")
                .with("cruiser", "CR")
                .with("system", "S")
                .build(SupportedLanguage.EN);
        assertThat(spent + produced).endsWith(") \nProduced 1 CR in tile S.");
    }

    @Test
    void relicUseMatchesEveryAction() {
        for (String action : new String[] {"purged", "exhausted", "discarded"}) {
            String en = msg("turn.componentAction.relic.used")
                    .with("player", P)
                    .with("action", action)
                    .with("relic", "The Codex")
                    .build(SupportedLanguage.EN);
            assertThat(en).isEqualTo(P + " " + action + " _" + "The Codex" + "_.");
        }
    }

    @Test
    void orbitalDropMatches() {
        int cc = 1000;
        assertThat(msg("turn.componentAction.orbitalDrop.spent")
                        .with("faction", "F")
                        .with("sol", "SOL")
                        .with("before", String.valueOf(cc))
                        .with("after", String.valueOf(cc - 1))
                        .build(SupportedLanguage.EN))
                .isEqualTo("F" + " spent 1 strategy token using " + "SOL" + "**Orbital Drop** (" + cc + "->" + (cc - 1)
                        + ")");
    }

    @Test
    void dynamisCoreMatches() {
        int oldTg = 4;
        int tg = 9;
        assertThat(msg("turn.componentAction.dynamisCore")
                        .with("player", P)
                        .with("before", String.valueOf(oldTg))
                        .with("after", String.valueOf(tg))
                        .build(SupportedLanguage.EN))
                .isEqualTo(P + ", your trade goods increased from " + oldTg + " -> " + tg + ".");
    }
}
