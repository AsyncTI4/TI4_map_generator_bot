package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;
import ti4.testUtils.BaseTi4Test;

class DiscordLimitsTest extends BaseTi4Test {

    @Test
    void fitKeepsTextWithinTheLimit() {
        String exact = "x".repeat(DiscordLimits.BUTTON_LABEL);

        assertThat(DiscordLimits.fit("Done", DiscordLimits.BUTTON_LABEL, "common.done.button", SupportedLanguage.EN))
                .isEqualTo("Done");
        assertThat(DiscordLimits.fit(exact, DiscordLimits.BUTTON_LABEL, "common.x.button", SupportedLanguage.EN))
                .isSameAs(exact);
        assertThat(DiscordLimits.fit(null, DiscordLimits.BUTTON_LABEL, "common.x.button", SupportedLanguage.EN))
                .isNull();
    }

    @Test
    void fitTruncatesWithAnEllipsis() {
        String text = "abcdefghij".repeat(5);

        String fitted =
                DiscordLimits.fit(text, DiscordLimits.MODAL_TITLE, "common.pick.modalTitle", SupportedLanguage.RU);

        assertThat(fitted).hasSize(DiscordLimits.MODAL_TITLE).endsWith("...");
        assertThat(fitted).isEqualTo(text.substring(0, DiscordLimits.MODAL_TITLE - 3) + "...");
    }

    @Test
    void limitForKeyReadsTheSuffix() {
        assertThat(DiscordLimits.limitForKey("common.done.button")).hasValue(80);
        assertThat(DiscordLimits.limitForKey("ac.pick.select")).hasValue(100);
        assertThat(DiscordLimits.limitForKey("ac.pick.placeholder")).hasValue(150);
        assertThat(DiscordLimits.limitForKey("agenda.vote.modalTitle")).hasValue(45);
        assertThat(DiscordLimits.limitForKey("agenda.vote.modalLabel")).hasValue(45);
        assertThat(DiscordLimits.limitForKey("status.score.embedField")).hasValue(1024);
        assertThat(DiscordLimits.limitForKey("status.score.embedTitle")).hasValue(256);
        // Message bodies have no suffix: MessageHelper splits them instead.
        for (String key : List.of("turn.start.body", "turn.start", "button", "turn.buttonLabel", "")) {
            assertThat(DiscordLimits.limitForKey(key)).as(key).isEqualTo(OptionalInt.empty());
        }
        assertThat(DiscordLimits.limitForKey(null)).isEmpty();
    }

    @Test
    void constantsMatchDiscord() {
        assertThat(DiscordLimits.BUTTON_LABEL).isEqualTo(80);
        assertThat(DiscordLimits.SELECT_OPTION).isEqualTo(100);
        assertThat(DiscordLimits.PLACEHOLDER).isEqualTo(150);
        assertThat(DiscordLimits.MODAL_TITLE).isEqualTo(45);
        assertThat(DiscordLimits.MODAL_LABEL).isEqualTo(45);
        assertThat(DiscordLimits.EMBED_FIELD).isEqualTo(1024);
        assertThat(DiscordLimits.EMBED_TITLE).isEqualTo(256);
        assertThat(DiscordLimits.MESSAGE).isEqualTo(2000);
    }

    @Test
    void modalTitleAndLabelRenderThenFit() {
        Msg ordinal = Msg.of(Plural.ORDINAL_KEY).with("n", Arg.count(3)).with("num", "3");

        assertThat(DiscordLimits.modalTitle(ordinal, SupportedLanguage.EN, null))
                .isEqualTo("3rd");
        assertThat(DiscordLimits.modalLabel(ordinal, SupportedLanguage.EN, null))
                .isEqualTo("3rd");
        Msg longOrdinal = ordinal.with("num", "9".repeat(60));
        assertThat(DiscordLimits.modalTitle(longOrdinal, SupportedLanguage.EN, null))
                .hasSize(DiscordLimits.MODAL_TITLE)
                .endsWith("...");
    }
}
