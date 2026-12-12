package ti4.service.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Russian renderings of the tactical bundle (1-4-ru): the plural forms for 1, 2, 5, 11 and 21, the leading space the
 * summary fragments need, and a landing label built the way TacticalMessages builds it.
 */
class TacticalRussianTextTest extends BaseTi4Test {

    private static String ru(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.RU, null);
    }

    @Test
    void movementDistanceUsesRussianPluralsAndKeepsItsLeadingSpace() {
        assertThat(ru(Msg.of("tactical.summary.distance").with("distance", Arg.count(1))))
                .isEqualTo(" (расстояние: 1 система)");
        assertThat(ru(Msg.of("tactical.summary.distance").with("distance", Arg.count(2))))
                .isEqualTo(" (расстояние: 2 системы)");
        assertThat(ru(Msg.of("tactical.summary.distance").with("distance", Arg.count(5))))
                .isEqualTo(" (расстояние: 5 систем)");
        assertThat(ru(Msg.of("tactical.summary.distance").with("distance", Arg.count(11))))
                .isEqualTo(" (расстояние: 11 систем)");
        assertThat(ru(Msg.of("tactical.summary.distance").with("distance", Arg.count(21))))
                .isEqualTo(" (расстояние: 21 система)");
        assertThat(ru(Msg.of("tactical.summary.fromPlanet").with("planet", Arg.raw("Jord"))))
                .isEqualTo(" с планеты «Jord»");
    }

    @Test
    void productionSummaryInflectsUnitsAndResources() {
        assertThat(ru(Msg.of("tactical.production.summary.total")
                        .with("count", Arg.count(1))
                        .with("cost", Arg.count(2))))
                .isEqualTo("Всего 1 отряд на сумму 2 ресурса.");
        assertThat(ru(Msg.of("tactical.production.summary.totalProductionLimit")
                        .with("count", Arg.count(5))
                        .with("cost", Arg.count(11))
                        .with("limit", "7")))
                .isEqualTo("Всего 5 отрядов (лимит ПРОИЗВОДСТВА — 7) на сумму 11 ресурсов.");
        assertThat(ru(Msg.of("tactical.production.summary.cost").with("cost", Arg.count(21))))
                .isEqualTo("Стоимость: 21 ресурс.");
    }

    @Test
    void commandTokenGainUsesRussianPlurals() {
        assertThat(ru(Msg.of("tactical.done.tokens.final")
                        .with("player", Arg.raw("<:sol:1>"))
                        .with("final", Arg.raw("3/3/2"))
                        .with("showGain", "yes")
                        .with("gain", Arg.count(5))))
                .isEqualTo(
                        "<:sol:1>, итоговое распределение жетонов приказов — 3/3/2. Всего получено 5 жетонов приказов.");
    }

    @Test
    void landingLabelKeepsTheEnglishUnitAndQuotesThePlanet() {
        assertThat(ru(TacticalMessages.landButton(2, " red ", " Damaged", "Infantry", "Jord")))
                .isEqualTo("Высадить 2 red  Damaged Infantry на «Jord»");
        assertThat(ru(Msg.of("tactical.retreat.mech.button")
                        .with("count", Arg.count(5))
                        .with("planet", Arg.raw("Jord"))))
                .isEqualTo("Отвести 5 мехов с «Jord»");
    }
}
