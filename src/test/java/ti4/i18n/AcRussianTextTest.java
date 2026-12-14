package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AcRussianTextTest {

    private static String ru(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.RU, null);
    }

    // Russian counts take one/few/many forms; 11 is "many" even though it ends in 1.
    @ParameterizedTest
    @CsvSource({
        "1, 1 случайную карту действия",
        "2, 2 случайные карты действий",
        "5, 5 случайных карт действий",
        "11, 11 случайных карт действий",
        "21, 21 случайную карту действия"
    })
    void randomDiscardUsesRussianPluralForms(long count, String expected) {
        assertThat(ru(Msg.of("ac.discard.discardedRandom")
                        .with("player", Arg.raw("@Ann"))
                        .with("count", Arg.count(count))))
                .isEqualTo("@Ann сбрасывает " + expected + ".");
    }

    @ParameterizedTest
    @CsvSource({"1, 1 единицу продукции", "3, 3 единицы продукции", "7, 7 единиц продукции"})
    void salvageCountsCommodities(long count, String expected) {
        assertThat(ru(Msg.of("ac.resolve.salvage.stole")
                        .with("player", Arg.raw("@Ann"))
                        .with("target", Arg.raw("@Bob"))
                        .with("count", Arg.count(count))))
                .isEqualTo("@Ann крадёт " + expected + " у игрока @Bob картой _«Salvage»_.");
    }

    // The Target enum select keeps every branch; an unknown target falls back to a planet.
    @ParameterizedTest
    @CsvSource({"law, закон", "spaceDock, база", "systemAndPlayer, система и игрок", "unknown, планета"})
    void declareReminderNamesTheTarget(String target, String expected) {
        assertThat(ru(Msg.of("ac.target.declare").with("target", Arg.raw(target))))
                .endsWith("Цель: " + expected + ".");
    }

    // =0 has its own wording; every other count names the destroyed PDS.
    @Test
    void crippleDefensesHandlesZeroPds() {
        assertThat(ru(crippled(0)))
                .isEqualTo("@Ann, вы подорвали оборону планеты «Mecatol Rex». ПСО для уничтожения не было.");
        assertThat(ru(crippled(2))).isEqualTo("@Ann, вы подорвали оборону планеты «Mecatol Rex» и уничтожили 2 ПСО.");
    }

    private static Msg crippled(long count) {
        return Msg.of("ac.resolve.cripple.actor")
                .with("player", Arg.raw("@Ann"))
                .with("planet", Arg.raw("Mecatol Rex"))
                .with("count", Arg.count(count));
    }

    @Test
    void handButtonKeepsNumberAndEnglishCardName() {
        assertThat(ru(Msg.of("ac.hand.card.button").with("value", Arg.raw("3")).with("card", Arg.raw("Sabotage"))))
                .isEqualTo("(3) Sabotage");
    }

    @Test
    void sabotageCancelNamesTheMethod() {
        assertThat(ru(Msg.of("ac.sabotage.canceled")
                        .with("gamePing", Arg.raw("@game"))
                        .with("card", Arg.raw("Plague"))
                        .with("targetKnown", Arg.raw("no"))
                        .with("target", Arg.raw(""))
                        .with("player", Arg.raw("@Ann"))
                        .with("method", Arg.raw("sabotage"))
                        .with("exhaust", Arg.raw("none"))))
                .isEqualTo(
                        "@game, карту действия _«Plague»_, которую разыграл кто-то, отменяет @Ann с помощью карты _«Sabotage»_!");
    }
}
