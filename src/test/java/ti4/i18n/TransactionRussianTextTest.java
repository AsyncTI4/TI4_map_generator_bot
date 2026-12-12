package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TransactionRussianTextTest {

    private static String ru(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.RU, null);
    }

    // Russian counts take one/few/many forms; 11 is "many" even though it ends in 1.
    @ParameterizedTest
    @CsvSource({
        "1, 1 товар отправлен",
        "2, 2 товара отправлено",
        "5, 5 товаров отправлено",
        "11, 11 товаров отправлено",
        "21, 21 товар отправлен"
    })
    void sentTradeGoodsUseRussianPluralForms(long count, String expected) {
        assertThat(ru(Msg.of("transaction.sent.tradeGoods")
                        .with("player", Arg.raw("@Ann"))
                        .with("count", Arg.count(count))
                        .with("target", Arg.raw("@Bob"))))
                .isEqualTo("@Ann: " + expected + " игроку @Bob.");
    }

    // Commodities are uncountable in Russian, so they are counted as "units of commodities".
    @ParameterizedTest
    @CsvSource({
        "1, 1 единица продукции отправлена",
        "2, 2 единицы продукции отправлено",
        "5, 5 единиц продукции отправлено",
        "11, 11 единиц продукции отправлено",
        "21, 21 единица продукции отправлена"
    })
    void sentCommoditiesUseRussianPluralForms(long count, String expected) {
        assertThat(ru(Msg.of("transaction.sent.commodities")
                        .with("player", Arg.raw("@Ann"))
                        .with("count", Arg.count(count))
                        .with("target", Arg.raw("@Bob"))))
                .isEqualTo("@Ann: " + expected + " игроку @Bob.");
    }

    @Test
    void offerSummaryNamesSenderAndReceiver() {
        assertThat(ru(Msg.of("transaction.send.public")
                        .with("player", Arg.raw("@Ann"))
                        .with("target", Arg.raw("@Bob"))
                        .with("offer", Arg.raw("товары ×3"))))
                .isEqualTo("Предложение сделки от @Ann игроку @Bob:\nтовары ×3");
    }

    @Test
    void hiddenOfferLineCountsTradeGoods() {
        assertThat(ru(Msg.of("transaction.offer.hidden.tradeGoods").with("amount", Arg.raw("3"))))
                .isEqualTo("товары ×3");
    }

    // Promissory note names stay English inside Russian guillemets.
    @Test
    void promissoryNotePlayLabelKeepsEnglishName() {
        assertThat(ru(Msg.of("transaction.pn.play.button").with("pn", Arg.raw("Trade Agreement"))))
                .isEqualTo("Разыграть «Trade Agreement»");
    }
}
