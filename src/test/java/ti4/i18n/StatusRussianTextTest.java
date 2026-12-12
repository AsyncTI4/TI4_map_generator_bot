package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StatusRussianTextTest {

    private static String ru(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.RU, null);
    }

    // Russian counts take one/few/many forms; 11 is "many" even though it ends in 1.
    @ParameterizedTest
    @CsvSource({"1, 1 товар", "2, 2 товара", "5, 5 товаров", "11, 11 товаров", "21, 21 товар"})
    void geneticResearchTradeGoodsUseRussianPluralForms(long count, String expected) {
        assertThat(ru(Msg.of("status.start.geneticResearch")
                        .with("player", Arg.raw("@Ann"))
                        .with("tradeGoods", Arg.count(count))))
                .isEqualTo("@Ann: благодаря _«Genetic Research»_ получено " + expected + ".");
    }

    @ParameterizedTest
    @CsvSource({"1, 1 секретную цель", "2, 2 секретные цели", "5, 5 секретных целей", "21, 21 секретную цель"})
    void drawnSecretObjectivesUseRussianPluralForms(long count, String expected) {
        assertThat(ru(Msg.of("status.secret.drew")
                        .with("player", Arg.raw("@Ann"))
                        .with("count", Arg.count(count))))
                .isEqualTo("@Ann берёт " + expected + ".");
    }

    @ParameterizedTest
    @CsvSource({
        "agenda, Готово к фазе политики",
        "benediction, Готово к фазе «Benediction»",
        "strategy, Готово к фазе стратегии"
    })
    void readinessButtonUsesRussianForEachNextPhase(String phase, String expected) {
        assertThat(ru(Msg.of("status.end.readyFor.button").with("phase", Arg.raw(phase))))
                .isEqualTo(expected);
    }

    // The pools with nothing spent are left out of the sentence.
    @Test
    void leadFromTheFrontNamesOnlyThePoolsSpentFrom() {
        assertThat(ru(Msg.of("status.score.leadFromTheFront.spent")
                        .with("player", Arg.raw("@Ann"))
                        .with("strategy", Arg.count(0))
                        .with("tactic", Arg.count(3))
                        .with("emelpar", Arg.raw("no"))))
                .isEqualTo("@Ann: из тактического резерва убрано 3 жетона приказа.");
    }

    // The English quirk "two stage 2 public objectives has been revealed" is not carried over.
    @Test
    void twoStageTwoRevealUsesPluralVerb() {
        assertThat(ru(Msg.of("status.reveal.twoStage2").with("ping", Arg.raw("@everyone"))))
                .isEqualTo("@everyone, раскрыты две общие цели этапа 2.");
    }

    // Statements about a mentioned player stay impersonal, so they need no grammatical gender.
    @Test
    void notScoringSecretIsImpersonal() {
        assertThat(ru(Msg.of("status.scoring.notScoringSecret").with("player", Arg.raw("@Ann"))))
                .isEqualTo("@Ann: решено пока не выполнять секретную цель.");
    }

    // Objective names stay English inside Russian guillemets.
    @Test
    void scoredObjectiveKeepsEnglishName() {
        assertThat(ru(Msg.of("status.score.scored")
                        .with("player", Arg.raw("@Ann"))
                        .with("emoji", Arg.raw(":po1:"))
                        .with("objective", Arg.raw("Expand Borders"))))
                .isEqualTo("@Ann выполняет цель :po1: _«Expand Borders»_.");
    }
}
