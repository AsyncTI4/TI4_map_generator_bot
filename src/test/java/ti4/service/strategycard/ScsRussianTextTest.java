package ti4.service.strategycard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;

/** Russian renderings of the strategy card play and follow texts (1-3-ru): plurals, selects and fixed labels. */
class ScsRussianTextTest {

    @Test
    void leadershipReinforcementsUseRussianPluralForms() {
        // Russian needs one (1, 21), few (2) and many (5, 11) forms for both counts.
        assertThat(reinforcements(1, 1)).isEqualTo("Можно получить 1 жетон приказа из снабжения и потратить 1 товар.");
        assertThat(reinforcements(2, 2))
                .isEqualTo("Можно получить 2 жетона приказа из снабжения и потратить 2 товара.");
        assertThat(reinforcements(5, 5))
                .isEqualTo("Можно получить 5 жетонов приказов из снабжения и потратить 5 товаров.");
        assertThat(reinforcements(11, 11))
                .isEqualTo("Можно получить 11 жетонов приказов из снабжения и потратить 11 товаров.");
        assertThat(reinforcements(21, 21))
                .isEqualTo("Можно получить 21 жетон приказа из снабжения и потратить 21 товар.");
    }

    @Test
    void playHeaderSelectsTheWayTheCardWasResolved() {
        assertThat(ru(Msg.of("scs.play.header")
                        .with("cardEmojiWord", Arg.raw("Leadership"))
                        .with("kind", "other")
                        .with("player", Arg.raw("@Sol"))))
                .isEqualTo("Leadership: разыграна. Игрок — @Sol.");
        assertThat(ru(Msg.of("scs.play.header.fog")
                        .with("cardEmojiWord", Arg.raw("Leadership"))
                        .with("kind", "overruled")))
                .isEqualTo("Leadership: применена с помощью карты «Верховенство».");
    }

    @Test
    void followTokenKeepsItsLeadingSpaceAndNamesTheCard() {
        assertThat(ru(Msg.of("scs.followToken.spent").with("anyCard", "no").with("card", Arg.raw("Trade"))))
                .isEqualTo(" применяет второстепенную способность **«Trade»**."
                        + " Потрачен 1 жетон приказа из стратегического резерва.");
        assertThat(ru(Msg.of("scs.followToken.spent").with("anyCard", "yes").with("card", Arg.raw(""))))
                .startsWith(" применяет второстепенную способность карты стратегии.");
    }

    @Test
    void mahactAgentNamesYssarilAndCleverCleverOnlyWhenTheyApply() {
        assertThat(ru(mahact("no", "no")))
                .isEqualTo("@Sol, вы можете применить второстепенную способность **«Politics»** с помощью агента"
                        + " фракции «Генные Чародеи Мэхакт» — «Джей Мир Кан».");
        assertThat(ru(mahact("yes", "yes")))
                .endsWith(
                        "агента фракции «Генные Чародеи Мэхакт/Племена Иссарилов» — «Джей Мир Кан» (через «Умный, умный Шшру»).");
    }

    @Test
    void buttonsUseSentenceCaseWithoutAFinalPeriod() {
        assertThat(ru(Msg.of("scs.follow.notFollowing.button"))).isEqualTo("Не применять");
        assertThat(ru(Msg.of("scs.preDecline.dontFollow.button").with("card", Arg.raw("Warfare"))))
                .isEqualTo("Не применять «Warfare»");
    }

    private static Msg mahact(String cleverClever, String withYssaril) {
        return Msg.of("scs.followWith.mahactAgent")
                .with("player", Arg.raw("@Sol"))
                .with("card", Arg.raw("Politics"))
                .with("cleverClever", cleverClever)
                .with("withYssaril", withYssaril);
    }

    private static String reinforcements(int tokens, int tradeGoods) {
        return ru(Msg.of("scs.leadership.reinforcements")
                .with("tokens", Arg.count(tokens))
                .with("tradeGoods", Arg.count(tradeGoods)));
    }

    private static String ru(Msg msg) {
        return Texts.getBean().build(msg, SupportedLanguage.RU);
    }
}
