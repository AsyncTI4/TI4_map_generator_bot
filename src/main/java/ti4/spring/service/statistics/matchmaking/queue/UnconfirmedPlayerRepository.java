package ti4.spring.service.statistics.matchmaking.queue;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

interface UnconfirmedPlayerRepository extends JpaRepository<UnconfirmedPlayer, String> {

    List<UnconfirmedPlayer> findByLaunchPostId(String launchPostId);

    @Transactional
    void deleteByLaunchPostId(String launchPostId);
}
