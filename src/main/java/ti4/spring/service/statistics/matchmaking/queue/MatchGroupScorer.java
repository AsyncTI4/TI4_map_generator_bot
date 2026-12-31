package ti4.spring.service.statistics.matchmaking.queue;

import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
class MatchGroupScorer {

    private final List<QueuedParty> parties;
    private final Map<MatchmakingQueueMember, PlayerMatchmakingData> playerMatchmakingData;
    private final Map<BitSet, Double> qualityByGroup = new HashMap<>();

    int playerCount(BitSet partyIndexes) {
        return partyIndexes.stream().map(index -> parties.get(index).size()).sum();
    }

    List<Long> hoursWaitedLongestFirst(BitSet partyIndexes) {
        return members(partyIndexes).stream()
                .map(member -> playerMatchmakingData.get(member).queueWait().toHours())
                .sorted(Collections.reverseOrder())
                .toList();
    }

    double quality(BitSet partyIndexes) {
        return qualityByGroup.computeIfAbsent(
                partyIndexes, group -> MatchQualityCalculator.matchQuality(members(group), playerMatchmakingData));
    }

    static int compareHoursWaited(List<Long> a, List<Long> b) {
        return Arrays.compare(a.toArray(Long[]::new), b.toArray(Long[]::new));
    }

    private List<MatchmakingQueueMember> members(BitSet partyIndexes) {
        return partyIndexes.stream()
                .boxed()
                .flatMap(index -> parties.get(index).members().stream())
                .toList();
    }
}
