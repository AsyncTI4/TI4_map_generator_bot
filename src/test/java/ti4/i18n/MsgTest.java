package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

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
        assertThatThrownBy(() -> Msg.of("common.sample").with("a", null)).isInstanceOf(NullPointerException.class);
    }
}
