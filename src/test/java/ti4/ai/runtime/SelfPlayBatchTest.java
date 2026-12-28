package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SelfPlayBatchTest {

    @Test
    void oneThreadPlaysBothGamesOfAPairInOrder() {
        assertThat(SelfPlayBatch.turns(SelfPlayBatch.slotsFrom(0, 4), true))
                .containsExactly(List.of(0, 1), List.of(2, 3));
    }

    // -Dai.selfplay.firstslot can start a batch in the middle of a pair, and an odd game count can end it there.
    @Test
    void halfAPairAtEitherEndPlaysAlone() {
        assertThat(SelfPlayBatch.turns(SelfPlayBatch.slotsFrom(5, 4), true))
                .containsExactly(List.of(5), List.of(6, 7), List.of(8));
    }

    @Test
    void gamesOutsideAnAbRunAreIndependent() {
        assertThat(SelfPlayBatch.turns(SelfPlayBatch.slotsFrom(2, 3), false))
                .containsExactly(List.of(2), List.of(3), List.of(4));
    }

    @Test
    void resultsComeBackInSlotOrder() throws Exception {
        assertThat(SelfPlayBatch.play(3, 6, 3, "batch-test", slot -> slot)).containsExactly(3, 4, 5, 6, 7, 8);
    }

    // A replay of chosen slots: a pair stays on one thread, a slot whose partner was left out plays alone.
    @Test
    void chosenSlotsKeepTheirPairsTogether() {
        assertThat(SelfPlayBatch.turns(List.of(5, 20, 21, 26), true))
                .containsExactly(List.of(5), List.of(20, 21), List.of(26));
    }
}
