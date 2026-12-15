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
 * Oracles for the Helper vote and payment summaries. Each expected value is the English string the code built before
 * the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class HelperTextTest extends BaseTi4Test {

    private static String text(SupportedLanguage lang, String key, Map<String, Object> args) {
        Msg msg = Msg.of(key);
        for (Map.Entry<String, Object> arg : args.entrySet()) {
            msg = arg.getValue() instanceof Integer number
                    ? msg.with(arg.getKey(), number)
                    : msg.with(arg.getKey(), Arg.raw(arg.getValue().toString()));
        }
        return Texts.getBean().render(msg, lang, null);
    }

    private static String en(String key, Map<String, Object> args) {
        return text(SupportedLanguage.EN, key, args);
    }

    private static String ru(String key, Map<String, Object> args) {
        return text(SupportedLanguage.RU, key, args);
    }

    @Test
    void voteLinesMatch() {
        for (int count = 1; count <= 2; count++) {
            String votes = " vote" + (count == 1 ? "" : "s");
            assertThat(en("agenda.spentVotes.tradeGoods", Map.of("count", count, "votes", count * 2)))
                    .isEqualTo("Spent " + count + " trade good" + (count == 1 ? "" : "s") + " for " + count * 2
                            + " votes.");
            assertThat(en("agenda.spentVotes.infantry", Map.of("count", count)))
                    .isEqualTo("Spent " + count + " infantry for " + count + votes + ".");
            assertThat(en("agenda.spentVotes.planet", Map.of("planet", "Jord (4/2)", "count", count)))
                    .isEqualTo("Jord (4/2) for " + count + votes);
            assertThat(en("agenda.spentVotes.zeal", Map.of("count", count)))
                    .isEqualTo("Used **Zeal** ability for " + count + votes + ".");
        }
        assertThat(en("agenda.spentVotes.header", Map.of("player", "E"))).isEqualTo("E used the following: ");
    }

    @Test
    void voteTotalsMatch() {
        assertThat(total("secret", 1)).isEqualTo("For a total of **1** vote on the outcome \"_X_\".");
        assertThat(total("strategyCard", 3)).isEqualTo("For a total of **3** votes on the outcome \"**X**\".");
        assertThat(total("plain", 0)).isEqualTo("For a total of **0** votes on the outcome \"X\".");
        assertThat(ru("agenda.spentVotes.total", Map.of("count", 5, "style", "plain", "outcome", "X")))
                .isEqualTo("Всего **5** голосов за вариант «X».");
    }

    private static String total(String style, int votes) {
        return en("agenda.spentVotes.total", Map.of("count", votes, "style", style, "outcome", "X"));
    }

    @Test
    void paymentLinesMatch() {
        assertThat(en("common.payment.tradeGoods", Map.of("count", 1, "emoji", "T", "before", 3, "after", 2)))
                .isEqualTo("Spent 1 trade good T (3->2) ");
        assertThat(en("common.payment.keleresAgent", Map.of("count", 1)))
                .isEqualTo("Xander Alexin Victori III, the Keleres agent, for 1 commodity");
        assertThat(en("common.payment.keleresAgent", Map.of("count", 2)))
                .isEqualTo("Xander Alexin Victori III, the Keleres agent, for 2 commodities");
        assertThat(en("common.payment.aiDevelopmentAlgorithm", Map.of("emoji", "W", "use", "resources", "count", 1)))
                .isEqualTo("Exhausted W_AI Development Algorithm_ for 1 resource.");
        assertThat(en("common.payment.aiDevelopmentAlgorithm", Map.of("emoji", "W", "use", "prerequisite", "count", 0)))
                .isEqualTo(
                        "Exhausted W_AI Development Algorithm_ to ignore a prerequisite on a unit upgrade technology.");
        assertThat(en("common.payment.header", Map.of("player", "P"))).isEqualTo("P exhausted the following: ");
    }

    @Test
    void paymentTotalsMatch() {
        assertThat(en("common.payment.totalResources", Map.of("count", 1, "buildCost", "none", "cost", 0)))
                .isEqualTo("for a total spend of 1 resource");
        assertThat(en("common.payment.totalResources", Map.of("count", 2, "buildCost", "known", "cost", 4)))
                .isEqualTo("for a total spend of 2 resources (preceding build cost 4 resources)");
        assertThat(en("common.payment.totalBoth", Map.of("count", 1, "influence", 3, "combined", "no")))
                .isEqualTo("for a total spend of 1 resource or 3 influence.");
        assertThat(en("common.payment.totalBoth", Map.of("count", 2, "influence", 3, "combined", "yes")))
                .isEqualTo("for a total spend of 2 resources and 3 influence.");
        assertThat(ru("common.payment.totalResources", Map.of("count", 21, "buildCost", "known", "cost", 2)))
                .isEqualTo("Всего потрачено: 21 ресурс (стоимость производства: 2 ресурса)");
    }

    @Test
    void endOfGameNoteMatches() {
        assertThat(en("common.gameEnd.fowNote", Map.of())).isEqualTo("""
                ## Note about FoW
                When you press **End Game** all the game channels will be deleted immediately!
                A new thread will be generated under the **#fow-war-stories** channel.
                Round Summaries will be shared there. So it is advised to hold end-of-game chat until then.""");
    }
}
