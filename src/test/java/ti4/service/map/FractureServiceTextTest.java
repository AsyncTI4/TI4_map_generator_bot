package ti4.service.map;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the official Fracture texts, written as the old English expressions. */
class FractureServiceTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String DICE = ":die10:";
    private static final String GM = "<@&9>";
    private static final String TYPE = ":Cybernetic:";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void rollMessagesMatch() {
        assertThat(en(Msg.of("common.fracture.alraith").with("player", P)))
                .isEqualTo(
                        P
                                + " has _Al'raith Ix Ianovar_ so The Fracture enters automatically"
                                + "! Ingress tokens will automatically have been placed in their position on the map, if there were no choices to be made.");
        assertThat(en(Msg.of("common.fracture.rolledIn").with("player", P).with("dice", DICE)))
                .isEqualTo(
                        P + " rolled a " + DICE
                                + "! The Fracture is now in play! Ingress tokens will automatically have been placed in their position on the map, if there were no choices to be made.");
        assertThat(en(Msg.of("common.fracture.rolledOut").with("player", P).with("dice", DICE)))
                .isEqualTo(P + " rolled " + DICE + ", better luck next time.");
        assertThat(en(Msg.of("common.fracture.thunderRolled").with("die", ":d6:")))
                .isEqualTo("> \"Thunder rolled...\n> It rolled a " + ":d6:"
                        + ".\"\n> \\- Terry Pratchett, _Guards! Guards!_");
    }

    @Test
    void ingressMessagesMatch() {
        for (boolean listed : new boolean[] {true, false}) {
            StringBuilder old = new StringBuilder("## ").append("@game").append(" - The Fracture is now in play.");
            if (listed) old.append(" Automatically added ingress tokens to the following tiles:");
            assertThat(en(Msg.of("common.fracture.nowInPlay")
                            .with("ping", "@game")
                            .with("listed", listed ? "yes" : "no")))
                    .isEqualTo(old.toString());
        }
        assertThat(en(Msg.of("common.fracture.ingress.add.button").with("tile", "Jord (102)")))
                .isEqualTo("Add Ingress To " + "Jord (102)");
        assertThat(en(Msg.of("common.fracture.ingress.chooseFog")
                        .with("gm", GM)
                        .with("type", TYPE)
                        .with("player", P)))
                .isEqualTo(
                        GM + ", please choose a system with a " + TYPE + " to place an Ingress token for " + P + ".");
        assertThat(en(Msg.of("common.fracture.ingress.choose").with("player", P).with("type", TYPE)))
                .isEqualTo(P + ", please choose a system with a " + TYPE + " to place an Ingress token.");
        assertThat(en(Msg.of("common.fracture.ingress.limit")))
                .isEqualTo("## Please do not place more ingress tokens than legal."
                        + " If brought in by breakthrough, that means up to 3 planets per technology type of the breakthrough (6 total)."
                        + " Otherwise, 1 planet per technology type (4 total).");
        assertThat(en(Msg.of("common.fracture.ingress.fogWait")
                        .with("player", P)
                        .with("gm", GM)))
                .isEqualTo(P
                        + ", The Fracture is entering play. In fog games Ingress tokens are placed by the GM"
                        + " — please wait for " + GM
                        + " to resolve it, and do not place any yourself.");
        assertThat(en(Msg.of("common.fracture.ingress.placed").with("tile", "Jord (102)")))
                .isEqualTo("Placed an ingress token in " + "Jord (102)" + ".");
    }
}
