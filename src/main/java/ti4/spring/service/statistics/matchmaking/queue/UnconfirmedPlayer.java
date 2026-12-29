package ti4.spring.service.statistics.matchmaking.queue;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(
        name = "matchmaking_unconfirmed_player",
        indexes = @Index(name = "idx_unconfirmed_player_launch_post", columnList = "launchPostId"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class UnconfirmedPlayer {

    @Id
    private String id;

    private String launchPostId;

    private String userId;

    UnconfirmedPlayer(String launchPostId, String userId) {
        id = idOf(launchPostId, userId);
        this.launchPostId = launchPostId;
        this.userId = userId;
    }

    static String idOf(String launchPostId, String userId) {
        return launchPostId + ":" + userId;
    }
}
