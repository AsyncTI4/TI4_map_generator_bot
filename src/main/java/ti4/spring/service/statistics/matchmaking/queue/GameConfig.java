package ti4.spring.service.statistics.matchmaking.queue;

import ti4.settings.users.UserSettings;

record GameConfig(String playerCount, String victoryPointGoal, String expansion, String pace, MatchmakingPool pool) {

    int playerCountValue() {
        return Integer.parseInt(playerCount);
    }

    boolean isAcceptedBy(QueuedParty party) {
        UserSettings settings = party.leaderSettings();
        return party.size() <= playerCountValue()
                && party.party().accepts(pool)
                && settings.getMatchmakingPlayerCounts().contains(playerCount)
                && settings.getMatchmakingVictoryPointGoals().contains(victoryPointGoal)
                && settings.getMatchmakingExpansions().contains(expansion)
                && settings.getMatchmakingPaces().contains(pace);
    }
}
