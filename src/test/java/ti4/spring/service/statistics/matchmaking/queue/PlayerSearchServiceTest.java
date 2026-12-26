package ti4.spring.service.statistics.matchmaking.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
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

    private static final PlayerSearchCriteria CASUAL = new PlayerSearchCriteria(
            List.of("6"), List.of("10"), List.of(EXPANSION), List.of(PACE), List.of(), false, List.of());

    private final List<QueuedParty> queued = new ArrayList<>();
    private final MatchmakingQueueStore store = mock(MatchmakingQueueStore.class);
    private final PlayerSearchService service = new PlayerSearchService(store, new PendingMatchPosts());
    private final Guild guild = mock(Guild.class);
    private MockedStatic<MatchmakingRatingEventService> ratingService;

    @BeforeEach
    void setup() {
        MatchmakingRatingEventService ratings = mock(MatchmakingRatingEventService.class);
        when(ratings.getPlayerRatings(any())).thenReturn(Map.of());
        ratingService = Mockito.mockStatic(MatchmakingRatingEventService.class);
        ratingService.when(MatchmakingRatingEventService::get).thenReturn(ratings);
        when(store.loadQueuedParties()).thenReturn(queued);
        Member member = mock(Member.class);
        when(guild.getMemberById(anyString())).thenReturn(member);
    }

    @AfterEach
    void closeRatingService() {
        ratingService.close();
    }

    @Test
    void casualPlayerIsAddedToACasualThread() {
        queue("casualPlayer", false);

        assertThat(search(CASUAL, List.of(), Set.of())).containsExactly("casualPlayer");
    }

    // With nobody left to compare against, only the thread itself can say it isn't a TIGL game.
    @Test
    void tiglPlayerIsNotAddedToACasualThreadWithNoMatchedPlayers() {
        queue("tiglPlayer", true);

        assertThat(search(CASUAL, List.of(), Set.of())).isEmpty();
        assertThat(search(CASUAL, List.of("friend"), Set.of("friend"))).isEmpty();
    }

    @Test
    void casualPlayerIsNotAddedToATiglThread() {
        queue("casualPlayer", false);
        PlayerSearchCriteria tigl = new PlayerSearchCriteria(
                List.of("6"), List.of("10"), List.of(EXPANSION), List.of(PACE), List.of(), true, List.of("Unranked"));

        assertThat(search(tigl, List.of(), Set.of())).isEmpty();
    }

    @Test
    void playerWhoOnlyAcceptsRussianIsNotAddedToAnEnglishThread() {
        queue("russianPlayer", false);
        queued.getLast().party().setAcceptedPools(List.of(MatchmakingPool.RU));
        queue("bilingualPlayer", false);
        queued.getLast().party().setAcceptedPools(List.of(MatchmakingPool.EN, MatchmakingPool.RU));

        assertThat(search(CASUAL, List.of(), Set.of())).containsExactly("bilingualPlayer");
    }

    private List<String> search(PlayerSearchCriteria criteria, List<String> roster, Set<String> exempt) {
        return service.searchAndAdd(criteria, roster, exempt, Duration.ZERO, guild, MatchmakingPool.EN);
    }

    private void queue(String userId, boolean tigl) {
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
        settings.setMatchmakingVictoryPointGoals(List.of("10"));
        settings.setMatchmakingExpansions(List.of(EXPANSION));
        settings.setMatchmakingPaces(List.of(PACE));
        settings.setMatchmakingRestrictions(List.of());
        settings.setMatchmakingTiglRanks(tigl ? List.of("Unranked") : List.of());
        queued.add(new QueuedParty(party, List.of(member), settings));
    }
}
