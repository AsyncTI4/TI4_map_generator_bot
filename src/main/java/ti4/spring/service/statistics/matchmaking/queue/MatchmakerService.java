package ti4.spring.service.statistics.matchmaking.queue;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ti4.discord.interactions.buttons.handlers.matchmaking.MatchmakingOptions;
import ti4.game.persistence.DatabasePersistenceGate;
import ti4.i18n.Msg;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.context.SpringContext;

@Service
@AllArgsConstructor
public class MatchmakerService {

    private final MatchmakingQueueStore queueStore;
    private final PendingMatchPosts pendingMatchPosts;

    public static boolean isQueueingDisabled() {
        return DatabasePersistenceGate.isDisabled();
    }

    public boolean isUserQueued(String userId) {
        if (DatabasePersistenceGate.isDisabled()) return false;
        return queueStore.isUserQueued(userId);
    }

    public boolean isUserInParty(String userId) {
        if (DatabasePersistenceGate.isDisabled()) return false;
        return queueStore.existsForUser(userId);
    }

    public List<String> partyMemberIds(String userId) {
        if (DatabasePersistenceGate.isDisabled()) return List.of(userId);
        return queueStore.partyMemberIds(userId);
    }

    @Transactional
    public Optional<String> formGroup(String creatorId, List<String> memberIds, MatchmakingPool pool) {
        if (DatabasePersistenceGate.isDisabled())
            return Optional.of(Msg.of("setup.queue.disabled").build(pool.language()));

        List<String> allIds = PartyValidator.distinctMembers(creatorId, memberIds);

        List<String> alreadyGrouped =
                allIds.stream().filter(queueStore::existsForUser).toList();
        if (!alreadyGrouped.isEmpty()) {
            return Optional.of(Msg.of("setup.queue.busy")
                    .with(
                            "players",
                            alreadyGrouped.stream().map(id -> "<@" + id + ">").collect(Collectors.joining(", ")))
                    .build(pool.language()));
        }

        Optional<String> hasAvoidListConflict = PartyValidator.hasAvoidListConflicts(allIds);
        if (hasAvoidListConflict.isPresent())
            return pool == MatchmakingPool.RU
                    ? Optional.of(Msg.of("setup.queue.conflict").build(pool.language()))
                    : hasAvoidListConflict;

        Optional<String> gameLimitProblem = PartyValidator.validateGameLimits(allIds);
        if (gameLimitProblem.isPresent())
            return pool == MatchmakingPool.RU
                    ? Optional.of(Msg.of("setup.queue.limit").build(pool.language()))
                    : gameLimitProblem;

        queueStore.createUnqueuedGroup(allIds, pool);
        return Optional.empty();
    }

    @Transactional
    public Optional<String> queue(String queuerId, boolean tigl) {
        return queue(queuerId, tigl, MatchmakingPool.EN);
    }

    public boolean inOtherPool(String userId, MatchmakingPool pool) {
        return !DatabasePersistenceGate.isDisabled()
                && queueStore
                        .findMember(userId)
                        .flatMap(member -> queueStore.findParty(member.getPartyId()))
                        .filter(party -> !party.canLeaveFrom(pool))
                        .isPresent();
    }

    @Transactional
    public Optional<String> queue(String queuerId, boolean tigl, MatchmakingPool pool) {
        if (tigl && pool != MatchmakingPool.EN)
            return Optional.of(Msg.of("setup.queue.noTigl").build(pool.language()));
        if (DatabasePersistenceGate.isDisabled())
            return Optional.of(Msg.of("setup.queue.disabled").build(pool.language()));

        Optional<MatchmakingQueueMember> optionalMember = queueStore.findMember(queuerId);
        if (optionalMember.isPresent()) {
            MatchmakingQueueMember member = optionalMember.get();
            MatchmakingQueueParty party =
                    queueStore.findParty(member.getPartyId()).orElse(null);
            if (party != null) {
                if (party.getPool() != pool)
                    return Optional.of(Msg.of("setup.queue.other").build(pool.language()));
                if (party.isQueued())
                    return Optional.of(Msg.of("setup.queue.queued").build(pool.language()));

                var shared = availableLanguages(queueStore.partyMemberIds(queuerId), pool, tigl);
                if (shared.isEmpty())
                    return Optional.of(Msg.of("setup.queue.noSharedLanguage").build(pool.language()));
                party.setAcceptedPools(shared);
                queueStore.markQueued(party, queuerId, tigl);
                return Optional.empty();
            }
            // This is defensive, in case we have an orphaned member
            queueStore.deleteMember(member);
        }

        // Solo queuer (group queue checks game limits on formation, so need to do so for solo here)
        Optional<String> error = PartyValidator.validateGameLimits(List.of(queuerId));
        if (error.isPresent())
            return pool == MatchmakingPool.RU
                    ? Optional.of(Msg.of("setup.queue.limit").build(pool.language()))
                    : error;

        var shared = availableLanguages(List.of(queuerId), pool, tigl);
        if (shared.isEmpty())
            return Optional.of(Msg.of("setup.queue.noSharedLanguage").build(pool.language()));
        queueStore.createSoloQueuedParty(queuerId, tigl, pool, shared);
        return Optional.empty();
    }

    private static List<MatchmakingPool> availableLanguages(
            List<String> memberIds, MatchmakingPool origin, boolean tigl) {
        var members = UserSettingsManager.getAll(memberIds);
        var preferences = memberIds.stream()
                .map(id -> members.containsKey(id) ? members.get(id).getMatchmakingLanguages() : List.<String>of())
                .toList();
        return MatchmakingPool.shared(preferences, origin, tigl).stream()
                .filter(pool -> pool == MatchmakingPool.EN || pool.guild() != null)
                .toList();
    }

    public List<MatchmakingPool> queuedLanguages(String userId) {
        return queueStore
                .findMember(userId)
                .flatMap(member -> queueStore.findParty(member.getPartyId()))
                .map(MatchmakingQueueParty::acceptedPools)
                .orElse(List.of());
    }

    @Transactional
    public boolean leaveQueue(String userId) {
        return leaveQueue(userId, MatchmakingPool.EN);
    }

    @Transactional
    public boolean leaveQueue(String userId, MatchmakingPool pool) {
        if (DatabasePersistenceGate.isDisabled()) return false;

        Optional<MatchmakingQueueMember> memberOpt = queueStore.findMember(userId);
        if (memberOpt.isEmpty()) return false;

        long partyId = memberOpt.get().getPartyId();
        if (queueStore
                .findParty(partyId)
                .filter(party -> party.canLeaveFrom(pool))
                .isEmpty()) return false;
        queueStore.deleteParties(List.of(partyId));
        return true;
    }

    @Transactional
    public long clearQueue() {
        if (DatabasePersistenceGate.isDisabled()) return 0;
        return queueStore.clearAll();
    }

    @Transactional
    public List<String> removePlayer(String userId) {
        if (DatabasePersistenceGate.isDisabled()) return List.of();

        Optional<MatchmakingQueueMember> memberOpt = queueStore.findMember(userId);
        if (memberOpt.isEmpty()) return List.of();

        long partyId = memberOpt.get().getPartyId();
        List<String> removedMemberIds = queueStore.partyMemberIds(userId);
        queueStore.deleteParties(List.of(partyId));
        return removedMemberIds;
    }

    @Transactional(readOnly = true)
    public List<GroupVerificationResult> verifyGroups() {
        if (DatabasePersistenceGate.isDisabled()) return List.of();

        List<GroupVerificationResult> results = new ArrayList<>();
        for (QueuedParty party : queueStore.loadQueuedParties()) {
            List<String> memberIds = party.members().stream()
                    .map(MatchmakingQueueMember::getUserId)
                    .toList();
            List<String> selected = party.leaderSettings().getMatchmakingRestrictions().stream()
                    .filter(MatchmakingOptions.RESTRICTION_OPTIONS::contains)
                    .toList();
            List<String> valid = PartyValidator.getValidRestrictions(memberIds, selected);
            List<String> invalid =
                    selected.stream().filter(r -> !valid.contains(r)).toList();
            results.add(new GroupVerificationResult(
                    party.party().getId(), memberIds, party.party().isTigl(), invalid));
        }
        return results;
    }

    public void processQueue() {
        if (DatabasePersistenceGate.isDisabled()) return;

        List<QueuedParty> expiredParties;
        List<MatchedGame> gamesToCreate;
        MatchmakingQueueLock.LOCK.lock();
        try {
            Map<Boolean, List<QueuedParty>> queuedPartyByExpired =
                    pendingMatchPosts.withoutHeld(queueStore.loadQueuedParties()).stream()
                            .collect(Collectors.partitioningBy(MatchmakerService::isExpired));
            expiredParties = queuedPartyByExpired.get(true);

            if (!expiredParties.isEmpty()) {
                queueStore.deleteParties(expiredParties.stream()
                        .map(queuedParty -> queuedParty.party().getId())
                        .toList());
            }

            List<QueuedParty> activeParties = queuedPartyByExpired.get(false);
            gamesToCreate = MatchmakingGrouper.formGames(activeParties);
            gamesToCreate.forEach(game -> pendingMatchPosts.hold(partyIds(game)));
        } finally {
            MatchmakingQueueLock.LOCK.unlock();
        }

        if (!expiredParties.isEmpty()) {
            MatchmakingNotifier.notifyExpired(expiredParties);
        }
        MatchmakingNotifier.postMatchedGames(gamesToCreate, new QueueUpdatingOutcome());
    }

    private static List<Long> partyIds(MatchedGame game) {
        return game.parties().stream().map(MatchmakingQueueParty::getId).toList();
    }

    private void removeFromQueueAndRelease(List<Long> partyIdsToRemove, List<Long> partyIdsToRelease) {
        MatchmakingQueueLock.LOCK.lock();
        try {
            queueStore.deleteParties(partyIdsToRemove);
        } finally {
            pendingMatchPosts.release(partyIdsToRelease);
            MatchmakingQueueLock.LOCK.unlock();
        }
    }

    private class QueueUpdatingOutcome implements MatchmakingNotifier.MatchPostOutcome {

        @Override
        public void posted(MatchedGame game) {
            removeFromQueueAndRelease(partyIds(game), partyIds(game));
        }

        @Override
        public void notPosted(MatchedGame game) {
            pendingMatchPosts.release(partyIds(game));
        }

        @Override
        public void membersLeftGuild(MatchedGame game, List<Long> partyIdsWithDepartedMembers) {
            removeFromQueueAndRelease(partyIdsWithDepartedMembers, partyIds(game));
        }
    }

    private static boolean isExpired(QueuedParty queuedParty) {
        return queuedParty
                .party()
                .getQueuedAt()
                .plus(Duration.ofHours(
                        MatchmakingOptions.getHours(queuedParty.leaderSettings().getMatchmakingMaxQueueTime())))
                .isBefore(Instant.now());
    }

    public static MatchmakerService get() {
        return SpringContext.getBean(MatchmakerService.class);
    }
}
