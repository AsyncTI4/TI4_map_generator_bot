package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.service.emoji.TI4Emoji;

class MsgTest {

    @Test
    void withReturnsACopyAndLeavesTheOriginalUnchanged() {
        Msg original = Msg.of("common.sample").with("a", 1);

        Msg extended = original.with("b", "two");

        assertThat(original.args()).containsExactly(Map.entry("a", 1));
        assertThat(extended.args()).containsExactly(Map.entry("a", 1), Map.entry("b", "two"));
        assertThat(extended.key()).isEqualTo("common.sample");
    }

    @Test
    void argumentOrderFollowsInsertionOrder() {
        Msg msg = Msg.of("common.sample")
                .with("zeta", 1)
                .with("alpha", 2)
                .with("mid", 3)
                .with("beta", 4);

        assertThat(msg.args().keySet()).containsExactly("zeta", "alpha", "mid", "beta");
    }

    @Test
    void argsAreCopiedAndUnmodifiable() {
        Map<String, Object> source = new HashMap<>();
        source.put("a", 1);
        Msg msg = new Msg("common.sample", source);

        source.put("b", 2);

        assertThat(msg.args()).containsOnlyKeys("a");
        assertThatThrownBy(() -> msg.args().put("c", 3)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void nullKeyOrValueIsRejected() {
        assertThatThrownBy(() -> Msg.of(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Msg.of("common.sample").with("a", (String) null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Msg.of("common.sample").with("a", (TI4Emoji) null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void emptyBuildsToNothing() {
        assertThat(Msg.EMPTY.build(SupportedLanguage.EN)).isEmpty();
        assertThat(Msg.EMPTY.build(SupportedLanguage.RU)).isEmpty();
    }

    @Test
    void buildMatchesTexts() {
        Msg msg = Msg.of("homebrew.arvaxiEngine.current").with("where", "Mecatol Rex");

        assertThat(msg.build(SupportedLanguage.RU)).isEqualTo(Texts.getBean().build(msg, SupportedLanguage.RU));
    }

    @Test
    void nestedMessageIsBuiltInTheOuterLanguage() {
        Msg current = Msg.of("homebrew.arvaxiEngine.current").with("where", "Mecatol Rex");
        Msg outer = Msg.of("homebrew.arvaxiEngine.choose")
                .with("player", "P")
                .with("engine", "E")
                .with("current", current);

        for (SupportedLanguage lang : new SupportedLanguage[] {SupportedLanguage.EN, SupportedLanguage.RU}) {
            String flat = Msg.of("homebrew.arvaxiEngine.choose")
                    .with("player", "P")
                    .with("engine", "E")
                    .with("current", current.build(lang))
                    .build(lang);
            assertThat(outer.build(lang)).isEqualTo(flat);
        }
        // The nested text is built into the outer message rather than printed as the record.
        assertThat(outer.build(SupportedLanguage.EN)).endsWith("\n-# Currently attached to Mecatol Rex.");
    }

    @Test
    void emptyNestedMessageLeavesNoTrace() {
        Msg outer = Msg.of("homebrew.arvaxiEngine.choose")
                .with("player", "P")
                .with("engine", "E")
                .with("current", Msg.EMPTY);

        assertThat(outer.build(SupportedLanguage.EN)).endsWith("Mobilization Engine to.");
    }
}
