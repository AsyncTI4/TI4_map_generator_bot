package ti4.spring.service.gameevent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class DraftEventVisibilityTest {

    @Test
    void hidesBagsAndPicksWhileTheDraftRuns() {
        List<GameEventEntity> events =
                List.of(event(1, "MANUAL_COMMAND"), event(2, "DRAFT_STARTED"), event(3, "DRAFT_PICK"));

        assertThat(DraftEventVisibility.withoutUnfinishedDraft(events))
                .extracting(GameEventEntity::getSeq)
                .containsExactly(1L);
    }

    @Test
    void showsTheWholeDraftOnceItEnds() {
        List<GameEventEntity> events =
                List.of(event(1, "DRAFT_STARTED"), event(2, "DRAFT_PICK"), event(3, "DRAFT_ENDED"));

        assertThat(DraftEventVisibility.withoutUnfinishedDraft(events)).isEqualTo(events);
    }

    @Test
    void hidesASecondDraftButKeepsTheFinishedFirstOne() {
        List<GameEventEntity> events = List.of(
                event(1, "DRAFT_STARTED"), event(2, "DRAFT_ENDED"), event(3, "DRAFT_STARTED"), event(4, "DRAFT_PICK"));

        assertThat(DraftEventVisibility.withoutUnfinishedDraft(events))
                .extracting(GameEventEntity::getSeq)
                .containsExactly(1L, 2L);
    }

    // Some drafts never record an end, so the start of the game reveals them too.
    @Test
    void theStartOfTheGameAlsoRevealsTheDraft() {
        List<GameEventEntity> events = List.of(event(1, "DRAFT_PICK"), event(2, "GAME_STARTED"));

        assertThat(DraftEventVisibility.withoutUnfinishedDraft(events)).isEqualTo(events);
    }

    // A client that polls with "since" was never sent the hidden rows, so they arrive with the end of the draft.
    @Test
    void aPollingClientGetsTheHiddenRowsWhenTheDraftEnds() {
        List<GameEventEntity> events = List.of(
                event(1, "MANUAL_COMMAND"), event(2, "DRAFT_STARTED"), event(3, "DRAFT_PICK"), event(4, "DRAFT_ENDED"));

        assertThat(DraftEventVisibility.becamePublicSince(events, 300))
                .extracting(GameEventEntity::getSeq)
                .containsExactly(2L, 3L, 4L);
        assertThat(DraftEventVisibility.becamePublicSince(events, 400)).isEmpty();
    }

    private static GameEventEntity event(long seq, String archetype) {
        GameEventEntity event = new GameEventEntity();
        event.setSeq(seq);
        event.setArchetype(archetype);
        event.setTimestampEpochMillis(seq * 100);
        return event;
    }
}
