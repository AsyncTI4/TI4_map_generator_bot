package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AgendaRussianTextTest {

    private static String ru(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.RU, null);
    }

    // Russian counts take one/few/many forms; 11 is "many" even though it ends in 1.
    @ParameterizedTest
    @CsvSource({"1, 1 игрок", "2, 2 игрока", "5, 5 игроков", "11, 11 игроков", "21, 21 игрок"})
    void playersStillToPreVoteUseRussianPluralForms(long count, String expected) {
        assertThat(ru(Msg.of("agenda.afters.allPassed.needPreVotes")
                        .with("count", Arg.count(count))
                        .with("hidden", Arg.raw("no"))))
                .isEqualTo("# Все игроки пропустили «после». Ещё не проголосовали заранее: " + expected + ".");
    }

    @ParameterizedTest
    @CsvSource({"1, 1 товар", "2, 2 товара", "5, 5 товаров", "11, 11 товаров", "21, 21 товар"})
    void tradeGoodsSentForDebtUseRussianPluralForms(long count, String expected) {
        assertThat(ru(Msg.of("agenda.debt.sentTradeGoods")
                        .with("sender", Arg.raw("@Ann"))
                        .with("receiver", Arg.raw("@Bob"))
                        .with("count", Arg.count(count))))
                .isEqualTo("@Ann отправляет @Bob " + expected + ".");
    }

    @Test
    void voteTallyKeepsBoldSpanAcrossFragments() {
        String tally = ru(Msg.of("agenda.voteCount.count")
                        .with("emoji", Arg.raw(":red:"))
                        .with("count", Arg.raw("7")))
                + ru(Msg.of("agenda.voteCount.additional")
                        .with("count", Arg.raw("2"))
                        .with("sources", Arg.raw("Xxcha")));
        assertThat(tally).isEqualTo("голосов: **:red: 7 + 2** дополнительно, источники:   Xxcha");
    }

    @Test
    void confirmVoteButtonIsSingularOnlyForOneVote() {
        assertThat(ru(Msg.of("agenda.vote.confirm.button")
                        .with("votes", Arg.raw("1"))
                        .with("single", Arg.raw("yes"))))
                .isEqualTo("Подтвердить голос (1)");
        assertThat(ru(Msg.of("agenda.vote.confirm.button")
                        .with("votes", Arg.raw("21"))
                        .with("single", Arg.raw("no"))))
                .isEqualTo("Подтвердить голоса (21)");
        assertThat(ru(Msg.of("agenda.rider.for.button"))).isEqualTo("За");
        assertThat(ru(Msg.of("agenda.rider.against.button"))).isEqualTo("Против");
    }

    @Test
    void whenAndAfterChoicesUseTimingWindowWording() {
        assertThat(ru(Msg.of("agenda.whens.playAWhen.button"))).isEqualTo("Сыграть «когда»");
        assertThat(ru(Msg.of("agenda.afters.noAfters.button"))).isEqualTo("Без «после» (пока)");
        assertThat(ru(Msg.of("agenda.afters.possibleList").with("count", Arg.count(2))))
                .isEqualTo("Способности «после», которые вы можете применить:");
        assertThat(ru(Msg.of("agenda.whens.decideNow")
                        .with("player", Arg.raw("@Ann"))
                        .with("count", Arg.count(5))))
                .endsWith("Сейчас вы можете применить 5 способностей «когда».");
    }
}
