package ti4.service.breakthrough;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the Visionaria Select texts, written as the old English expressions. */
class VisionariaSelectServiceTextTest extends BaseTi4Test {

    private static final String P = "<@1>";
    private static final String NAME = "Visionaria Select";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void englishBreakthroughNameIsUnchanged() {
        assertThat(Mapper.getBreakthrough("deepwroughtbt").localizedName(SupportedLanguage.EN))
                .isEqualTo(Mapper.getBreakthrough("deepwroughtbt").getName());
    }

    @Test
    void exhaustedHeaderMatchesWithAndWithoutFog() {
        for (boolean fow : new boolean[] {true, false}) {
            String header = " - _" + NAME + "_ was exhausted";
            String message = "@game" + header + (!fow ? " by " + P : "") + ".";
            message += "\n> Use the buttons to research non-faction, non-unit upgrade technology, or decline.";
            message +=
                    "\n-# > Reminder: This research costs 3 trade goods, and you must give the Deepwrought player a promissory note of your choice.";
            assertThat(en(Msg.of("faction.visionariaSelect.exhausted")
                            .with("ping", "@game")
                            .with("name", NAME)
                            .with("fog", fow ? "yes" : "no")
                            .with("player", P)))
                    .isEqualTo(message);
        }
    }

    @Test
    void followUpMessagesMatch() {
        assertThat(en(Msg.of("faction.visionariaSelect.notice")
                        .with("player", P)
                        .with("name", NAME)))
                .isEqualTo(P + ", this is a notice that " + NAME
                        + " was played, in case you would like to research a technology.");
        assertThat(en(Msg.of("faction.visionariaSelect.sendPn")
                        .with("player", P)
                        .with("target", "<@2>")
                        .with("name", NAME)))
                .isEqualTo(
                        P + ", please choose a promissory note to send to " + "<@2>" + " as part of _" + NAME + "_.");
        assertThat(en(Msg.of("faction.visionariaSelect.copied")
                        .with("player", P)
                        .with("tech", "_Gravity Drive_")
                        .with("name", NAME)))
                .isEqualTo(P + " also acquired " + "_Gravity Drive_" + " due to _" + NAME + "_.");
        assertThat(en(Msg.of("common.agenda.currentCommandTokensGainCommandTokens")
                        .with("player", P)
                        .with("tokens", "3/3/2")))
                .isEqualTo(
                        P + ", your current command tokens are " + "3/3/2" + ". Use buttons to gain command tokens.");
    }
}
