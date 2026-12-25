package ti4.spring.service.deploy;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import ti4.test.PostgresDatabaseTest;

// Replays the 2026-12-14 outage: the active bot stalled with an open transaction on the lease row, so every
// replacement bot waited on that row forever, even though the lease itself had expired.
@EnabledIfEnvironmentVariable(named = "TI4_TEST_POSTGRES_URL", matches = ".+")
@SpringBootTest(
        classes = LeaseReleaseListenerDatabaseTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class StalledLeaseTransactionDatabaseTest extends PostgresDatabaseTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ActiveLeaseTransactionService transactionService;

    @Autowired
    private ActiveLeaseRepository repository;

    @BeforeEach
    void clearLease() {
        repository.deleteAll();
    }

    @Test
    void theConfiguredPoolDropsSessionsThatStallInsideATransaction() {
        assertThat(jdbcTemplate.queryForObject("show idle_in_transaction_session_timeout", String.class))
                .isEqualTo("2min");
    }

    @Test
    void aStandbyTakesAnExpiredLeaseOnceTheStalledHoldersSessionIsDropped() throws Exception {
        assertThat(transactionService.tryAcquireLease("old-instance")).isTrue();
        jdbcTemplate.update(
                "update active_lease set lease_expires_at = ?",
                Timestamp.from(Instant.now().minusSeconds(60)));

        Connection stalled = dataSource.getConnection();
        try {
            stalled.setAutoCommit(false);
            try (var statement = stalled.createStatement()) {
                // Stands in for the production 2 minutes, so the test doesn't have to wait that long.
                statement.execute("set local idle_in_transaction_session_timeout = '2s'");
                statement.execute("update active_lease set heartbeat_at = now()");
            }

            CompletableFuture<Boolean> takeover =
                    CompletableFuture.supplyAsync(() -> transactionService.tryAcquireLease("new-instance"));
            Thread.sleep(500);
            assertThat(takeover).as("the row lock blocks the takeover").isNotDone();

            assertThat(takeover.get(10, TimeUnit.SECONDS)).isTrue();
        } finally {
            closeDroppedConnection(stalled);
        }
    }

    private static void closeDroppedConnection(Connection connection) {
        try {
            connection.close();
        } catch (Exception expectedBecauseTheServerEndedTheSession) {
            // Nothing left to clean up.
        }
    }
}
