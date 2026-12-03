package ti4.discord.interactions.buttons.ids;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RingButtonIdsTest {

    @Test
    void readsTheRingNumberFromTheId() {
        assertThat(RingButtonIds.numberedRingId(3)).isEqualTo("ring_3");
        assertThat(RingButtonIds.ringNumber("FFCC_sol_ring_3")).contains("3");
        assertThat(RingButtonIds.ringNumber("ring_12")).contains("12");
    }

    @Test
    void ignoresOtherButtonsOfTheRingPicker() {
        assertThat(RingButtonIds.ringNumber("FFCC_sol_ring_corners")).isEmpty();
        assertThat(RingButtonIds.ringNumber("FFCC_sol_ringTile_000")).isEmpty();
        assertThat(RingButtonIds.ringNumber("FFCC_sol_blindTileSelection~MDL")).isEmpty();
        assertThat(RingButtonIds.ringNumber(null)).isEmpty();
    }
}
