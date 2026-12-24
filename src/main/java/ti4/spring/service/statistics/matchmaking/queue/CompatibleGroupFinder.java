package ti4.spring.service.statistics.matchmaking.queue;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

class CompatibleGroupFinder {

    private static final int MAX_GROUPS_PER_SEARCH = 250;
    private static final int MAX_STEPS_PER_SEARCH = 2000;

    private final List<QueuedParty> parties;
    private final List<GameConfig> configs;
    private final List<Set<String>> tiglRanksByParty = new ArrayList<>();
    private final List<BitSet> compatiblePartiesByParty = new ArrayList<>();
    private final List<BitSet> configsByParty = new ArrayList<>();
    private long stepsTaken;

    CompatibleGroupFinder(
            List<QueuedParty> parties,
            List<GameConfig> configs,
            Map<MatchmakingQueueMember, PlayerMatchmakingData> playerMatchmakingData) {
        this.parties = parties;
        this.configs = configs;
        for (QueuedParty party : parties) {
            tiglRanksByParty.add(Set.copyOf(
                    playerMatchmakingData.get(party.members().getFirst()).tiglRanks()));
            configsByParty.add(acceptedConfigs(party));
            compatiblePartiesByParty.add(compatibleParties(party, playerMatchmakingData));
        }
    }

    long stepsTaken() {
        return stepsTaken;
    }

    List<MatchGroup> findGroupsWith(int seed, BitSet available, int gamePlayerCount, int groupSize) {
        int openSeats = groupSize - parties.get(seed).size();
        if (openSeats < 0) return List.of();

        BitSet sharedConfigs = (BitSet) configsByParty.get(seed).clone();
        sharedConfigs.and(configsWithPlayerCount(gamePlayerCount));
        if (sharedConfigs.isEmpty()) return List.of();

        BitSet candidates = (BitSet) available.clone();
        candidates.clear(seed);
        candidates.and(compatiblePartiesByParty.get(seed));

        BitSet group = new BitSet();
        group.set(seed);
        Search search = new Search(new ArrayList<>(), stepsTaken + MAX_STEPS_PER_SEARCH);
        extend(search, group, candidates, openSeats, sharedConfigs, tiglRanksByParty.get(seed));
        return search.found();
    }

    private void extend(
            Search search,
            BitSet group,
            BitSet candidates,
            int openSeats,
            BitSet sharedConfigs,
            Set<String> sharedTiglRanks) {
        stepsTaken++;
        if (openSeats == 0) {
            search.found().add(new MatchGroup((BitSet) group.clone(), configs.get(sharedConfigs.nextSetBit(0))));
            return;
        }
        if (playersIn(candidates) < openSeats) return;

        for (int next = candidates.nextSetBit(0); next >= 0; next = candidates.nextSetBit(next + 1)) {
            if (search.isExhausted(stepsTaken)) return;
            QueuedParty party = parties.get(next);
            if (party.size() > openSeats) continue;

            BitSet narrowedConfigs = intersection(sharedConfigs, configsByParty.get(next));
            if (narrowedConfigs.isEmpty()) continue;

            Set<String> narrowedTiglRanks = new HashSet<>(sharedTiglRanks);
            narrowedTiglRanks.retainAll(tiglRanksByParty.get(next));
            if (party.party().isTigl() && narrowedTiglRanks.isEmpty()) continue;

            BitSet laterCandidates = intersection(candidates, compatiblePartiesByParty.get(next));
            laterCandidates.clear(0, next + 1);

            group.set(next);
            extend(search, group, laterCandidates, openSeats - party.size(), narrowedConfigs, narrowedTiglRanks);
            group.clear(next);
        }
    }

    private int playersIn(BitSet partyIndexes) {
        int players = 0;
        for (int index = partyIndexes.nextSetBit(0); index >= 0; index = partyIndexes.nextSetBit(index + 1)) {
            players += parties.get(index).size();
        }
        return players;
    }

    private BitSet configsWithPlayerCount(int playerCount) {
        BitSet matching = new BitSet();
        for (int i = 0; i < configs.size(); i++) {
            if (configs.get(i).playerCountValue() == playerCount) matching.set(i);
        }
        return matching;
    }

    private BitSet acceptedConfigs(QueuedParty party) {
        BitSet accepted = new BitSet();
        for (int i = 0; i < configs.size(); i++) {
            if (configs.get(i).isAcceptedBy(party)) accepted.set(i);
        }
        return accepted;
    }

    private BitSet compatibleParties(
            QueuedParty party, Map<MatchmakingQueueMember, PlayerMatchmakingData> playerMatchmakingData) {
        BitSet compatible = new BitSet();
        for (int i = 0; i < parties.size(); i++) {
            if (areCompatible(party, parties.get(i), playerMatchmakingData)) compatible.set(i);
        }
        return compatible;
    }

    private static boolean areCompatible(
            QueuedParty a, QueuedParty b, Map<MatchmakingQueueMember, PlayerMatchmakingData> playerMatchmakingData) {
        return a.members().stream()
                .map(playerMatchmakingData::get)
                .noneMatch(memberOfA -> b.members().stream()
                        .map(playerMatchmakingData::get)
                        .anyMatch(memberOfB -> MatchmakingCompatibilityService.areIncompatible(memberOfA, memberOfB)));
    }

    private static BitSet intersection(BitSet a, BitSet b) {
        BitSet shared = (BitSet) a.clone();
        shared.and(b);
        return shared;
    }

    private record Search(List<MatchGroup> found, long stepLimit) {

        boolean isExhausted(long stepsTaken) {
            return found.size() >= MAX_GROUPS_PER_SEARCH || stepsTaken >= stepLimit;
        }
    }
}
