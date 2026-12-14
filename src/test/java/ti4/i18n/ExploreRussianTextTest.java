package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ExploreRussianTextTest {

    private static String ru(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.RU, null);
    }

    // Russian counts take one/few/many forms; 11 is "many" even though it ends in 1.
    @ParameterizedTest
    @CsvSource({
        "1, 1 жетон приказа",
        "2, 2 жетона приказа",
        "5, 5 жетонов приказов",
        "11, 11 жетонов приказов",
        "21, 21 жетон приказа"
    })
    void commandTokenCountsUseRussianPluralForms(long count, String expected) {
        assertThat(ru(Msg.of("explore.commandTokens.gain")
                        .with("player", Arg.raw("@Ann"))
                        .with("tokens", Arg.raw("3/3/2"))
                        .with("count", Arg.count(count))))
                .isEqualTo("@Ann, сейчас в ваших резервах 3/3/2. С помощью кнопок получите " + expected + ".");
    }

    @ParameterizedTest
    @CsvSource({
        "1, 1 фрагмент реликвии",
        "2, 2 фрагмента реликвии",
        "5, 5 фрагментов реликвий",
        "11, 11 фрагментов реликвий",
        "21, 21 фрагмент реликвии"
    })
    void sentFragmentsUseRussianPluralForms(long count, String expected) {
        assertThat(ru(Msg.of("explore.relic.fragments.sent")
                        .with("sender", Arg.raw("@Ann"))
                        .with("receiver", Arg.raw("@Bob"))
                        .with("trait", Arg.raw("cultural"))
                        .with("emoji", Arg.raw("C"))
                        .with("count", Arg.count(count))))
                .isEqualTo("@Ann передаёт @Bob: " + expected + " (cultural C)");
    }

    @Test
    void convertButtonAgreesWithTheCount() {
        assertThat(ru(Msg.of("explore.abandonedWarehouses.convert.button").with("count", Arg.count(1))))
                .isEqualTo("Сконвертировать 1 продукцию в товар");
        assertThat(ru(Msg.of("explore.abandonedWarehouses.convert.button").with("count", Arg.count(2))))
                .isEqualTo("Сконвертировать 2 продукции в товары");
    }

    // Russian has no articles, so the English article select renders nothing.
    @Test
    void foundCardDropsTheArticleAndNamesThePlanet() {
        assertThat(ru(Msg.of("explore.found")
                        .with("faction", Arg.raw("Hacan"))
                        .with("article", Arg.raw("an"))
                        .with("card", Arg.raw("Abandoned Warehouses"))
                        .with("where", Arg.raw("planet"))
                        .with("planet", Arg.raw("Mecatol Rex"))))
                .isEqualTo("Hacan: найдена карта _«Abandoned Warehouses»_ на планете «Mecatol Rex».");
        assertThat(ru(Msg.of("explore.found")
                        .with("faction", Arg.raw("Hacan"))
                        .with("article", Arg.raw("none"))
                        .with("card", Arg.raw("Ion Storm"))
                        .with("where", Arg.raw("space"))
                        .with("planet", Arg.raw(""))))
                .isEqualTo("Hacan: найдена карта _«Ion Storm»_.");
    }

    @Test
    void purgedFragmentNamesItsTrait() {
        assertThat(ru(Msg.of("explore.relic.fragments.purgedOne")
                        .with("player", Arg.raw("@Ann"))
                        .with("trait", Arg.raw("hazardous"))
                        .with("supermassive", Arg.raw("yes"))
                        .with("emoji", Arg.raw("H"))
                        .with("id", Arg.raw("hrf1"))))
                .isEqualTo("@Ann: изгнан сверхмассивный Hопасный фрагмент реликвии.");
        assertThat(ru(Msg.of("explore.relic.fragments.purgedOne")
                        .with("player", Arg.raw("@Ann"))
                        .with("trait", Arg.raw("other"))
                        .with("supermassive", Arg.raw("no"))
                        .with("emoji", Arg.raw(""))
                        .with("id", Arg.raw("xrf9"))))
                .isEqualTo("@Ann: изгнан xrf9 фрагмент реликвии.");
    }

    @Test
    void gainTokenKeepsItsLeadingSpace() {
        assertThat(ru(Msg.of("explore.volatileFuelSource.gainToken").with("tokens", Arg.raw("3/3/2"))))
                .isEqualTo(" Получите 1 жетон приказа. Сейчас в ваших резервах 3/3/2.");
    }

    @Test
    void cardsInfoHeaderNamesTheCommand() {
        assertThat(ru(Msg.of("cardsinfo.header")
                        .with("player", Arg.raw("@Ann"))
                        .with("kind", Arg.raw("slash"))
                        .with("command", Arg.raw("/cards_info"))))
                .isEqualTo("@Ann: информация о картах обновлена командой `/cards_info`");
        assertThat(ru(Msg.of("cardsinfo.header")
                        .with("player", Arg.raw("@Ann"))
                        .with("kind", Arg.raw("none"))
                        .with("command", Arg.raw(""))))
                .isEqualTo("@Ann: информация о картах обновлена");
    }

    @Test
    void cardsInfoButtonsKeepTheFactionName() {
        assertThat(ru(Msg.of("cardsinfo.useAgent.button").with("faction", Arg.raw("Hacan"))))
                .isEqualTo("Использовать агента Hacan");
        assertThat(ru(Msg.of("cardsinfo.refresh.button"))).isEqualTo("Обновить ветку с картами");
    }
}
