package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

class StatusHorizonTest extends BaseTi4Test {

    private AiTestGame test;
    private Game game;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        game = test.game;
        game.setRound(3);
        game.setPhaseOfGame("statusScoring");
    }

    @Test
    void refusesEveryRevealButton() {
        // Position buttons appear once an objective has been peeked; they carry the speaker's owner prefix.
        String owned = test.sol.factionButtonChecker() + "reveal_stage_1position_2";
        assertThat(StatusHorizon.revealsObjective(owned)).isTrue();
        assertThat(StatusHorizon.revealsObjective("reveal_stage_1")).isTrue();
        assertThat(StatusHorizon.revealsObjective("reveal_stage_2")).isTrue();
        assertThat(StatusHorizon.revealsObjective("reveal_stage_none")).isTrue();
        assertThat(StatusHorizon.revealsObjective("no_public_objective_scored")).isFalse();
        assertThat(StatusHorizon.revealsObjective(test.sol.factionButtonChecker() + "passForRound"))
                .isFalse();
    }

    @Test
    void settlesOnlyWhenEverySeatAnsweredBoth() {
        answer(test.nekro, "None", "None");
        answer(test.sol, "Corner the Market", "");
        assertThat(StatusHorizon.settled(game, 3)).isFalse();

        answer(test.sol, "Corner the Market", "Queued");
        assertThat(StatusHorizon.settled(game, 3))
                .as("a queued secret is not an answer")
                .isFalse();

        answer(test.sol, "Corner the Market", "None");
        assertThat(StatusHorizon.settled(game, 3)).isTrue();
    }

    @Test
    void waitsForTheForcedScoringQueue() {
        answer(test.nekro, "None", "None");
        answer(test.sol, "None", "None");
        game.setStoredValue("queueToScorePOs", "sol*");
        assertThat(StatusHorizon.settled(game, 3)).isFalse();
        game.setStoredValue("queueToScorePOs", "");
        assertThat(StatusHorizon.settled(game, 3)).isTrue();
    }

    @Test
    void aRevealOrALaterStepIsAnOvershoot() {
        answer(test.nekro, "None", "None");
        answer(test.sol, "None", "None");
        assertThat(StatusHorizon.overshot(game, 3)).isFalse();

        game.setStoredValue("revealedPOInRound3", "Yes");
        assertThat(StatusHorizon.settled(game, 3)).isFalse();
        assertThat(StatusHorizon.overshot(game, 3)).isTrue();

        game.removeStoredValue("revealedPOInRound3");
        game.setPhaseOfGame("agendawaiting");
        assertThat(StatusHorizon.overshot(game, 3)).isTrue();
        game.setPhaseOfGame("statusHomework");
        assertThat(StatusHorizon.overshot(game, 3)).isTrue();
        game.setPhaseOfGame("action");
        game.setRound(4);
        assertThat(StatusHorizon.overshot(game, 3)).isTrue();
    }

    private void answer(Player player, String publicObjective, String secret) {
        game.setStoredValue(player.getFaction() + "round3PO", publicObjective);
        game.setStoredValue(player.getFaction() + "round3SO", secret);
    }
}
