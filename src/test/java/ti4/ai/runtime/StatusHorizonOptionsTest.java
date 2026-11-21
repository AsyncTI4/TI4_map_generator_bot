package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class StatusHorizonOptionsTest {

    @Test
    void cardsCannotCrowdComponentRulesOutOfTheTopThree() {
        // Four playable cards and two component rules: the top three must still hold a rule.
        List<String> merged = StatusHorizonProbe.interleaved(
                List.of("Sling Relay", "relic action"), List.of("card a", "card b", "card c", "card d"));

        assertThat(merged.subList(0, 3)).containsExactly("Sling Relay", "card a", "relic action");
        assertThat(merged).hasSize(6).endsWith("card c", "card d");
    }

    @Test
    void oneKindAloneKeepsItsOrder() {
        assertThat(StatusHorizonProbe.interleaved(List.<String>of(), List.of("card a", "card b")))
                .containsExactly("card a", "card b");
    }
}
