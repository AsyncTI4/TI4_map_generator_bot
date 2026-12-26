package ti4.spring.service.gameevent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;

@UtilityClass
class DraftEventVisibility {

    private static final Set<String> DRAFT_PROGRESS = Set.of(GameEventType.DRAFT_STARTED, GameEventType.DRAFT_PICK);
    private static final Set<String> DRAFT_OVER = Set.of(
            GameEventType.DRAFT_ENDED,
            GameEventType.GAME_STARTED,
            GameEventType.ROUND_STARTED,
            GameEventType.GAME_ENDED);

    static List<GameEventEntity> withoutUnfinishedDraft(List<GameEventEntity> events) {
        long lastDraftOver = events.stream()
                .filter(event -> DRAFT_OVER.contains(event.getArchetype()))
                .mapToLong(GameEventEntity::getSeq)
                .max()
                .orElse(-1);
        return events.stream()
                .filter(event -> event.getSeq() < lastDraftOver || !DRAFT_PROGRESS.contains(event.getArchetype()))
                .toList();
    }

    static List<GameEventEntity> becamePublicSince(List<GameEventEntity> events, long sinceEpochMillis) {
        List<GameEventEntity> earlier = events.stream()
                .filter(event -> event.getTimestampEpochMillis() <= sinceEpochMillis)
                .toList();
        Set<Long> alreadyPublic = new HashSet<>();
        withoutUnfinishedDraft(earlier).forEach(event -> alreadyPublic.add(event.getSeq()));
        return withoutUnfinishedDraft(events).stream()
                .filter(event -> !alreadyPublic.contains(event.getSeq()))
                .toList();
    }

    static boolean touchesDraft(List<GameEventEntity> events) {
        return events.stream()
                .map(GameEventEntity::getArchetype)
                .anyMatch(archetype -> DRAFT_PROGRESS.contains(archetype) || DRAFT_OVER.contains(archetype));
    }
}
