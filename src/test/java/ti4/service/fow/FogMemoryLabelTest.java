package ti4.service.fow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FogMemoryLabelTest {

    @Test
    void roundSeenIsStoredWithoutEnglishText() {
        String stored = FogMemoryLabel.roundSeen(4);

        assertThat(stored)
                .isEqualTo("~r4")
                .doesNotContain("Rnd")
                .doesNotContain(" ")
                .doesNotContain(",");
        assertThat(FogMemoryLabel.roundSeenIn(stored)).hasValue(4);
        assertThat(FogMemoryLabel.marksRoundSeen(stored)).isTrue();
    }

    @Test
    void roundSeenRendersAsTheOldEnglishText() {
        assertThat(FogMemoryLabel.displayText(FogMemoryLabel.roundSeen(4))).isEqualTo("Rnd 4");
        assertThat(FogMemoryLabel.displayText(FogMemoryLabel.roundSeen(12))).isEqualTo("Rnd 12");
    }

    // Saves written before the change hold "Rnd N"; they must keep drawing at the round position, unchanged.
    @Test
    void legacyRoundLabelsStillMarkRoundSeenAndRenderAsWritten() {
        assertThat(FogMemoryLabel.marksRoundSeen("Rnd 3")).isTrue();
        assertThat(FogMemoryLabel.displayText("Rnd 3")).isEqualTo("Rnd 3");
        assertThat(FogMemoryLabel.roundSeenIn("Rnd 3")).isEmpty();
    }

    // The old check was startsWith("Rnd"), so a GM label such as "Rndm" also drew at the round position.
    @Test
    void anyLabelStartingWithRndKeepsTheOldRoundPlacement() {
        assertThat(FogMemoryLabel.marksRoundSeen("Rndm")).isTrue();
        assertThat(FogMemoryLabel.displayText("Rndm")).isEqualTo("Rndm");
    }

    @Test
    void customLabelsPassThroughUnchanged() {
        assertThat(FogMemoryLabel.marksRoundSeen("Spooky Ruins")).isFalse();
        assertThat(FogMemoryLabel.displayText("Spooky Ruins")).isEqualTo("Spooky Ruins");
        assertThat(FogMemoryLabel.marksRoundSeen("~rx")).isFalse();
        assertThat(FogMemoryLabel.displayText("~rx")).isEqualTo("~rx");
    }

    @Test
    void missingLabelsStayMissing() {
        assertThat(FogMemoryLabel.marksRoundSeen(null)).isFalse();
        assertThat(FogMemoryLabel.displayText(null)).isNull();
        assertThat(FogMemoryLabel.roundSeenIn(null)).isEmpty();
    }
}
