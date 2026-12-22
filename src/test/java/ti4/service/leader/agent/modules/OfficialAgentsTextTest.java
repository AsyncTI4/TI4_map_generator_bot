package ti4.service.leader.agent.modules;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the official agent texts, written as the old English fragments with the name in front. */
class OfficialAgentsTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String A = "Z'eu, the Naalu agent";

    private static String named(Msg msg) {
        return msg.with("player", P).build(SupportedLanguage.EN);
    }

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void corePromptsMatch() {
        assertThat(en(Msg.of("common.agent.fogSafeName"))).isEqualTo("an agent");
        assertThat(named(Msg.of("common.agent.prompts.gainTokens").with("tokens", "3/3/2")))
                .isEqualTo(
                        P + ", your current command tokens are " + "3/3/2" + ". Use buttons to gain command tokens.");
        assertThat(named(Msg.of("common.agent.prompts.loseTokens").with("tokens", "3/3/2")))
                .isEqualTo(P + ", your current command tokens are " + "3/3/2" + ". Use buttons to lose tokens.");
        assertThat(named(Msg.of("common.agent.prompts.removeInfantry")))
                .isEqualTo(P + ", you may use the buttons to remove infantry.");
        assertThat(en(Msg.of("common.agent.prompts.removeInfantryFrom.button").with("place", "Jord")))
                .isEqualTo("Remove infantry from " + "Jord");
        assertThat(named(Msg.of("common.agent.picker.selected")
                        .with("target", ":sol:")
                        .with("agent", A)))
                .isEqualTo(P + " selected " + ":sol:" + " as user of " + A + ".");
        assertThat(en(Msg.of("common.agent.picker.notFound")))
                .isEqualTo("Could not find that player, please resolve manually.");
        assertThat(named(Msg.of("common.agent.picker.choose").with("agent", A)))
                .isEqualTo(P + ", please choose the faction on which you wish to use " + A + ".");
        assertThat(named(Msg.of("common.agent.chooseSystem").with("agent", A)))
                .isEqualTo(P + ", please choose which system to use " + A + " in.");
    }

    @Test
    void moduleTextsMatch() {
        assertThat(named(Msg.of("common.agent.arborec.noShips")))
                .isEqualTo(P + " has no ships, so there is no system to use it in.");
        for (int tg : new int[] {1, 3}) {
            assertThat(en(Msg.of("common.agent.artuno.button").with("count", tg)))
                    .isEqualTo("Exhaust Artuno With " + StringHelper.pluralize(tg, "TG"));
            assertThat(named(Msg.of("common.agent.artuno.placed")
                            .with("count", tg)
                            .with("agent", A)))
                    .isEqualTo(P + " placed " + StringHelper.pluralize(tg, "trade good") + " on top of " + A + ".");
        }
        assertThat(named(Msg.of("common.agent.bastion.choose")))
                .isEqualTo(P + ", please choose the unit that should be galvanized.");
        assertThat(named(Msg.of("common.agent.bastion.none")))
                .isEqualTo(P + " has no units that can be galvanized in the active system.");
        assertThat(named(Msg.of("common.agent.deepwrought.coexist").with("target", "Sol")))
                .isEqualTo(P + ", after " + "Sol"
                        + " ignores a prerequisite, please choose the planet of theirs that you will coexist on.");
        assertThat(named(Msg.of("common.agent.deepwrought.noPlanet")))
                .isEqualTo(P + ", there is no non-home planet of theirs to coexist on.");
        assertThat(named(Msg.of("common.agent.deepwrought.ignore").with("agent", A)))
                .isEqualTo(
                        P + ", you may ignore 1 prerequisite on the technology you are researching, due to " + A + ".");
        assertThat(named(Msg.of("common.agent.hacan.replenished").with("agent", A)))
                .isEqualTo(P + ", your commodities were replenished by " + A + ".");
        assertThat(named(Msg.of("common.agent.hacan.replenishedNote").with("target", ":sol:")))
                .isEqualTo(P + " replenished " + ":sol:" + "'s commodities.");
        for (int gained : new int[] {0, 1, 2}) {
            assertThat(named(Msg.of("common.agent.hacan.gained")
                            .with("count", gained)
                            .with("before", 1)
                            .with("after", "3/4")))
                    .isEqualTo(P + " gained " + gained + " commodit" + (gained == 1 ? "y" : "ies") + " (" + 1 + "->"
                            + "3/4" + ").");
        }
        assertThat(named(Msg.of("common.agent.l1z1x.replaced")
                        .with("infantry", ":inf:")
                        .with("planet", "Jord")
                        .with("mech", ":mech:")))
                .isEqualTo(P + " replaced 1 " + ":inf:" + " on " + "Jord" + " with 1 " + ":mech:" + ".");
        assertThat(named(Msg.of("common.agent.mercer.move")
                        .with("planet", "Jord")
                        .with("agent", A)))
                .isEqualTo(P + ", you may move up to 2 ground forces to " + "Jord" + " with " + A + ".");
        assertThat(named(Msg.of("common.agent.muaat.none")))
                .isEqualTo(P + " has no war sun or flagship to produce units with.");
        String ring = " Reminder that a normal 6 player map is 3 rings, with ring 1 being adjacent to Mecatol Rex."
                + " The Wormhole Nexus is in the corner.";
        for (boolean fog : new boolean[] {true, false}) {
            assertThat(named(Msg.of("common.agent.naalu.tactical")
                            .with("agent", A)
                            .with("fog", fog ? "yes" : "no")))
                    .isEqualTo(P + ", use buttons to resolve a tactical action from " + A
                            + ". Reminder that you cannot do a tactical action in a home system this way.\n"
                            + "Please choose the ring of the map that the system you wish to activate is located in."
                            + (fog ? "" : ring));
        }
        assertThat(en(Msg.of("common.agent.naaluTe.remove.button").with("system", "305")))
                .isEqualTo("Remove A Token From " + "305");
        assertThat(en(Msg.of("common.noThanks.button"))).isEqualTo("No Thanks");
        assertThat(named(Msg.of("common.agent.naaluTe.offer")
                        .with("agent", A)
                        .with("color", "red")
                        .with("system", "305")))
                .isEqualTo(P + " You may use " + A + " to remove a " + "red" + " command token from " + "305" + ".");
        assertThat(named(Msg.of("common.agent.naaz.choose")))
                .isEqualTo(P + ", please choose which planet you wish to explore.");
        assertThat(named(Msg.of("common.agent.naaz.none"))).isEqualTo(P + " has no planets to explore.");
        assertThat(named(Msg.of("common.agent.nekro.gained").with("count", 2).with("tradeGoods", "(1->3)")))
                .isEqualTo(P + ", your trade goods increased by " + 2 + " " + "(1->3)"
                        + ". Use buttons in your `#cards-info` thread to discard 1 action card,"
                        + " or below to remove 1 command token.");
        assertThat(named(Msg.of("common.agent.nekro.discard")))
                .isEqualTo(P + ", please choose the action card to discard.");
        assertThat(en(Msg.of("common.agent.nextRoll").with("target", ":sol:").with("agent", A)))
                .isEqualTo(":sol:" + " will receive " + A + ", on their next roll.");
        assertThat(en(Msg.of("common.agent.obsidian.destroy")))
                .isEqualTo("Just tell the relevant player to destroy the unit with the assign hits button available"
                        + " under the picture of the combat.");
        for (boolean over : new boolean[] {true, false}) {
            String old = ", please choose the action card you wish to send to another player.";
            if (over) old += "\nNB: This happens __before__ discarding down to hand limit.";
            assertThat(named(Msg.of("common.agent.ralnel.choose").with("over", over ? "yes" : "no")))
                    .isEqualTo(P + old);
        }
        assertThat(named(Msg.of("common.agent.rebellion.choose")))
                .isEqualTo(
                        P + ", please choose the first system that you wish to swap a ship between (and transport).");
        assertThat(named(Msg.of("common.agent.rebellion.none"))).isEqualTo(P + " has no ships to swap.");
        assertThat(named(Msg.of("common.agent.sardakk.placed")
                        .with("infantry", ":inf:")
                        .with("planet", "Jord")))
                .isEqualTo(P + " placed " + ":inf:" + ":inf:" + " on " + "Jord" + ".");
        assertThat(named(Msg.of("common.agent.xxcha.choose")))
                .isEqualTo(P + ", please choose the planet you wish to ready.");
        assertThat(named(Msg.of("common.agent.xxcha.none"))).isEqualTo(P + ", there is no exhausted planet to ready.");
    }
}
