package ti4.service.tournament;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

class TournamentLeftoversTest extends BaseTi4Test {

    private static final Set<String> GROUP = Set.of("u1", "u2", "u3");

    private static Game gameWith(String... playerIds) {
        Game game = new Game();
        game.setName("hstprelim07");
        for (String id : playerIds) game.addPlayer(id, id);
        return game;
    }

    @Test
    void failedAttemptLeavesOnlyTheOwnerAndNoChannels() {
        // createNewGame saves right after the role is made, before players or channels are added.
        assertThat(TournamentLeftovers.isUnstartedAttempt(gameWith("u1"), GROUP))
                .isTrue();
    }

    @Test
    void gameMadeAnyOtherWayIsNeverTouched() {
        // A game made by hand under the group's name has its players and channels saved, even mid-draft.
        assertThat(TournamentLeftovers.isUnstartedAttempt(gameWith("u1", "u2", "u3"), GROUP))
                .isFalse();
        Game withChannels = gameWith("u1");
        withChannels.setMainChannelID("123");
        assertThat(TournamentLeftovers.isUnstartedAttempt(withChannels, GROUP)).isFalse();
        assertThat(TournamentLeftovers.isUnstartedAttempt(gameWith("stranger"), GROUP))
                .isFalse();
    }

    @Test
    void startedGameIsNeverTouched() {
        Game picked = gameWith("u1");
        Player player = picked.getPlayer("u1");
        player.setFaction("arborec");
        player.setColor("red");
        assertThat(TournamentLeftovers.isUnstartedAttempt(picked, GROUP)).isFalse();

        Game laterRound = gameWith("u1");
        laterRound.setRound(2);
        assertThat(TournamentLeftovers.isUnstartedAttempt(laterRound, GROUP)).isFalse();
    }

    @Test
    void timeoutIsReportedAsDiscordRateLimit() {
        RuntimeException timeout =
                new java.util.concurrent.CompletionException(new java.util.concurrent.TimeoutException());
        assertThat(TournamentGameCreator.failureReason(timeout)).contains("Discord did not answer in time");
        assertThat(TournamentGameCreator.failureReason(new IllegalStateException("Missing Permissions")))
                .isEqualTo("Missing Permissions");
    }
}
