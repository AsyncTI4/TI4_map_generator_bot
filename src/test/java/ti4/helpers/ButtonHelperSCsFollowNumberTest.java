package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ButtonHelperSCsFollowNumberTest {

    @Test
    void readsTheStrategyCardFromTheId() {
        assertThat(ButtonHelperSCs.followedScNumber("sc_follow_7", "Spend A Strategy Token"))
                .hasValue(7);
        assertThat(ButtonHelperSCs.followedScNumber("sc_no_follow_12", "Не следовать"))
                .hasValue(12);
    }

    @Test
    void legacyIdsWithoutANumberFallBackToTheLabel() {
        // Very old follow buttons put the card number at the end of the label.
        assertThat(ButtonHelperSCs.followedScNumber("sc_follow", "Follow #3")).hasValue(3);
        assertThat(ButtonHelperSCs.followedScNumber("sc_follow", "Follow 12")).hasValue(12);
    }

    @Test
    void noNumberAnywhereGivesNothing() {
        assertThat(ButtonHelperSCs.followedScNumber("sc_follow_trade", "Spend A Strategy Token"))
                .isEmpty();
        assertThat(ButtonHelperSCs.followedScNumber("sc_follow_trade", null)).isEmpty();
    }
}
