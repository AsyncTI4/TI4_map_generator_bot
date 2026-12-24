package ti4.spring.service.statistics.matchmaking.queue;

import java.util.Collection;
import java.util.List;

public record PlayerSearchCriteria(
        List<String> playerCounts,
        List<String> victoryPointGoals,
        List<String> expansions,
        List<String> paces,
        List<String> restrictions,
        boolean tigl,
        List<String> tiglRanks) {

    PlayerSearchCriteria keepingOnly(
            Collection<String> keptVictoryPointGoals,
            Collection<String> keptExpansions,
            Collection<String> keptPaces,
            Collection<String> keptTiglRanks) {
        return new PlayerSearchCriteria(
                playerCounts,
                intersect(victoryPointGoals, keptVictoryPointGoals),
                intersect(expansions, keptExpansions),
                intersect(paces, keptPaces),
                restrictions,
                tigl,
                intersect(tiglRanks, keptTiglRanks));
    }

    private static List<String> intersect(List<String> options, Collection<String> kept) {
        return options.stream().filter(kept::contains).toList();
    }

    boolean hasNoPossibleSetup() {
        return victoryPointGoals.isEmpty() || expansions.isEmpty() || paces.isEmpty() || (tigl && tiglRanks.isEmpty());
    }

    int maxPlayerCount() {
        return playerCounts.stream().mapToInt(Integer::parseInt).max().orElse(0);
    }
}
