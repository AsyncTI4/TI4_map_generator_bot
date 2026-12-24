package ti4.spring.service.statistics.matchmaking.queue;

import java.util.List;

record MatchedGame(
        List<MatchmakingQueueMember> members,
        List<MatchmakingQueueParty> parties,
        String playerCount,
        List<String> victoryPointGoals,
        List<String> expansions,
        List<String> paces,
        List<String> restrictions,
        List<String> tiglRanks) {}
