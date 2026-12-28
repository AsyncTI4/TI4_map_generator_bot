package ti4.spring.service.statistics.matchmaking.queue;

import org.springframework.data.jpa.repository.JpaRepository;
import ti4.spring.context.SpringContext;

public interface LaunchNameRepository extends JpaRepository<LaunchName, String> {
    static LaunchNameRepository getBean() {
        return SpringContext.getBean(LaunchNameRepository.class);
    }
}
