package ti4.service.breakthrough;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.helpers.StringHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Thunder's Paradox and Deorbit Barrage texts, written as the old English expressions. */
class ThundersParadoxDeorbitTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String NAME = "_Thunder's Paradox_";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void paradoxTextsMatch() {
        assertThat(en(ThundersParadoxService.agentLabel("exhaust", "Ssruu"))).isEqualTo("Exhaust " + "Ssruu");
        assertThat(en(ThundersParadoxService.agentLabel("ready", "JR-XS455-O"))).isEqualTo("Ready JR-XS455-O");
        assertThat(en(Msg.of("faction.thundersParadox.using").with("player", P).with("name", NAME)))
                .isEqualTo(P + " is using " + NAME + ". Use the buttons to choose one of your agents to exhaust.");
        assertThat(en(Msg.of("faction.thundersParadox.request")
                        .with("nomad", "<@2>")
                        .with("player", "Sol")
                        .with("name", NAME)))
                .isEqualTo("Attention " + "<@2>" + " - " + "Sol" + " is requesting that you use " + NAME + ".");
        assertThat(en(Msg.of("faction.thundersParadox.exhausted")
                        .with("player", "Sol")
                        .with("agent", "Ssruu")
                        .with("found", "yes")))
                .isEqualTo("Sol" + " exhausted their agent " + "Ssruu" + ".");
        assertThat(en(Msg.of("faction.thundersParadox.exhausted")
                        .with("player", "Sol")
                        .with("agent", "")
                        .with("found", "no")))
                .isEqualTo("Sol" + " exhausted their agent ");
        assertThat(en(Msg.of("faction.thundersParadox.chooseAgent")
                        .with("player", P)
                        .with("target", "Sol")))
                .isEqualTo(P + ", please choose an agent to refresh for " + "Sol" + ".");
        assertThat(en(Msg.of("faction.thundersParadox.readied")
                        .with("player", P)
                        .with("agent", "Ssruu")
                        .with("name", NAME)))
                .isEqualTo(P + ", your agent, " + "Ssruu" + ", has been readied by " + NAME + ".");
        // The old text had a stray full stop: "<player>. please choose a player ...".
        assertThat(en(Msg.of("faction.thundersParadox.choosePlayer").with("player", P)))
                .isEqualTo(P + ", please choose a player to ready one of their agents.");
    }

    @Test
    void deorbitTextsMatch() {
        assertThat(en(Msg.of("faction.deorbitBarrage.choosePlayer")
                        .with("player", P)
                        .with("name", "DB")))
                .isEqualTo(P + ", please choose the player whose planet you want to target with " + "DB" + ".");
        assertThat(en(Msg.of("faction.deorbitBarrage.target.button").with("planet", "Mecatol Rex")))
                .isEqualTo("Target " + "Mecatol Rex");
        assertThat(en(Msg.of("faction.deorbitBarrage.chooseAmount").with("goods", "no")))
                .isEqualTo("Choose how many resources you wish to spend.");
        assertThat(en(Msg.of("faction.deorbitBarrage.chooseAmount").with("goods", "yes")))
                .isEqualTo("Choose how many resources you wish to spend (you may spend trade goods as resources).");
        for (int amount : new int[] {0, 1, 3}) {
            assertThat(en(Msg.of("faction.deorbitBarrage.targeting")
                            .with("player", "Saar")
                            .with("planet", "Jord")
                            .with("count", amount)))
                    .isEqualTo("Saar" + " is targeting " + "Jord" + ". They spent "
                            + StringHelper.pluralize(amount, "resource") + " to roll " + amount
                            + " dice, hitting on a 4+.");
        }
        for (int hits : new int[] {0, 1, 2}) {
            assertThat(en(Msg.of("faction.deorbitBarrage.rolled")
                            .with("emoji", ":saar:")
                            .with("dice", "4, 2, 7")
                            .with("hits", hits)))
                    .isEqualTo(":saar:" + " rolled " + "4, 2, 7" + ", producing "
                            + (hits == 0 ? "no" : "a total of " + hits) + " hit" + (hits == 1 ? "" : "s") + ".");
        }
        String tail = ". Reminder that the player who did the barrage officially assigns the hits, but that you can"
                + " sustain if they assign a hit to mechs. Ask them how they would like you to assign hits.";
        // The old text pluralised "hits" a second time ("the hitss"); the key says "hit" or "hits".
        assertThat(en(Msg.of("faction.deorbitBarrage.assign").with("player", P).with("hits", 1)))
                .isEqualTo(P + ", please assign the hit" + tail);
        assertThat(en(Msg.of("faction.deorbitBarrage.assign").with("player", P).with("hits", 2)))
                .isEqualTo(P + ", please assign the hits" + tail);
        assertThat(en(Msg.of("combat.hits.assign.button").with("count", 1))).isEqualTo("Assign Hit");
        assertThat(en(Msg.of("combat.hits.assign.button").with("count", 2))).isEqualTo("Assign Hits");
    }
}
