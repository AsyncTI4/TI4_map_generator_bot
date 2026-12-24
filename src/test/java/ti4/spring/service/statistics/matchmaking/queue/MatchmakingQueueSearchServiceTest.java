package ti4.spring.service.statistics.matchmaking.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.testUtils.BaseTi4Test;

class MatchmakingQueueSearchServiceTest extends BaseTi4Test {

    private static final String THREAD = "thread";

    private final MatchmakingQueueSearchRepository repository = mock(MatchmakingQueueSearchRepository.class);
    private final MatchmakingQueueSearchService service = new MatchmakingQueueSearchService(repository);
    private final MatchmakingQueueSearch search = new MatchmakingQueueSearch();

    @BeforeEach
    void setup() {
        search.setThreadId(THREAD);
        search.setPlayerCounts("6");
        search.setVictoryPointGoals("10,14");
        search.setExpansions("Base only");
        search.setPaces("Slower");
        when(repository.findByThreadId(THREAD)).thenReturn(Optional.of(search));
    }

    @Test
    void narrowingIsSavedAndDescribed() {
        Optional<String> update = service.narrowSetup(THREAD, criteria("14"));

        assertThat(update).hasValueSatisfying(text -> assertThat(text).contains("**Victory point goal:** 14"));
        assertThat(search.getVictoryPointGoals()).isEqualTo("14");
        verify(repository).save(search);
    }

    @Test
    void nothingIsAnnouncedWhenTheSetupIsUnchanged() {
        assertThat(service.narrowSetup(THREAD, criteria("10", "14"))).isEmpty();
        verify(repository, never()).save(any());
    }

    // The thread may have been queued again with other settings while the search was running.
    @Test
    void aSetupThatNoLongerOverlapsIsLeftAlone() {
        assertThat(service.narrowSetup(THREAD, criteria("12"))).isEmpty();
        assertThat(search.getVictoryPointGoals()).isEqualTo("10,14");
    }

    private static PlayerSearchCriteria criteria(String... victoryPoints) {
        return new PlayerSearchCriteria(
                List.of("6"),
                List.of(victoryPoints),
                List.of("Base only"),
                List.of("Slower"),
                List.of(),
                false,
                List.of());
    }
}
