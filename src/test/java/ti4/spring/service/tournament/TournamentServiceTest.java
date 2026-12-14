package ti4.spring.service.tournament;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.spring.service.tournament.TournamentService.JoinOutcome;
import ti4.spring.service.tournament.TournamentService.LeaveResult;

class TournamentServiceTest {

    private static final long ID = 1;

    private final List<TournamentEntry> stored = new ArrayList<>();
    private final Tournament tournament = new Tournament();
    private TournamentService service;
    private long nextEntryId = 1;
    private Instant clock = Instant.parse("2026-11-13T00:00:00Z");

    @BeforeEach
    void setup() {
        tournament.setId(ID);
        tournament.setTargetSize(2);
        TournamentRepository tournaments = mock(TournamentRepository.class);
        when(tournaments.lockById(ID)).thenReturn(Optional.of(tournament));
        when(tournaments.save(any())).thenAnswer(call -> call.getArgument(0));

        // In-memory entry table; joinedAt is advanced so ordering is stable.
        TournamentEntryRepository entries = mock(TournamentEntryRepository.class);
        when(entries.findAllByTournamentIdOrderByJoinedAtAscIdAsc(anyLong())).thenAnswer(call -> List.copyOf(stored));
        when(entries.findByTournamentIdAndUserId(anyLong(), anyString()))
                .thenAnswer(call -> stored.stream()
                        .filter(entry -> entry.getUserId().equals(call.getArgument(1)))
                        .findFirst());
        when(entries.save(any())).thenAnswer(call -> {
            TournamentEntry entry = call.getArgument(0);
            if (entry.getId() == 0) {
                entry.setId(nextEntryId++);
                entry.setJoinedAt(clock = clock.plusSeconds(1));
                stored.add(entry);
            }
            return entry;
        });
        doAnswer(call -> stored.remove(call.<TournamentEntry>getArgument(0)))
                .when(entries)
                .delete(any());

        service = new TournamentService(
                tournaments,
                entries,
                mock(TournamentSignupPostRepository.class),
                mock(TournamentGameMasterRepository.class));
    }

    @Test
    void joinsPastTheTargetGoToTheWaitlistAndClosedPoolsRefuse() {
        assertThat(service.join(ID, "a").outcome()).isEqualTo(JoinOutcome.JOINED);
        assertThat(service.join(ID, "b").outcome()).isEqualTo(JoinOutcome.JOINED);
        var third = service.join(ID, "c");
        assertThat(third.outcome()).isEqualTo(JoinOutcome.WAITLISTED);
        assertThat(third.waitlistPosition()).isEqualTo(1);
        assertThat(service.join(ID, "a").outcome()).isEqualTo(JoinOutcome.ALREADY_JOINED);

        tournament.setStatus(TournamentStatus.CLOSED);
        assertThat(service.join(ID, "d").outcome()).isEqualTo(JoinOutcome.CLOSED);
    }

    @Test
    void leavingPromotesFirstWaitlistedIntoTheSameGroup() {
        service.join(ID, "a");
        service.join(ID, "b");
        service.join(ID, "c");
        stored.getFirst().setGroupNumber(3);

        LeaveResult result = service.leave(ID, "a");

        assertThat(result.removed()).isTrue();
        assertThat(result.promotedUserId()).isEqualTo("c");
        assertThat(entry("c").isWaitlisted()).isFalse();
        assertThat(entry("c").getGroupNumber()).isEqualTo(3);
    }

    @Test
    void leavingIsRefusedOnceGamesAreBeingCreated() {
        service.join(ID, "a");
        tournament.setStatus(TournamentStatus.CREATING);

        assertThat(service.leave(ID, "a").refusal()).isNotNull();
        assertThat(stored).hasSize(1);
    }

    @Test
    void aPartialRunStaysCreatingAndArchiveIsNeverUndone() {
        seat("a", 1, "pbd1");
        seat("b", 2, null);
        tournament.setStatus(TournamentStatus.GROUPED);

        assertThat(service.beginCreating(ID)).isTrue();
        assertThat(service.finishCreating(ID).orElseThrow().getStatus()).isEqualTo(TournamentStatus.CREATING);
        // A stopped run can be continued.
        assertThat(service.beginCreating(ID)).isTrue();

        tournament.setStatus(TournamentStatus.ARCHIVED);
        assertThat(service.finishCreating(ID).orElseThrow().getStatus()).isEqualTo(TournamentStatus.ARCHIVED);
        assertThat(service.beginCreating(ID)).isFalse();
    }

    @Test
    void afterAPartialRunOnlyPlayersWithoutAGameCanBeSwappedOrReplaced() {
        seat("a", 1, "pbd1");
        seat("b", 2, null);
        seat("c", 2, null);
        tournament.setStatus(TournamentStatus.CREATING);

        assertThat(service.swap(ID, "a", "b", () -> false)).isPresent();
        assertThat(service.swap(ID, "b", "c", () -> true)).isPresent();
        assertThat(service.swap(ID, "b", "c", () -> false)).isEmpty();
        assertThat(service.saveGroups(ID, Map.of(), 1)).isPresent();

        // Replacing needs someone on the waitlist; bulk add puts newcomers there while games exist.
        assertThat(service.removeByAdmin(ID, "b", () -> false).refusal()).isNotNull();
        var added = service.bulkAdd(ID, List.of("d"), false, () -> false);
        assertThat(added.waitlisted()).containsExactly("d");
        LeaveResult removed = service.removeByAdmin(ID, "b", () -> false);
        assertThat(removed.promotedUserId()).isEqualTo("d");
        assertThat(entry("d").getGroupNumber()).isEqualTo(2);
        assertThat(service.removeByAdmin(ID, "a", () -> false).refusal()).contains("pbd1");
    }

    @Test
    void withdrawingDoesNotPromotePastTheTargetSize() {
        tournament.setTargetSize(1);
        service.bulkAdd(ID, List.of("a", "b"), true, () -> false);
        service.join(ID, "c");

        assertThat(service.leave(ID, "a").promotedUserId()).isNull();
        assertThat(entry("c").isWaitlisted()).isTrue();
    }

    @Test
    void fillToTargetMovesWaitlistedPlayersUpToTheRaisedTarget() {
        for (String userId : List.of("a", "b", "c", "d", "e")) service.join(ID, userId);
        tournament.setStatus(TournamentStatus.GROUPED);
        tournament.setTargetSize(4);

        assertThat(service.fillToTarget(ID)).containsExactly("c", "d");
        assertThat(entry("e").isWaitlisted()).isTrue();
        // New seats have no group yet, so the approved groups have to be drawn again.
        assertThat(tournament.getStatus()).isEqualTo(TournamentStatus.CLOSED);
        assertThat(service.fillToTarget(ID)).isEmpty();
    }

    @Test
    void bulkAddStopsAtTheTargetUnlessTickedPastIt() {
        service.join(ID, "a");
        var result = service.bulkAdd(ID, List.of("b", "c"), false, () -> false);

        assertThat(result.added()).containsExactly("b");
        assertThat(result.pastTarget()).containsExactly("c");
        assertThat(entry("c").isWaitlisted()).isTrue();
        // At the target, Promote refuses; ticking past the target seats a waitlisted player.
        assertThat(service.promoteNext(ID)).isEmpty();
        assertThat(service.bulkAdd(ID, List.of("c"), true, () -> false).promoted())
                .containsExactly("c");
        assertThat(service.activeEntries(ID)).hasSize(3);
    }

    @Test
    void aLateGroupSeatsTheLongestWaitingReservePlayersOnceEnoughAreWaiting() {
        tournament.setGroupSize(2);
        seat("a", 1, "pbd1");
        seat("b", 1, "pbd1");
        tournament.setStatus(TournamentStatus.CREATED);
        // With every game created, bulk add still fills the reserve list.
        assertThat(service.bulkAdd(ID, List.of("c"), false, () -> false).waitlisted())
                .containsExactly("c");
        assertThat(service.formLateGroup(ID, () -> false).refusal()).contains("1 are waiting");
        service.bulkAdd(ID, List.of("d", "e"), false, () -> false);
        assertThat(service.formLateGroup(ID, () -> true).refusal()).isNotNull();

        var late = service.formLateGroup(ID, () -> false);

        assertThat(late.refusal()).isNull();
        assertThat(late.group()).isEqualTo(2);
        assertThat(late.userIds()).containsExactly("c", "d");
        assertThat(entry("e").isWaitlisted()).isTrue();
        assertThat(tournament.getStatus()).isEqualTo(TournamentStatus.CREATING);
        assertThat(tournament.getTargetSize()).isEqualTo(4);
    }

    @Test
    void lateGroupsNeedTheFirstGamesToExist() {
        tournament.setGroupSize(1);
        service.join(ID, "a");
        tournament.setStatus(TournamentStatus.GROUPED);

        assertThat(service.formLateGroup(ID, () -> false).refusal()).isNotNull();
    }

    @Test
    void anExistingGameGetsTheNextGroupAndPullsItsPlayersIn() {
        seat("a", 1, "pbd1");
        seat("b", 2, null);
        service.bulkAdd(ID, List.of("r"), true, () -> false);
        entry("r").setWaitlisted(true);
        tournament.setStatus(TournamentStatus.CREATING);

        // Someone already in a game can't be counted twice.
        var busy = service.attachGame(ID, "pbd9", List.of("a", "n"), null, () -> false);
        assertThat(busy.conflicts()).containsExactly("a");
        assertThat(service.attachGame(ID, "pbd9", List.of("n"), null, () -> true)
                        .refusal())
                .isNotNull();

        var result = service.attachGame(ID, "pbd9", List.of("b", "r", "n"), null, () -> false);

        assertThat(result.refusal()).isNull();
        assertThat(result.group()).isEqualTo(3);
        assertThat(result.added()).containsExactly("n");
        assertThat(result.fromReserve()).containsExactly("r");
        assertThat(result.fromGroups()).containsEntry(2, List.of("b"));
        assertThat(entry("n").getGameName()).isEqualTo("pbd9");
        // Group 2 emptied out, so every remaining group has a game.
        assertThat(tournament.getStatus()).isEqualTo(TournamentStatus.CREATED);
        assertThat(tournament.getTargetSize()).isEqualTo(4);
        assertThat(service.attachGame(ID, "PBD9", List.of("x"), null, () -> false)
                        .refusal())
                .contains("already group 3");
    }

    @Test
    void aGameNamedAfterAWaitingGroupFillsThatGroup() {
        seat("a", 1, "hst01");
        seat("b", 2, null);
        seat("c", 2, null);
        tournament.setStatus(TournamentStatus.CREATING);

        var missing = service.attachGame(ID, "hst02", List.of("b"), 2, () -> false);
        assertThat(missing.conflicts()).containsExactly("c");

        var result = service.attachGame(ID, "hst02", List.of("b", "c"), 2, () -> false);

        assertThat(result.group()).isEqualTo(2);
        assertThat(result.fromGroups()).isEmpty();
        assertThat(entry("c").getGameName()).isEqualTo("hst02");
        assertThat(tournament.getStatus()).isEqualTo(TournamentStatus.CREATED);
        // A name pointing at a group that already has a game falls back to the next number.
        assertThat(service.attachGame(ID, "hst01x", List.of("d"), 1, () -> false)
                        .group())
                .isEqualTo(3);
    }

    private void seat(String userId, int group, String gameName) {
        TournamentEntry entry = new TournamentEntry(ID, userId, clock, false, false);
        entry.setGroupNumber(group);
        entry.setGameName(gameName);
        stored.add(entry);
        entry.setId(nextEntryId++);
    }

    private TournamentEntry entry(String userId) {
        return stored.stream()
                .filter(entry -> entry.getUserId().equals(userId))
                .findFirst()
                .orElseThrow();
    }
}
