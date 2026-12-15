package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the ButtonHelperHeroes texts with variants. Each expected value is the English string the code built
 * before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class ButtonHelperHeroesTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String text(SupportedLanguage lang, String key, Map<String, Object> args) {
        Msg msg = Msg.of("common.heroes." + key).with("player", Arg.raw(P));
        for (Map.Entry<String, Object> arg : args.entrySet()) {
            msg = msg.with(arg.getKey(), Arg.raw(arg.getValue().toString()));
        }
        return Texts.getBean().render(msg, lang, null);
    }

    private static String en(String key, Map<String, Object> args) {
        return text(SupportedLanguage.EN, key, args);
    }

    @Test
    void argentUnitLabelsMatch() {
        assertThat(unitLabel("no", "no")).isEqualTo("1 carrier");
        assertThat(unitLabel("yes", "no")).isEqualTo("1 damaged carrier");
        assertThat(unitLabel("yes", "yes")).isEqualTo("1 damaged carrier from Jord (4/2)");
        assertThat(text(
                        SupportedLanguage.RU,
                        "argent.unit.button",
                        Map.of("unit", "carrier", "damaged", "yes", "onPlanet", "no", "planet", "")))
                .isEqualTo("1 транспортник (повреждён)");
    }

    private static String unitLabel(String damaged, String onPlanet) {
        return en(
                "argent.unit.button",
                Map.of("unit", "carrier", "damaged", damaged, "onPlanet", onPlanet, "planet", "Jord (4/2)"));
    }

    @Test
    void deepwroughtPurgeMatches() {
        String old = P + ", " + "T" + " was purged with _Wave Function Collapse_.";
        assertThat(en("deepwrought.yoursPurged", Map.of("tech", "T", "owned", "no")))
                .isEqualTo(old);
        assertThat(en("deepwrought.yoursPurged", Map.of("tech", "T", "owned", "yes")))
                .isEqualTo(old + " You can (and must) now research a replacement technology.");
    }

    @Test
    void naaluHeroSendsMatch() {
        assertThat(en("naalu.sent", Map.of("sent", "sftt", "receiver", "R", "period", "yes")))
                .isEqualTo(P + " sent " + "_Support for the Throne_" + " directly to the play area of " + "R" + ".");
        assertThat(en("naalu.sent", Map.of("sent", "alliance", "receiver", "red", "period", "no")))
                .isEqualTo(P + " sent " + "_Alliance_" + " directly to the play area of " + "red");
        assertThat(en("naalu.sent", Map.of("sent", "hand", "receiver", "R", "period", "yes")))
                .isEqualTo(P + " sent a promissory note to the hand of " + "R" + ".");
    }
}
