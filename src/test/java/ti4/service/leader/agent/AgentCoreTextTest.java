package ti4.service.leader.agent;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the agent core and official agent texts, written as the old English "after the name" fragments. */
class AgentCoreTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String AGENT = "Trillossa Aun Mirik, the Argent agent";

    /** The core prepends the addressee; the old modules returned the text that followed the name. */
    private static String named(Msg msg) {
        return msg.with("player", P).build(SupportedLanguage.EN);
    }

    @Test
    void announcementsMatch() {
        assertThat(named(Msg.of("common.agent.exhausted").with("agent", AGENT)))
                .isEqualTo(P + " has exhausted " + AGENT + ".");
        assertThat(named(Msg.of("common.agent.afterName").with("text", " did a homebrew thing.")))
                .isEqualTo(P + " did a homebrew thing.");
        for (boolean targeted : new boolean[] {true, false}) {
            String onTarget = targeted ? " on " + "Sol" : "";
            assertThat(named(Msg.of("common.agent.exhaustedOn")
                            .with("agent", AGENT)
                            .with("targeted", targeted ? "yes" : "no")
                            .with("target", targeted ? "Sol" : "")))
                    .isEqualTo(P + " has exhausted " + AGENT + onTarget + ".");
        }
        assertThat(named(Msg.of("common.agent.exhaustedForUseOn")
                        .with("agent", AGENT)
                        .with("target", "Sol")))
                .isEqualTo(P + " has exhausted " + AGENT + " for use on " + "Sol" + ".");
        assertThat(named(Msg.of("common.agent.deepwrought.exhausted")
                        .with("agent", AGENT)
                        .with("target", "Sol")))
                .isEqualTo(P + " has exhausted " + AGENT + ", to allow " + "Sol" + " to ignore 1 prerequisite.");
        assertThat(named(Msg.of("common.agent.keleres.exhausted")
                        .with("agent", AGENT)
                        .with("self", "yes")
                        .with("target", "")))
                .isEqualTo(P + " has exhausted " + AGENT + " to spend commodities as if they were trade goods.");
        assertThat(named(Msg.of("common.agent.keleres.exhausted")
                        .with("agent", AGENT)
                        .with("self", "no")
                        .with("target", "Sol")))
                .isEqualTo(P + " has exhausted " + AGENT + " to target " + "Sol" + ".");
        assertThat(named(Msg.of("common.agent.mahact.exhausted")
                        .with("agent", AGENT)
                        .with("card", "Leadership")))
                .isEqualTo(P + " has exhausted " + AGENT + " to follow **" + "Leadership" + "**.");
        assertThat(named(Msg.of("common.agent.naaluTe.exhausted")
                        .with("agent", AGENT)
                        .with("system", "305")))
                .isEqualTo(
                        P + " has exhausted " + AGENT + " to remove the just-placed command token from " + "305" + ".");
    }

    @Test
    void promptsAndButtonsMatch() {
        assertThat(named(Msg.of("common.agent.chooseUnitOwner").with("agent", AGENT)))
                .isEqualTo(P + ", please choose the faction to give " + AGENT + " to.");
        assertThat(named(Msg.of("common.agent.argent.place").with("agent", AGENT)))
                .isEqualTo(P + ", use buttons to place ground forces via " + AGENT + ".");
        assertThat(named(Msg.of("common.agent.resolveWithButtons").with("agent", AGENT)))
                .isEqualTo(P + ", use buttons to resolve " + AGENT + ".");
        assertThat(named(Msg.of("common.agent.cabal.chooseUnit")))
                .isEqualTo(P + ", please choose which unit you wish to capture.");
        assertThat(named(Msg.of("common.agent.cabal.nothing"))).isEqualTo(P + ", there is no unit you can capture.");
        assertThat(named(Msg.of("common.agent.mahact.removeToken")))
                .isEqualTo(P + " Use buttons to remove a command token.");
        assertThat(named(Msg.of("common.agent.mahact.construction")
                        .with("color", "Red")
                        .with("planet", "Jord")
                        .with("agent", AGENT)))
                .isEqualTo(P + " placed 1 " + "Red" + " command token in the " + "Jord" + " system due to use of "
                        + AGENT + " on **Construction**.");
        SupportedLanguage en = SupportedLanguage.EN;
        assertThat(Msg.of("common.agent.argent.infantry.button")
                        .with("planet", "Jord")
                        .build(en))
                .isEqualTo("Produce 1 Infantry on " + "Jord");
        assertThat(Msg.of("common.agent.argent.mech.button")
                        .with("planet", "Jord")
                        .build(en))
                .isEqualTo("Produce Mech on " + "Jord");
        assertThat(Msg.of("common.agent.argent.done.button").build(en)).isEqualTo("Done With Argent Agent");
        assertThat(Msg.of("common.agent.yin.fighters.button").build(en)).isEqualTo("Place 2 Fighters");
        assertThat(Msg.of("common.agent.yin.infantry.button")
                        .with("planet", "Jord")
                        .build(en))
                .isEqualTo("Place 2 Infantry on " + "Jord");
        for (String unit : new String[] {"destroyer", "infantry", "flagship"}) {
            assertThat(Msg.of("common.agent.cabal.capture.button")
                            .with("unit", unit)
                            .build(en))
                    .isEqualTo("Capture " + unit);
        }
    }
}
