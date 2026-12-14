package ti4.spring.service.gamemessage;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.message.GameMessage;
import ti4.message.GameMessageType;

class GameMessageServiceStalenessTest {

    private static final long STALE_BEFORE = 1_000L;

    @Test
    void recentMessageStillWaitingOnReactionsIsKept() {
        assertThat(GameMessageService.isStale(message(5_000L, "sol"), 3, STALE_BEFORE))
                .isFalse();
    }

    @Test
    void messageEveryPlayerReactedToIsStale() {
        assertThat(GameMessageService.isStale(message(5_000L, "sol", "argent", "xxcha"), 3, STALE_BEFORE))
                .isTrue();
    }

    @Test
    void messageOlderThanTheCutoffIsStaleEvenWithoutReactions() {
        assertThat(GameMessageService.isStale(message(STALE_BEFORE), 3, STALE_BEFORE))
                .isTrue();
    }

    @Test
    void gameWithNoRealPlayersNeverCountsAsFullyReacted() {
        assertThat(GameMessageService.isStale(message(5_000L), 0, STALE_BEFORE)).isFalse();
    }

    // Spend summaries and edited-prompt markers are written for a large share of all messages,
    // so they use the shorter cutoff; every other type keeps the long one.
    @Test
    void shortLivedTypesUseTheShorterCutoff() {
        long shortLivedStaleBefore = 4_000L;
        GameMessage spendSummary = message(GameMessageType.SPEND_SUMMARY, 3_000L);
        GameMessage editedPrompt = message(GameMessageType.EDITED_PROMPT, 3_000L);
        GameMessage actionCard = message(GameMessageType.ACTION_CARD, 3_000L);

        assertThat(GameMessageService.isStale(spendSummary, 3, STALE_BEFORE, shortLivedStaleBefore))
                .isTrue();
        assertThat(GameMessageService.isStale(editedPrompt, 3, STALE_BEFORE, shortLivedStaleBefore))
                .isTrue();
        assertThat(GameMessageService.isStale(actionCard, 3, STALE_BEFORE, shortLivedStaleBefore))
                .isFalse();
    }

    @Test
    void shortLivedTypeNewerThanTheShorterCutoffIsKept() {
        GameMessage spendSummary = message(GameMessageType.SPEND_SUMMARY, 5_000L);

        assertThat(GameMessageService.isStale(spendSummary, 3, STALE_BEFORE, 4_000L))
                .isFalse();
    }

    private static GameMessage message(long gameSaveTime, String... factions) {
        return message(GameMessageType.ACTION_CARD, gameSaveTime, factions);
    }

    private static GameMessage message(GameMessageType type, long gameSaveTime, String... factions) {
        return new GameMessage("123", type, new LinkedHashSet<>(List.of(factions)), gameSaveTime, null);
    }
}
