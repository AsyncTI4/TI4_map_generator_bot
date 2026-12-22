package ti4.spring.service.statistics.matchmaking.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.service.statistics.matchmaking.MatchmakingRatingEventService;
import ti4.testUtils.BaseTi4Test;

class MatchmakerServiceTest extends BaseTi4Test {

    private final List<QueuedParty> parties = new ArrayList<>();
    private long nextPartyId = 1;

    private MatchmakingQueueStore queueStore;
    private MatchmakerService matchmakerService;
    private MockedStatic<MatchmakingRatingEventService> ratingService;
    private MockedStatic<MatchmakingNotifier> notifier;

    @BeforeEach
    void setup() {
        queueStore = mock(MatchmakingQueueStore.class);
        when(queueStore.loadQueuedParties()).thenReturn(parties);
        matchmakerService = new MatchmakerService(queueStore, new PendingMatchPosts());

        MatchmakingRatingEventService ratingServiceMock = mock(MatchmakingRatingEventService.class);
        when(ratingServiceMock.getPlayerRatings(any())).thenReturn(Map.of());
        ratingService = Mockito.mockStatic(MatchmakingRatingEventService.class);
        ratingService.when(MatchmakingRatingEventService::get).thenReturn(ratingServiceMock);

        notifier = Mockito.mockStatic(MatchmakingNotifier.class);
    }

    @AfterEach
    void closeStaticMocks() {
        notifier.close();
        ratingService.close();
    }

    @Test
    void recruitmentSearchOnlySeatsLocalPlayersQueuedInTheSameLanguage() {
        Guild guild = mock(Guild.class);
        when(guild.getId()).thenReturn("999");
        when(guild.getMemberById("ru")).thenReturn(mock(Member.class));
        when(guild.getMemberById("en")).thenReturn(mock(Member.class));
        addSoloParty("ru", Duration.ofMinutes(5));
        parties.getLast().party().setPool(MatchmakingPool.RU);
        long bilingual = addSoloParty("both", Duration.ofMinutes(4));
        parties.getLast().party().setPool(MatchmakingPool.RU);
        parties.getLast().party().setAcceptedPools(List.of(MatchmakingPool.EN, MatchmakingPool.RU));
        when(guild.getMemberById("both")).thenReturn(mock(Member.class));
        addSoloParty("gone", Duration.ofMinutes(4));
        long eligible = addSoloParty("en", Duration.ofMinutes(3));

        var criteria = new PlayerSearchCriteria(
                List.of("3"),
                List.of("10"),
                List.of(MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION),
                List.of(MatchmakingOptions.SLOWER_PACE_OPTION),
                List.of(),
                false,
                List.of());
        var search = new PlayerSearchService(queueStore, new PendingMatchPosts());
        assertThat(search.searchAndAdd(criteria, List.of(), Set.of(), Duration.ZERO, guild, MatchmakingPool.EN))
                .containsExactly("both", "en");
        verify(queueStore).deleteParties(List.of(bilingual, eligible));
    }

    @Test
    void queueRejectsDisjointLanguagesAndSavesTheCommonChoice() {
        long id = addSoloParty("p1", Duration.ZERO);
        var party = parties.getFirst();
        party.party().setQueued(false);
        when(queueStore.findMember("p1")).thenReturn(Optional.of(party.members().getFirst()));
        when(queueStore.findParty(id)).thenReturn(Optional.of(party.party()));
        var ids = List.of("p1", "p2");
        when(queueStore.partyMemberIds("p1")).thenReturn(ids);
        var leader = settings();
        var other = settings();
        leader.setMatchmakingLanguages(List.of("ru"));
        other.setMatchmakingLanguages(List.of("en"));
        try (var users = Mockito.mockStatic(UserSettingsManager.class);
                var pools = availablePools(MatchmakingPool.EN, MatchmakingPool.RU)) {
            users.when(() -> UserSettingsManager.getAll(ids)).thenReturn(Map.of("p1", leader, "p2", other));
            assertThat(matchmakerService.queue("p1", false, MatchmakingPool.EN)).isPresent();
            verify(queueStore, never()).markQueued(party.party(), "p1", false);
            leader.setMatchmakingLanguages(List.of("ru", "en"));
            assertThat(matchmakerService.queue("p1", false, MatchmakingPool.EN)).isEmpty();
            verify(queueStore).markQueued(party.party(), "p1", false);
            assertThat(matchmakerService.queuedLanguages("p1")).containsExactly(MatchmakingPool.EN);
        }
    }

    @Test
    void englishControlsCannotRemoveOrTransferARussianParty() {
        long id = addSoloParty("p1", Duration.ofMinutes(1));
        var party = parties.getFirst();
        party.party().setPool(MatchmakingPool.RU);
        when(queueStore.findMember("p1")).thenReturn(Optional.of(party.members().getFirst()));
        when(queueStore.findParty(id)).thenReturn(Optional.of(party.party()));

        try (var pools = availablePools(MatchmakingPool.EN, MatchmakingPool.RU)) {
            assertThat(matchmakerService.inOtherPool("p1", MatchmakingPool.EN)).isTrue();
            assertThat(matchmakerService.leaveQueue("p1", MatchmakingPool.EN)).isFalse();
            assertThat(matchmakerService.queue("p1", false, MatchmakingPool.EN)).isPresent();
        }
        assertThat(party.party().getPool()).isEqualTo(MatchmakingPool.RU);
        verify(queueStore, never()).deleteParties(any());
    }

    // Joining or launching any game, tournaments included, must not leave the player queued for another one.
    @Test
    void joiningAGameRemovesAPartyQueuedInTheOtherLanguage() {
        long id = addRussianParty("p1");

        try (var pools = availablePools(MatchmakingPool.EN, MatchmakingPool.RU)) {
            assertThat(matchmakerService.leaveQueue("p1")).isTrue();
        }

        verify(queueStore).deleteParties(List.of(id));
    }

    @Test
    void aRussianPartyCanLeaveFromEnglishOnceTheRussianSectionIsUnavailable() {
        long id = addRussianParty("p1");
        parties.getFirst().party().setQueued(false);

        try (var pools = availablePools(MatchmakingPool.EN)) {
            assertThat(matchmakerService.inOtherPool("p1", MatchmakingPool.EN)).isFalse();
            assertThat(matchmakerService.leaveQueue("p1", MatchmakingPool.EN)).isTrue();
        }

        verify(queueStore).deleteParties(List.of(id));
    }

    @Test
    void aRussianOnlyGroupCanQueueInEnglishOnceTheRussianSectionIsUnavailable() {
        addRussianParty("p1");
        var party = parties.getFirst().party();
        party.setQueued(false);
        when(queueStore.partyMemberIds("p1")).thenReturn(List.of("p1"));
        var russianOnly = settings();
        russianOnly.setMatchmakingLanguages(List.of("ru"));

        try (var users = Mockito.mockStatic(UserSettingsManager.class);
                var pools = availablePools(MatchmakingPool.EN)) {
            users.when(() -> UserSettingsManager.getAll(List.of("p1"))).thenReturn(Map.of("p1", russianOnly));
            assertThat(matchmakerService.queue("p1", false, MatchmakingPool.EN)).isEmpty();
        }

        verify(queueStore).markQueued(party, "p1", false);
        assertThat(party.getPool()).isEqualTo(MatchmakingPool.EN);
        assertThat(party.acceptedPools()).containsExactly(MatchmakingPool.EN);
    }

    private long addRussianParty(String userId) {
        long id = addSoloParty(userId, Duration.ofMinutes(1));
        QueuedParty party = parties.getLast();
        party.party().setPool(MatchmakingPool.RU);
        when(queueStore.findMember(userId))
                .thenReturn(Optional.of(party.members().getFirst()));
        when(queueStore.findParty(id)).thenReturn(Optional.of(party.party()));
        return id;
    }

    private static MockedStatic<MatchmakingPool> availablePools(MatchmakingPool... available) {
        MockedStatic<MatchmakingPool> pools = Mockito.mockStatic(MatchmakingPool.class, Mockito.CALLS_REAL_METHODS);
        pools.when(MatchmakingPool::available).thenReturn(List.of(available));
        return pools;
    }

    @Test
    void processQueueDeletesExpiredPartiesThenNotifies() {
        long partyId = addSoloParty("p1", Duration.ofHours(9));

        matchmakerService.processQueue();

        verify(queueStore).deleteParties(List.of(partyId));
        ArgumentCaptor<List<QueuedParty>> expiredCaptor = ArgumentCaptor.captor();
        notifier.verify(() -> MatchmakingNotifier.notifyExpired(expiredCaptor.capture()));
        assertThat(expiredCaptor.getValue())
                .extracting(queuedParty -> queuedParty.party().getId())
                .containsExactly(partyId);
        assertThat(capturePostedMatches().games()).isEmpty();
    }

    // Matched parties used to be deleted before the post was attempted, so a missing forum, a Discord error or the
    // bot stopping mid-post silently dropped every player in the match. They now leave the queue only once the
    // forum post exists.
    @Test
    void matchedPartiesStayQueuedUntilThePostSucceeds() {
        long firstPartyId = addSoloParty("p1", Duration.ZERO);
        long secondPartyId = addSoloParty("p2", Duration.ZERO);
        long thirdPartyId = addSoloParty("p3", Duration.ZERO);

        matchmakerService.processQueue();

        verify(queueStore, never()).deleteParties(any());
        PostedMatches posted = capturePostedMatches();
        assertThat(posted.games()).hasSize(1);
        notifier.verify(() -> MatchmakingNotifier.notifyExpired(any()), never());

        posted.outcome().posted(posted.games().getFirst());

        ArgumentCaptor<List<Long>> deletedPartyIdsCaptor = ArgumentCaptor.captor();
        verify(queueStore).deleteParties(deletedPartyIdsCaptor.capture());
        assertThat(deletedPartyIdsCaptor.getValue())
                .containsExactlyInAnyOrder(firstPartyId, secondPartyId, thirdPartyId);
    }

    // While the post is in flight the parties are still in the database, so they must not be matched a second time
    // by the next queue run (or picked up by a standing player search).
    @Test
    void partiesWithAPostInFlightAreNotMatchedAgain() {
        addSoloParty("p1", Duration.ZERO);
        addSoloParty("p2", Duration.ZERO);
        addSoloParty("p3", Duration.ZERO);

        matchmakerService.processQueue();
        matchmakerService.processQueue();

        List<PostedMatches> runs = capturePostedMatchesPerRun(2);
        assertThat(runs.get(0).games()).hasSize(1);
        assertThat(runs.get(1).games()).isEmpty();
    }

    @Test
    void aFailedPostKeepsThePartiesQueuedForTheNextRun() {
        addSoloParty("p1", Duration.ZERO);
        addSoloParty("p2", Duration.ZERO);
        addSoloParty("p3", Duration.ZERO);

        matchmakerService.processQueue();
        PostedMatches firstRun = capturePostedMatches();
        firstRun.outcome().notPosted(firstRun.games().getFirst());
        matchmakerService.processQueue();

        verify(queueStore, never()).deleteParties(any());
        List<PostedMatches> runs = capturePostedMatchesPerRun(2);
        assertThat(runs.get(1).games()).hasSize(1);
    }

    @Test
    void aMemberWhoLeftTheServerOnlyRemovesTheirOwnParty() {
        long departedPartyId = addSoloParty("p1", Duration.ZERO);
        addSoloParty("p2", Duration.ZERO);
        addSoloParty("p3", Duration.ZERO);

        matchmakerService.processQueue();
        PostedMatches firstRun = capturePostedMatches();
        firstRun.outcome().membersLeftGuild(firstRun.games().getFirst(), List.of(departedPartyId));

        verify(queueStore).deleteParties(List.of(departedPartyId));
        // The deleted party is gone from the real store; drop it from the fake one so the next run sees the rest.
        parties.removeIf(party -> party.party().getId() == departedPartyId);
        addSoloParty("p4", Duration.ZERO);
        matchmakerService.processQueue();

        List<PostedMatches> runs = capturePostedMatchesPerRun(2);
        assertThat(runs.get(1).games())
                .singleElement()
                .satisfies(game -> assertThat(game.members())
                        .extracting(MatchmakingQueueMember::getUserId)
                        .containsExactlyInAnyOrder("p2", "p3", "p4"));
    }

    // Groups used to be refused with "You cannot queue for TIGL as a group".
    @Test
    void aFormedGroupCanQueueForTigl() {
        MatchmakingQueueMember member = new MatchmakingQueueMember();
        member.setUserId("p1");
        member.setPartyId(7L);
        MatchmakingQueueParty group = new MatchmakingQueueParty();
        group.setId(7L);
        when(queueStore.findMember("p1")).thenReturn(Optional.of(member));
        when(queueStore.findParty(7L)).thenReturn(Optional.of(group));
        when(queueStore.partyMemberIds("p1")).thenReturn(List.of("p1", "p2"));

        Optional<String> error = matchmakerService.queue("p1", true);

        assertThat(error).isEmpty();
        verify(queueStore).markQueued(group, "p1", true);
    }

    private record PostedMatches(List<MatchedGame> games, MatchmakingNotifier.MatchPostOutcome outcome) {}

    private PostedMatches capturePostedMatches() {
        return capturePostedMatchesPerRun(1).getFirst();
    }

    private List<PostedMatches> capturePostedMatchesPerRun(int runs) {
        ArgumentCaptor<List<MatchedGame>> gamesCaptor = ArgumentCaptor.captor();
        ArgumentCaptor<MatchmakingNotifier.MatchPostOutcome> outcomeCaptor = ArgumentCaptor.captor();
        notifier.verify(
                () -> MatchmakingNotifier.postMatchedGames(gamesCaptor.capture(), outcomeCaptor.capture()),
                Mockito.times(runs));
        List<PostedMatches> posted = new ArrayList<>();
        for (int run = 0; run < runs; run++) {
            posted.add(new PostedMatches(
                    gamesCaptor.getAllValues().get(run),
                    outcomeCaptor.getAllValues().get(run)));
        }
        return posted;
    }

    private long addSoloParty(String userId, Duration queueWait) {
        long partyId = nextPartyId;
        nextPartyId++;
        MatchmakingQueueMember member = new MatchmakingQueueMember();
        member.setUserId(userId);
        member.setPartyId(partyId);
        MatchmakingQueueParty party = new MatchmakingQueueParty();
        party.setId(partyId);
        party.setQueued(true);
        party.setQueuedAt(Instant.now().minus(queueWait));
        party.setLeaderId(userId);
        parties.add(new QueuedParty(party, List.of(member), settings()));
        return partyId;
    }

    private static UserSettings settings() {
        UserSettings settings = new UserSettings();
        settings.setMatchmakingPlayerCounts(List.of("3"));
        settings.setMatchmakingVictoryPointGoals(List.of("10"));
        settings.setMatchmakingExpansions(List.of(MatchmakingOptions.POK_AND_TE_EXPANSION_OPTION));
        settings.setMatchmakingPaces(List.of(MatchmakingOptions.SLOWER_PACE_OPTION));
        settings.setMatchmakingRestrictions(List.of());
        settings.setMatchmakingMaxQueueTime("8 hours");
        return settings;
    }
}
