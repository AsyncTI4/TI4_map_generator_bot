package ti4.spring.service.statistics.matchmaking.queue;

import java.util.BitSet;

record MatchGroup(BitSet partyIndexes, GameConfig config) {

    int openSeats(MatchGroupScorer scorer) {
        return config.playerCountValue() - scorer.playerCount(partyIndexes);
    }
}
