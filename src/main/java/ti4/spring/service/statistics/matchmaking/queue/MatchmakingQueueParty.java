package ti4.spring.service.statistics.matchmaking.queue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "matchmaking_queue_party")
class MatchmakingQueueParty {

    @Enumerated(EnumType.STRING)
    @Column(name = "language_pool", nullable = false, columnDefinition = "varchar(8) default 'EN'")
    private MatchmakingPool pool = MatchmakingPool.EN;

    @Column(name = "accepted_languages")
    private String acceptedLanguages;

    void setAcceptedPools(List<MatchmakingPool> pools) {
        if (pools.isEmpty()) throw new IllegalArgumentException("A party needs a shared language");
        acceptedLanguages = pools.stream().map(p -> p.language().tag()).collect(Collectors.joining(","));
    }

    boolean accepts(MatchmakingPool candidate) {
        if (tigl && candidate != MatchmakingPool.EN) return false;
        if (acceptedLanguages == null || acceptedLanguages.isEmpty()) return candidate == pool;
        return List.of(acceptedLanguages.split(","))
                .contains(candidate.language().tag());
    }

    List<MatchmakingPool> acceptedPools() {
        return Arrays.stream(MatchmakingPool.values()).filter(this::accepts).toList();
    }

    boolean canLeaveFrom(MatchmakingPool section) {
        return pool == section || isSectionUnavailable() || (queued && accepts(section));
    }

    boolean isSectionUnavailable() {
        return !MatchmakingPool.available().contains(pool);
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "queued", nullable = false)
    private boolean queued;

    @Column(name = "tigl", nullable = false, columnDefinition = "boolean default false")
    private boolean tigl;

    @Column(name = "queued_at")
    private Instant queuedAt;

    @Column(name = "leader_id")
    private String leaderId;
}
