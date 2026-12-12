package ti4.spring.service.gameevent;

import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

interface GameEventRepository extends CrudRepository<GameEventEntity, Long> {
    List<GameEventEntity> findByGameNameAndSeqLessThanEqualOrderBySeqAsc(String gameName, long seq);

    List<GameEventEntity> findByGameNameAndSeqLessThanEqualAndTimestampEpochMillisGreaterThanOrderBySeqAsc(
            String gameName, long seq, long timestampEpochMillis);

    List<GameEventStatRow> findByGameNameAndSeqLessThanEqualAndArchetypeInOrderBySeqAsc(
            String gameName, long seq, Collection<String> archetypes);

    @Query("select distinct e.gameName from GameEventEntity e where e.timestampEpochMillis > :since"
            + " order by e.gameName")
    List<String> findGameNamesWithEventsAfter(@Param("since") long since);

    @Query("select distinct e.gameName from GameEventEntity e where e.seq > 0")
    List<String> findGameNamesWithEvents();

    @Query("select e.mapState from GameEventEntity e where e.gameName = :gameName and e.seq <= :seq"
            + " and e.mapState is not null order by e.seq desc")
    List<String> findLatestMapStates(@Param("gameName") String gameName, @Param("seq") long seq, Pageable pageable);

    @Modifying
    @Query("delete from GameEventEntity e where e.gameName = :gameName and e.seq > :seq")
    int deleteByGameNameAndSeqGreaterThan(@Param("gameName") String gameName, @Param("seq") long seq);
}
