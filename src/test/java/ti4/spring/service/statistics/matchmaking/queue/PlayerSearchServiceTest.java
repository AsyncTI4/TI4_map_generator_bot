package ti4.spring.service.statistics.matchmaking.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions;
import ti4.settings.users.UserSettings;
import ti4.spring.service.statistics.matchmaking.MatchmakingRatingEventService;
import ti4.testUtils.BaseTi4Test;

class PlayerSearchServiceTest extends BaseTi4Test {

    private static final String EXPANSION = MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION;
    private static final String PACE = MatchmakingOptions.SLOWER_PACE_OPTION;

    private final List<QueuedParty> queued = new ArrayList<>();
    private final MatchmakingQueueStore store = mock(MatchmakingQueueStore.class);
    private final PlayerSearchService service = new PlayerSearchService(store, new PendingMatchPosts());
    private MockedStatic<MatchmakingRatingEventService> ratingService;

    @BeforeEach
    void setup() {
        MatchmakingRatingEventService ratings = mock(MatchmakingRatingEventService.class);
        when(ratings.getPlayerRatings(any())).thenReturn(Map.of());
        ratingService = Mockito.mockStatic(MatchmakingRatingEventService.class);
        ratingService.when(MatchmakingRatingEventService::get).thenReturn(ratings);
        when(store.loadQueuedParties()).thenReturn(queued);
    }

    @AfterEach
    void closeRatingService() {
        ratingService.close();
    }

    // With nobody left to compare against, only the thread itself can say it isn't a TIGL game.
    @Test
    void tiglPlayerIsNotAddedToACasualThreadWithNoMatchedPlayers() {
        queue("tiglPlayer", true, List.of("10"));

        assertThat(search(casual("10"), List.of(), Set.of()).addedUserIds()).isEmpty();
        assertThat(search(casual("10"), List.of("friend"), Set.of("friend")).addedUserIds())
                .isEmpty();
    }

    @Test
    void casualPlayerIsNotAddedToATiglThread() {
        queue("casualPlayer", false, List.of("10"));
        PlayerSearchCriteria tigl = new PlayerSearchCriteria(
                List.of("6"), List.of("10"), List.of(EXPANSION), List.of(PACE), List.of(), true, List.of("Unranked"));

        assertThat(search(tigl, List.of(), Set.of()).addedUserIds()).isEmpty();
    }

    // Each fits the thread alone, but the first one settles it on 10 VP, which the second doesn't accept.
    @Test
    void addedPlayersMustStillShareASetup() {
        queue("tenOnly", false, List.of("10"));
        queue("fourteenOnly", false, List.of("14"));
        queue("either", false, List.of("10", "14"));

        PlayerSearchResult result = search(casual("10", "14"), List.of("host"), Set.of());

        assertThat(result.addedUserIds()).containsExactly("tenOnly", "either");
        assertThat(result.narrowedCriteria().victoryPointGoals()).containsExactly("10");
        verify(store).deleteParties(List.of(1L, 3L));
    }

    private PlayerSearchResult search(PlayerSearchCriteria criteria, List<String> roster, Set<String> exempt) {
        return service.searchAndAdd(criteria, roster, exempt, Duration.ZERO);
    }

    private static PlayerSearchCriteria casual(String... victoryPoints) {
        return new PlayerSearchCriteria(
                List.of("6"), List.of(victoryPoints), List.of(EXPANSION), List.of(PACE), List.of(), false, List.of());
    }

    private void queue(String userId, boolean tigl, List<String> victoryPoints) {
        long partyId = queued.size() + 1L;
        MatchmakingQueueMember member = new MatchmakingQueueMember();
        member.setUserId(userId);
        member.setPartyId(partyId);
        MatchmakingQueueParty party = new MatchmakingQueueParty();
        party.setId(partyId);
        party.setQueued(true);
        party.setTigl(tigl);
        party.setQueuedAt(Instant.now().minusSeconds(60 - partyId));
        party.setLeaderId(userId);
        UserSettings settings = new UserSettings();
        settings.setMatchmakingPlayerCounts(List.of("6"));
        settings.setMatchmakingVictoryPointGoals(victoryPoints);
        settings.setMatchmakingExpansions(List.of(EXPANSION));
        settings.setMatchmakingPaces(List.of(PACE));
        settings.setMatchmakingRestrictions(List.of());
        settings.setMatchmakingTiglRanks(tigl ? List.of("Unranked") : List.of());
        queued.add(new QueuedParty(party, List.of(member), settings));
    }
}
