package ti4.helpers.thundersedge;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Thunder's Edge technology texts, written as the old English expressions. */
class TeHelperTechsTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void magenLinesMatch() {
        String inf = ":inf::inf:";
        assertThat(en(Msg.of("common.teTechs.magen.resolved")
                        .with("player", P)
                        .with("ability", "_Magen Defense Grid_")
                        .with("position", "305")))
                .isEqualTo(P + " resolved " + "_Magen Defense Grid_" + " on " + "305" + ":");
        assertThat(en(Msg.of("common.teTechs.magen.total").with("count", 7))).isEqualTo("(" + 7 + " total)");
        assertThat("\n"
                        + en(Msg.of("common.teTechs.magen.added")
                                .with("infantry", inf)
                                .with("where", "space")
                                .with("planet", "")))
                .isEqualTo("\n-# > " + inf + " added to space.");
        assertThat("\n"
                        + en(Msg.of("common.teTechs.magen.added")
                                .with("infantry", inf)
                                .with("where", "planet")
                                .with("planet", "Jord")))
                .isEqualTo("\n-# > " + inf + " added to " + "Jord" + ".");
        assertThat("\n" + en(Msg.of("common.teTechs.magen.counter").with("count", 12)))
                .isEqualTo("\n-# _Magen Defense Grid_ has placed " + 12 + " infantry this game so far.");
    }

    @Test
    void parasiteMessagesMatch() {
        String tech = "_Neural Parasite_";
        for (boolean onPlanet : new boolean[] {true, false}) {
            String location = onPlanet ? "on the planet " + "Jord" : "in the space area of " + "Jord (102)";
            Msg loc = Msg.of("common.teTechs.parasite.location")
                    .with("where", onPlanet ? "planet" : "space")
                    .with("place", onPlanet ? "Jord" : "Jord (102)");
            assertThat(en(Msg.of("common.teTechs.parasite.destroyed")
                            .with("victim", P)
                            .with("location", loc)
                            .with("tech", tech)))
                    .isEqualTo(P + ", one of your infantry " + location + " has been destroyed via " + tech + ".");
            assertThat(en(Msg.of("common.teTechs.parasite.used")
                            .with("tech", tech)
                            .with("location", loc)))
                    .isEqualTo("Successfully used " + tech + " to destroy 1 infantry " + location + ".");
        }
    }

    @Test
    void executiveOrderMessagesMatch() {
        for (boolean top : new boolean[] {true, false}) {
            assertThat(en(Msg.of("common.teTechs.executiveOrder.revealed")
                            .with("ping", "@game")
                            .with("side", top ? "top" : "bottom")
                            .with("source", "Executive Order")))
                    .isEqualTo("@game" + " the " + (top ? "top" : "bottom") + " agenda has been revealed with _"
                            + "Executive Order" + "_. ");
            assertThat(en(Msg.of("common.teTechs.executiveOrder.reveal.button").with("side", top ? "top" : "bottom")))
                    .isEqualTo(top ? "Reveal Agenda From Top" : "Reveal Agenda From Bottom");
        }
        assertThat(en(Msg.of("common.teTechs.executiveOrder.speaker")
                        .with("fog", "yes")
                        .with("player", P)
                        .with("source", "Executive Order")))
                .isEqualTo(
                        "Speaker has been temporarily changed to simulate the effect of _" + "Executive Order" + "_.");
        assertThat(en(Msg.of("common.teTechs.executiveOrder.speaker")
                        .with("fog", "no")
                        .with("player", P)
                        .with("source", "Executive Order")))
                .isEqualTo(P + " has been temporarily made speaker to simulate the effect of _" + "Executive Order"
                        + "_.");
        assertThat(en(Msg.of("common.teTechs.planesplitter.chooseInto").with("add", "yes")))
                .isEqualTo("Please choose a system to add an Ingress token into.");
        assertThat(en(Msg.of("common.teTechs.planesplitter.chooseInto").with("add", "no")))
                .isEqualTo("Please choose a system to move an Ingress token into.");
    }
}
