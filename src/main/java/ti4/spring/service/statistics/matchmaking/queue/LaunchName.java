package ti4.spring.service.statistics.matchmaking.queue;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "recruitment_launch_name")
@NoArgsConstructor
@AllArgsConstructor
public class LaunchName {
    @Id
    private String messageId;

    private String gameName;
}
