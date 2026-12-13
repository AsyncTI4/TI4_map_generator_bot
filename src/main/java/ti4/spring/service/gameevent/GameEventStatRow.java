package ti4.spring.service.gameevent;

public interface GameEventStatRow {
    String getArchetype();

    String getFaction();

    int getRound();

    long getTimestampEpochMillis();

    String getPayload();
}
