package ti4.spring.service.gameevent;

public record GameStatEvent(String archetype, String faction, int round, long timestampEpochMillis, String payload) {}
