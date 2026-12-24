package ti4.spring.service.statistics.matchmaking.queue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import ti4.game.persistence.DatabasePersistenceGate;
import ti4.settings.users.UserSettings;
import ti4.settings.users.UserSettingsManager;
import ti4.spring.context.SpringContext;

@Service
@AllArgsConstructor
public class PlayerSearchService {

    private final MatchmakingQueueStore queueStore;
    private final PendingMatchPosts pendingMatchPosts;

    public static PlayerSearchService get() {
        return SpringContext.getBean(PlayerSearchService.class);
    }

    public PlayerSearchResult searchAndAdd(
            PlayerSearchCriteria criteria,
            List<String> existingMemberIds,
            Set<String> exemptUserIds,
            Duration hostWait) {
        if (DatabasePersistenceGate.isDisabled()) return new PlayerSearchResult(List.of(), criteria);

        int targetSize = criteria.maxPlayerCount();
        int openSlots = targetSize - existingMemberIds.size();
        if (openSlots <= 0) return new PlayerSearchResult(List.of(), criteria);

        MatchmakingQueueLock.LOCK.lock();
        try {
            return searchAndAddLocked(criteria, existingMemberIds, exemptUserIds, hostWait, targetSize, openSlots);
        } finally {
            MatchmakingQueueLock.LOCK.unlock();
        }
    }

    private PlayerSearchResult searchAndAddLocked(
            PlayerSearchCriteria criteria,
            List<String> existingMemberIds,
            Set<String> exemptUserIds,
            Duration hostWait,
            int targetSize,
            int openSlots) {
        List<QueuedParty> queued = new ArrayList<>(pendingMatchPosts.withoutHeld(queueStore.loadQueuedParties()));
        queued.sort(Comparator.comparing(party -> party.party().getQueuedAt()));

        Map<MatchmakingQueueMember, PlayerMatchmakingData> partyData =
                PlayerMatchmakingDataFactory.buildForParties(queued);
        List<String> criteriaMemberIds = existingMemberIds.stream()
                .filter(id -> !exemptUserIds.contains(id))
                .toList();
        List<String> exemptMemberIds =
                existingMemberIds.stream().filter(exemptUserIds::contains).toList();
        Map<String, PlayerMatchmakingData> hostData = PlayerMatchmakingDataFactory.buildForUsers(
                criteriaMemberIds, criteria.restrictions(), criteria.tigl(), criteria.tiglRanks(), hostWait);

        Set<String> takenUserIds = new HashSet<>(existingMemberIds);
        List<PlayerMatchmakingData> selectedGroup = new ArrayList<>(hostData.values());
        PlayerSearchCriteria narrowedCriteria = criteria;

        List<String> addedUserIds = new ArrayList<>();
        List<Long> partiesToRemove = new ArrayList<>();

        for (QueuedParty party : queued) {
            if (addedUserIds.size() >= openSlots) break;
            if (party.size() > openSlots - addedUserIds.size()) continue;
            if (party.members().stream().anyMatch(member -> takenUserIds.contains(member.getUserId()))) continue;
            if (criteria.tigl() != party.party().isTigl()) continue;
            if (!acceptsPlayerCount(party, targetSize)) continue;

            PlayerSearchCriteria criteriaWithParty = narrowToParty(narrowedCriteria, party);
            if (criteriaWithParty.hasNoPossibleSetup()) continue;

            if (!isPartyCompatible(party, partyData, selectedGroup)) continue;
            if (avoidsAnExemptMember(party, partyData, exemptMemberIds)) continue;

            for (MatchmakingQueueMember member : party.members()) {
                selectedGroup.add(partyData.get(member));
                takenUserIds.add(member.getUserId());
                addedUserIds.add(member.getUserId());
            }
            partiesToRemove.add(party.party().getId());
            narrowedCriteria = criteriaWithParty;
        }

        queueStore.deleteParties(partiesToRemove);
        return new PlayerSearchResult(addedUserIds, narrowedCriteria);
    }

    private static boolean isPartyCompatible(
            QueuedParty party,
            Map<MatchmakingQueueMember, PlayerMatchmakingData> partyData,
            List<PlayerMatchmakingData> selectedGroup) {
        for (MatchmakingQueueMember member : party.members()) {
            PlayerMatchmakingData candidate = partyData.get(member);
            for (PlayerMatchmakingData existing : selectedGroup) {
                if (MatchmakingCompatibilityService.areIncompatible(existing, candidate)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean avoidsAnExemptMember(
            QueuedParty party,
            Map<MatchmakingQueueMember, PlayerMatchmakingData> partyData,
            List<String> exemptMemberIds) {
        for (String exemptId : exemptMemberIds) {
            List<String> exemptAvoids = UserSettingsManager.get(exemptId).getMatchmakingAvoidList();
            for (MatchmakingQueueMember member : party.members()) {
                PlayerMatchmakingData candidate = partyData.get(member);
                if (exemptAvoids.contains(member.getUserId())
                        || (candidate != null && candidate.avoidList().contains(exemptId))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean acceptsPlayerCount(QueuedParty party, int targetSize) {
        return party.size() <= targetSize
                && party.leaderSettings().getMatchmakingPlayerCounts().contains(String.valueOf(targetSize));
    }

    private static PlayerSearchCriteria narrowToParty(PlayerSearchCriteria criteria, QueuedParty party) {
        UserSettings settings = party.leaderSettings();
        return criteria.keepingOnly(
                settings.getMatchmakingVictoryPointGoals(),
                settings.getMatchmakingExpansions(),
                settings.getMatchmakingPaces(),
                settings.getMatchmakingTiglRanks());
    }
}
