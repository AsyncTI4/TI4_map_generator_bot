package ti4.service.planet;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Scepter of Emelpar texts, written as the old English expressions. */
class EmelparServiceTextTest extends BaseTi4Test {

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void readyButtonsMatch() {
        String n = "Thing";
        assertThat(en(EmelparService.readyLabel("breakthrough", n))).isEqualTo("Ready " + n + " Breakthrough");
        assertThat(en(EmelparService.readyLabel("agent", n))).isEqualTo("Ready " + n + " Agent");
        assertThat(en(EmelparService.readyLabel("leader", n))).isEqualTo("Ready " + n + " Leader");
        assertThat(en(EmelparService.readyLabel("relic", n))).isEqualTo("Ready " + n + " Relic");
        // The old label ran the name into the word: "Ready ThingTechnology".
        assertThat(en(EmelparService.readyLabel("tech", n))).isEqualTo("Ready " + n + " Technology");
        assertThat(en(EmelparService.readyLabel("ability", n))).isEqualTo("Ready " + n + " Ability");
        assertThat(en(EmelparService.readyLabel("monument", n))).isEqualTo("Ready " + n + " Monument");
    }

    @Test
    void messagesMatch() {
        String p = "<@1>";
        assertThat(en(Msg.of("common.emelpar.chooseFaction")))
                .isEqualTo("Choose the faction you wish to ready a component for.");
        assertThat(en(Msg.of("common.emelpar.chooseComponent").with("player", p)))
                .isEqualTo(p + ", please choose a component to ready.");
        assertThat(en(Msg.of("common.emelpar.readied")
                        .with("player", p)
                        .with("item", "X")
                        .with("name", "_Scepter_")))
                .isEqualTo(p + " readied " + "X" + " using " + "_Scepter_" + ".");
        assertThat(en(Msg.of("common.emelpar.monument").with("name", "Obelisk")))
                .isEqualTo("Obelisk" + " Monument");
    }
}
