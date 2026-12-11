package ti4.service.tournament;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class TournamentGameSnapshotTest extends BaseTi4Test {

    @Test
    void onlyASeatedPlayerCountsAsOnTurn() {
        Game game = new Game();
        game.addPlayer("p1", "p1");

        // Saved games store the text "null" when nobody is on turn; the During tab crashed looking it up.
        game.setActivePlayerID("null");
        assertThat(TournamentGameSnapshot.of(1, game, 0, false).activeUserId()).isNull();

        game.setActivePlayerID("p1");
        assertThat(TournamentGameSnapshot.of(1, game, 0, false).activeUserId()).isEqualTo("p1");
    }
}
