package ti4.spring.service.gamemessage;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;
import javax.sql.DataSource;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.transaction.autoconfigure.TransactionAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import ti4.message.GameMessage;
import ti4.message.GameMessageType;
import ti4.test.PostgresDatabaseTest;

// Runs against a real Postgres. CI provides one (the postgres service in .github/workflows/run-tests.yml).
// Locally, use docker-compose.test.yml; the shared setup rejects unsafe database names and roles:
//   TI4_TEST_POSTGRES_URL=jdbc:postgresql://localhost:55432/tibot_ci_test
// Skipped when the variable is unset.
@EnabledIfEnvironmentVariable(named = "TI4_TEST_POSTGRES_URL", matches = ".+")
@SpringBootTest(
        classes = GameMessageServiceDatabaseTest.TestConfig.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class GameMessageServiceDatabaseTest extends PostgresDatabaseTest {

    private static final String GAME = "pbd1000";

    @Autowired
    private GameMessageService service;

    @Autowired
    private DataSource dataSource;

    // Plain SQL: repository.deleteAll() loads each row first, and a row whose type comes from a newer
    // build loads with a null type that Hibernate refuses to delete.
    @BeforeEach
    void clearTable() {
        new JdbcTemplate(dataSource).update("DELETE FROM game_message");
    }

    @Test
    void addIgnoresAMessageIdAlreadyTrackedForTheGame() {
        service.add(GAME, new GameMessage("m1", GameMessageType.ACTION_CARD, 10L));
        service.add(GAME, new GameMessage("m1", GameMessageType.ACTION_CARD, 20L));

        assertThat(service.getAll(GAME, GameMessageType.ACTION_CARD))
                .singleElement()
                .extracting(GameMessage::gameSaveTime)
                .isEqualTo(10L);
    }

    @Test
    void replaceSwapsTheMessageWithTheSameTypeAndKeyAndReturnsTheOldId() {
        service.add(GAME, new GameMessage("old", GameMessageType.STRATEGY_CARD, 10L, "4::8"));
        service.add(GAME, new GameMessage("other", GameMessageType.STRATEGY_CARD, 10L, "4::2"));

        assertThat(service.replace(GAME, new GameMessage("new", GameMessageType.STRATEGY_CARD, 30L, "4::8")))
                .contains("old");
        assertThat(service.getOne(GAME, GameMessageType.STRATEGY_CARD, "4::8"))
                .get()
                .extracting(GameMessage::messageId)
                .isEqualTo("new");
        assertThat(service.getAll(GAME, GameMessageType.STRATEGY_CARD)).hasSize(2);
    }

    @Test
    void replaceAddsWhenNothingMatches() {
        assertThat(service.replace(GAME, new GameMessage("m1", GameMessageType.TURN, 10L)))
                .isEmpty();
        assertThat(service.getOne(GAME, GameMessageType.TURN, null)).isPresent();
    }

    @Test
    void nullKeyOnlyMatchesMessagesWithoutAKey() {
        service.add(GAME, new GameMessage("keyed", GameMessageType.AGENDA_WHEN, 10L, "x"));

        assertThat(service.getOne(GAME, GameMessageType.AGENDA_WHEN, null)).isEmpty();

        service.add(GAME, new GameMessage("unkeyed", GameMessageType.AGENDA_WHEN, 10L));

        assertThat(service.getOne(GAME, GameMessageType.AGENDA_WHEN, null))
                .get()
                .extracting(GameMessage::messageId)
                .isEqualTo("unkeyed");
    }

    @Test
    void reactionsKeepTheirOrderAndAreNotDuplicated() {
        service.add(GAME, new GameMessage("m1", GameMessageType.ACTION_CARD, 10L));

        service.addReaction(GAME, "xxcha", GameMessageType.ACTION_CARD, null);
        service.addReaction(GAME, "argent", "m1");
        service.addReaction(GAME, "xxcha", "m1");

        assertThat(service.getOne(GAME, "m1").orElseThrow().factionsThatReacted())
                .containsExactly("xxcha", "argent");
    }

    @Test
    void concurrentReactionsToTheSameMessageAreAllKept() throws InterruptedException {
        // The old file store relied on one global lock; the per-game lock must still prevent lost updates.
        service.add(GAME, new GameMessage("m1", GameMessageType.ACTION_CARD, 10L));
        List<String> factions = List.of("argent", "xxcha", "hacan", "sol", "jolnar", "muaat", "nekro", "yin");

        runConcurrently(factions.size(), i -> service.addReaction(GAME, factions.get(i), "m1"));

        assertThat(service.getOne(GAME, "m1").orElseThrow().factionsThatReacted())
                .containsExactlyInAnyOrderElementsOf(factions);
    }

    @Test
    void concurrentReplacesIntoAnEmptyGameLeaveOneMessage() throws InterruptedException {
        // A row lock can't serialize inserts when no row exists yet; the per-game lock must.
        runConcurrently(8, i -> service.replace(GAME, new GameMessage("m" + i, GameMessageType.TURN, i)));

        assertThat(service.getAll(GAME, GameMessageType.TURN)).hasSize(1);
    }

    @Test
    void concurrentAddsOfTheSameMessageLeaveOneRow() throws InterruptedException {
        runConcurrently(8, _ -> service.add(GAME, new GameMessage("same", GameMessageType.ACTION_CARD, 10L)));

        assertThat(service.getAll(GAME, GameMessageType.ACTION_CARD)).hasSize(1);
    }

    @Test
    void removeByTypeAndKeyReturnsTheRemovedMessageId() {
        service.add(GAME, new GameMessage("m1", GameMessageType.TURN, 10L));

        assertThat(service.remove(GAME, GameMessageType.TURN, null)).contains("m1");
        assertThat(service.remove(GAME, GameMessageType.TURN, null)).isEmpty();
    }

    @Test
    void removeSavedAfterOnlyDropsMessagesNewerThanTheUndoPoint() {
        service.add(GAME, new GameMessage("before", GameMessageType.ACTION_CARD, 10L));
        service.add(GAME, new GameMessage("after", GameMessageType.ACTION_CARD, 30L));

        service.removeSavedAfter(GAME, 20L);

        assertThat(service.getAll(GAME, GameMessageType.ACTION_CARD))
                .extracting(GameMessage::messageId)
                .containsExactly("before");
    }

    @Test
    void removeGamesAndRemoveByMessageId() {
        service.add(GAME, new GameMessage("m1", GameMessageType.TURN, 10L));
        service.add(GAME, new GameMessage("m2", GameMessageType.ACTION_CARD, 10L));
        service.add("pbd2000", new GameMessage("m3", GameMessageType.TURN, 10L));

        service.remove(GAME, "m2");
        assertThat(service.getOne(GAME, "m2")).isEmpty();

        service.removeGames(List.of(GAME));
        assertThat(service.getOne(GAME, "m1")).isEmpty();
        assertThat(service.getOne("pbd2000", "m3")).isPresent();
    }

    @Test
    void getAllByGameGroupsOneTypeAcrossGames() {
        service.add(GAME, new GameMessage("m1", GameMessageType.TURN, 10L));
        service.add(GAME, new GameMessage("m2", GameMessageType.ACTION_CARD, 10L));
        service.add("pbd2000", new GameMessage("m3", GameMessageType.TURN, 10L));

        Map<String, List<GameMessage>> turns = service.getAllByGame(GameMessageType.TURN);

        assertThat(turns).containsOnlyKeys(GAME, "pbd2000");
        assertThat(turns.get(GAME)).extracting(GameMessage::messageId).containsExactly("m1");
    }

    // Hibernate creates a CHECK constraint listing the enum values it knows, and ddl-auto=update never
    // widens it. Production's table was created before newer GameMessageType values existed, so inserts of
    // those values would fail. The startup step drops the constraint; this asserts it is gone.
    @Test
    void typeColumnHasNoCheckConstraintAfterStartup() {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        Integer typeChecks = jdbc.queryForObject(
                "SELECT count(*) FROM pg_constraint WHERE conrelid = to_regclass('game_message')"
                        + " AND contype = 'c' AND pg_get_constraintdef(oid) ILIKE '%type%'",
                Integer.class);

        assertThat(typeChecks).isZero();
    }

    // A database created by an older build still has the constraint; running the step again removes it.
    @Test
    void startupStepDropsAConstraintLeftByAnOlderSchema() {
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("ALTER TABLE game_message ADD CONSTRAINT game_message_type_check CHECK (type IN ('TURN'))");

        new GameMessageTypeConstraint(dataSource, null).dropTypeCheckConstraints();

        service.add(GAME, new GameMessage("m1", GameMessageType.PUBLIC_OBJECTIVE_PIN, 10L));
        assertThat(service.getOne(GAME, "m1")).isPresent();
    }

    @Test
    void rowsOfATypeFromANewerBuildAreSkippedAndLeftUntouched() {
        // A rollback lands on a build that does not know a type a newer build wrote. Those rows must not break the
        // rest of the game's messages, and must keep their stored type for when the newer build comes back.
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.update(
                "INSERT INTO game_message (game_name, message_id, type, game_save_time, factions_that_reacted)"
                        + " VALUES (?, ?, ?, ?, ?)",
                GAME,
                "future",
                "FROM_A_NEWER_BUILD",
                10L,
                "");

        service.add(GAME, new GameMessage("m1", GameMessageType.TURN, 10L));
        service.addReaction(GAME, "sol", "future");
        service.addReaction(GAME, "sol", "m1");

        assertThat(service.getOne(GAME, "future")).isEmpty();
        assertThat(service.getOne(GAME, "m1"))
                .get()
                .extracting(GameMessage::factionsThatReacted)
                .asInstanceOf(InstanceOfAssertFactories.ITERABLE)
                .containsExactly("sol");
        assertThat(jdbc.queryForObject(
                        "SELECT type || '|' || factions_that_reacted FROM game_message WHERE message_id = ?",
                        String.class,
                        "future"))
                .isEqualTo("FROM_A_NEWER_BUILD|");
    }

    private static void runConcurrently(int threads, IntConsumer work) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                int index = i;
                results.add(executor.submit(() -> {
                    start.await();
                    work.accept(index);
                    return null;
                }));
            }
            start.countDown();
            executor.shutdown();
            assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        }
        assertThat(results).allSatisfy(result -> assertThat(result).succeedsWithin(Duration.ZERO));
    }

    @Configuration
    @ImportAutoConfiguration({
        DataSourceAutoConfiguration.class,
        HibernateJpaAutoConfiguration.class,
        TransactionAutoConfiguration.class
    })
    @EntityScan(basePackageClasses = GameMessageEntity.class)
    @EnableJpaRepositories(basePackageClasses = GameMessageEntityRepository.class)
    @Import({GameMessageService.class, GameMessageTypeConstraint.class})
    static class TestConfig {}
}
