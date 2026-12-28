package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ti4.ai.AiSettings;
import ti4.ai.AiTestGame;
import ti4.ai.fallback.FallbackLog;
import ti4.ai.profile.AiProfile;
import ti4.ai.runtime.AiTickRunner.SeatTick;
import ti4.testUtils.BaseTi4Test;

// A seat that took several long turns in a row (everyone else had passed) reached its 150 presses an hour with its
// public objective press, and the whole table then waited minutes for its secret objective choice.
class PressCapTest extends BaseTi4Test {

    private static final long NOW = AiTestGame.NOW;
    private static final int CAP = AiSettings.RUNAWAY_PRESS_CAP_PER_HOUR;

    private AiTestGame test;
    private AiSeatState state;
    private AiLane lane;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        lane = new AiLane(test.game.getName());
        state = lane.seat(test.nekro.getUserID());
    }

    @Test
    void aSeatStopsAtTheCapInTheActionPhase() {
        test.game.setPhaseOfGame("action");
        press(CAP - 1);
        assertThat(PressCap.isReached(test.game, state, NOW)).isFalse();

        press(1);
        assertThat(PressCap.isReached(test.game, state, NOW)).isTrue();
    }

    // The reserve is itself limited, so a loop in the status phase still stops.
    @ParameterizedTest
    @ValueSource(strings = {"statusScoring", "statusHomework"})
    void aSeatAtTheCapHasASmallReserveForTheStatusPhase(String phase) {
        test.game.setPhaseOfGame(phase);
        press(CAP + 19);
        assertThat(PressCap.isReached(test.game, state, NOW)).isFalse();

        press(1);
        assertThat(PressCap.isReached(test.game, state, NOW)).isTrue();
    }

    @Test
    void aStuckSeatReportsThatItIsAtTheCap() {
        test.game.setPhaseOfGame("statusScoring");
        press(CAP + 20);
        state.stallAge("secret objective scoring", NOW - 3_600_000L);
        test.game.setStoredValue("nekroround" + test.game.getRound() + "PO", "None");

        AiTickRunner.handleIdle(new SeatTick(
                lane, state, test.game, test.nekro, null, AiProfile.of(test.nekro), List.of(), false, NOW));

        assertThat(FallbackLog.recent(test.game)).hasSize(1);
        assertThat(FallbackLog.recent(test.game).getFirst().outcome()).contains("hourly press cap");
    }

    private void press(int times) {
        for (int index = 0; index < times; index++) state.recordPressed("message|button", NOW);
    }
}
