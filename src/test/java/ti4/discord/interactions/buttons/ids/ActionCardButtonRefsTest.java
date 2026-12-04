package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.testUtils.BaseTi4Test;

class ActionCardButtonRefsTest extends BaseTi4Test {

    @Test
    void resolvesACardIdToItsTitle() {
        assertThat(ActionCardButtonRefs.isCardId("mining_initiative")).isTrue();
        assertThat(ActionCardButtonRefs.cardName("mining_initiative")).isEqualTo("Mining Initiative");
    }

    // Buttons posted before the change carry the English title; it passes through unchanged.
    @Test
    void passesALegacyTitleThrough() {
        assertThat(ActionCardButtonRefs.isCardId("Mining Initiative")).isFalse();
        assertThat(ActionCardButtonRefs.cardName("Mining Initiative")).isEqualTo("Mining Initiative");
    }

    @Test
    void matchesACardByIdOrByLegacyTitle() {
        assertThat(ActionCardButtonRefs.namesSameCardAs("mining_initiative", "mining_initiative"))
                .isTrue();
        assertThat(ActionCardButtonRefs.namesSameCardAs("Mining Initiative", "mining_initiative"))
                .isTrue();
        assertThat(ActionCardButtonRefs.namesSameCardAs("mining initiative", "mining_initiative"))
                .isTrue();
        assertThat(ActionCardButtonRefs.namesSameCardAs("imp_rider", "mining_initiative"))
                .isFalse();
    }

    // Reverse Engineer and Twinning match by card name, so another copy of the same card still matches the id.
    @Test
    void matchesAnotherCopyOfTheSameCard() {
        assertThat(ActionCardButtonRefs.namesSameCardAs("sabo1", "sabo2")).isTrue();
    }
}
