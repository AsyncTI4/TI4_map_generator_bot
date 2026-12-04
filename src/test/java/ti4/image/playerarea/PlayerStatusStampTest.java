package ti4.image.playerarea;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.image.draw.ColorUtil;
import ti4.testUtils.BaseTi4Test;

class PlayerStatusStampTest extends BaseTi4Test {

    private Game game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("player-status-stamp-test");
        player = game.addPlayer("p1", "sol");
        player.setFaction(game, "sol");
        player.setColor("blue");
    }

    // The stamp text is drawn on the image, so it must stay exactly the English text it was before.
    @Test
    void labelsAreTheOldEnglishText() {
        assertThat(PlayerStatusStamp.ELIMINATED.label()).isEqualTo("ELIMINATED");
        assertThat(PlayerStatusStamp.DUMMY.label()).isEqualTo("DUMMY");
        assertThat(PlayerStatusStamp.NPC.label()).isEqualTo("NPC");
        assertThat(PlayerStatusStamp.PASSED.label()).isEqualTo("PASSED");
        assertThat(PlayerStatusStamp.ACTIVE.label()).isEqualTo("ACTIVE");
    }

    // Old rule: PASSED and ACTIVE had their own colours; every other label fell through to the eliminated colour.
    @Test
    void coloursMatchTheOldLabelComparison() {
        assertThat(PlayerStatusStamp.PASSED.color()).isEqualTo(ColorUtil.PassedColor);
        assertThat(PlayerStatusStamp.ACTIVE.color()).isEqualTo(ColorUtil.ActiveColor);
        assertThat(PlayerStatusStamp.ELIMINATED.color()).isEqualTo(ColorUtil.EliminatedColor);
        assertThat(PlayerStatusStamp.DUMMY.color()).isEqualTo(ColorUtil.EliminatedColor);
        assertThat(PlayerStatusStamp.NPC.color()).isEqualTo(ColorUtil.EliminatedColor);
    }

    @Test
    void activePlayerInTheActionPhaseIsActive() {
        game.setPhaseOfGame("action");
        game.setActivePlayerID(player.getUserID());

        assertThat(PlayerStatusStamp.of(game, player)).isEqualTo(PlayerStatusStamp.ACTIVE);

        game.setPhaseOfGame("status");
        assertThat(PlayerStatusStamp.of(game, player)).isNull();
    }

    @Test
    void passedWinsOverActiveAndEliminatedWinsOverPassed() {
        game.setPhaseOfGame("action");
        game.setActivePlayerID(player.getUserID());
        player.setPassed(true);
        assertThat(PlayerStatusStamp.of(game, player)).isEqualTo(PlayerStatusStamp.PASSED);

        player.setEliminated(true);
        assertThat(PlayerStatusStamp.of(game, player)).isEqualTo(PlayerStatusStamp.ELIMINATED);
    }

    @Test
    void anOrdinaryPlayerHasNoStamp() {
        assertThat(PlayerStatusStamp.of(game, player)).isNull();
    }
}
