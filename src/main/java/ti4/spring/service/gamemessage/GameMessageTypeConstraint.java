package ti4.spring.service.gamemessage;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import ti4.logging.BotLogger;

@Component
class GameMessageTypeConstraint {

    private static final String TYPE_CHECK_CONSTRAINTS = """
            SELECT conname FROM pg_constraint
            WHERE conrelid = to_regclass('game_message')
              AND contype = 'c'
              AND pg_get_constraintdef(oid) ILIKE '%type%'
            """;

    private final JdbcTemplate jdbcTemplate;

    GameMessageTypeConstraint(DataSource dataSource, EntityManagerFactory schemaReady) {
        jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @PostConstruct
    void dropTypeCheckConstraints() {
        try {
            List<String> constraints = jdbcTemplate.queryForList(TYPE_CHECK_CONSTRAINTS, String.class);
            for (String constraint : constraints) {
                jdbcTemplate.execute("ALTER TABLE game_message DROP CONSTRAINT IF EXISTS \"" + constraint + "\"");
                BotLogger.info("Dropped the game_message type check constraint " + constraint);
            }
        } catch (DataAccessException e) {
            BotLogger.error("Could not drop the game_message type check constraint", e);
        }
    }
}
