package ti4.service.leader;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the PlayHeroService texts with variants. Each expected value is the English string the code built
 * before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class PlayHeroServiceTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(String key, Map<String, Object> args) {
        Msg msg = Msg.of(key).with("player", Arg.raw(P));
        for (Map.Entry<String, Object> arg : args.entrySet()) {
            msg = msg.with(arg.getKey(), Arg.raw(arg.getValue().toString()));
        }
        return Texts.getBean().build(msg, SupportedLanguage.EN);
    }

    @Test
    void removalMessagesMatch() {
        String leaderName = "Ul the Progenitor" + ", the " + "Titans" + " hero,";
        Map<String, Object> known = Map.of("known", "yes", "name", "Ul the Progenitor", "faction", "Titans", "id", "x");
        assertThat(en("leader.playHero.removed", with(known, "reason", "attached")))
                .isEqualTo(leaderName + " is being attached to a planet.");
        assertThat(en("leader.playHero.removed", with(known, "reason", "purged")))
                .isEqualTo(leaderName + " has been purged.");
        assertThat(en("leader.playHero.notPurged", known))
                .isEqualTo(leaderName + " was not purged - something went wrong.");
        Map<String, Object> unknown = Map.of("known", "no", "name", "", "faction", "", "id", "foohero");
        assertThat(en("leader.playHero.removed", with(unknown, "reason", "purged")))
                .isEqualTo("Hero " + "foohero" + " has been purged.");
    }

    @Test
    void winnuSealMatches() {
        String tail = "." + " Please choose which strategy card you wish to do the primary of."
                + " Reminder you may allow others to do the secondary, but they should still spend 1 command token from their strategy pool to resolving it (unless it's **Leadership**).";
        assertThat(en("leader.playHero.winnu.imperialSeal", Map.of("seal", "no")))
                .isEqualTo(P + ", you invoke the Imperial Seal" + "" + tail);
        assertThat(en("leader.playHero.winnu.imperialSeal", Map.of("seal", "yes")))
                .isEqualTo(P + ", you invoke the Imperial Seal" + " 🦭" + tail);
    }

    @Test
    void sanctionProduceMatches() {
        String message =
                P + ", please use these buttons to produce.\nYou have " + 3 + " PRODUCTION value in this system.";
        assertThat(en("leader.playHero.sanction.produce", Map.of("production", 3, "cabalCommander", "no")))
                .isEqualTo(message + ", you do not need to pay for these units.");
        assertThat(en("leader.playHero.sanction.produce", Map.of("production", 3, "cabalCommander", "yes")))
                .isEqualTo(message
                        + "\nYou also have the That Which Molds Flesh, the Vuil'raith commander, which allows you to produce 2 fighters/infantry that don't count towards PRODUCTION limit."
                        + ", you do not need to pay for these units.");
    }

    private static Map<String, Object> with(Map<String, Object> base, String key, Object value) {
        Map<String, Object> copy = new java.util.HashMap<>(base);
        copy.put(key, value);
        return copy;
    }
}
