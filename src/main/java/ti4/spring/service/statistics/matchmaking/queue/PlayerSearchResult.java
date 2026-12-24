package ti4.spring.service.statistics.matchmaking.queue;

import java.util.List;

public record PlayerSearchResult(List<String> addedUserIds, PlayerSearchCriteria narrowedCriteria) {}
