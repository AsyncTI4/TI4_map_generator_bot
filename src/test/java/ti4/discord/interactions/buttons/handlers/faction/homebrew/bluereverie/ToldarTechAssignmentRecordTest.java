package ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.persistence.QueuedGameUpdates;
import ti4.testUtils.BaseTi4Test;

class ToldarTechAssignmentRecordTest extends BaseTi4Test {

    private final Game game = new Game();

    @Test
    void assignmentMessageIsRecordedOnTheReloadedGame() {
        try (QueuedGameUpdates updates = new QueuedGameUpdates()) {
            Player target = seat("1", "sol", "blue");
            target.addTech("dstoldr");

            record(target, seat("2", "hacan", "red"));
            Game current = updates.runNextOnReloadOf(game);

            assertThat(current.getStoredValue("virTrainingAssignment_sol_101_space"))
                    .isEqualTo("2|hacan|3|999");
        }
    }

    // This runs for every combat roll with hits, so fights without V.I.R. Training must not cost a save.
    @Test
    void nothingIsQueuedWhenNeitherPlayerHasTheTechnology() {
        try (QueuedGameUpdates updates = new QueuedGameUpdates()) {
            record(seat("1", "sol", "blue"), seat("2", "hacan", "red"));

            assertThat(updates.size()).isZero();
        }
    }

    private void record(Player target, Player source) {
        Tile tile = new Tile("19", "101");
        Message message = mock(Message.class);
        when(message.getId()).thenReturn("999");
        ToldarTechHandler.recordAssignmentMessageLater(
                game, target, source, tile, tile.getSpaceUnitHolder(), 2, 3, message);
    }

    private Player seat(String id, String faction, String color) {
        if (game.getPlayers().isEmpty()) {
            game.newGameSetup();
            game.setName("toldar-record-test");
        }
        Player player = game.addPlayer(id, "player" + id);
        player.setFaction(game, faction);
        player.setColor(color);
        return player;
    }
}
