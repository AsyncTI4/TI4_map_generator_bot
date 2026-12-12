package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.FracturePrize;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.scoring.ScoringStakes;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.testUtils.BaseTi4Test;

// STYX_WIN_POINT: Styx's point is a flat 8 TG, the same at 4 VP as at 9 VP (game 9920a: Sardakk, Letnev and Hacan at
// 9 VP priced Styx like everyone else). With the flag a seat one point short of the goal prices it at the game-win
// value, which lifts the Styx stage prize and the strike value that read FracturePrize.gain.
class StyxWinPointTest extends BaseTi4Test {

    private FractureScenario fracture;

    @BeforeEach
    void setUp() {
        fracture = new FractureScenario();
        game().setVp(10);
    }

    private Game game() {
        return fracture.board.test.game;
    }

    private Player nekro() {
        return fracture.nekro();
    }

    private Tile styxTile() {
        return fracture.fracture(FractureScenario.STYX);
    }

    private Planet styx() {
        return styxTile().getPlanetUnitHolders().stream()
                .filter(FracturePrize::isStyx)
                .findFirst()
                .orElseThrow();
    }

    private double stagePrize() {
        return TacticalPlanner.stagePrize(
                new TacticalPlanner.Context(game(), nekro()), styxTile(), game().getNeutral());
    }

    @Test
    void theWinningPointIsPricedAtTheGameWinValue() {
        fracture.board.test.points(nekro(), 9);

        assertThat(FracturePrize.point(game(), nekro(), styx())).isEqualTo(ScoringStakes.WIN_VALUE);

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_WIN_POINT));
        assertThat(FracturePrize.point(game(), nekro(), styx())).isEqualTo(ObjectiveValue.VICTORY_POINT_VALUE);
    }

    @Test
    void aPointThatDoesNotWinKeepsItsFlatPrice() {
        fracture.board.test.points(nekro(), 4);

        assertThat(FracturePrize.point(game(), nekro(), styx())).isEqualTo(ObjectiveValue.VICTORY_POINT_VALUE);
    }

    @Test
    void theStyxPrizeRisesForASeatOnePointShort() {
        fracture.board.test.points(nekro(), 9);
        double winning = stagePrize();

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_WIN_POINT));
        double flat = stagePrize();

        assertThat(winning - flat)
                .isCloseTo(ScoringStakes.WIN_VALUE - ObjectiveValue.VICTORY_POINT_VALUE, within(1e-9));
    }

    private static org.assertj.core.data.Offset<Double> within(double offset) {
        return org.assertj.core.data.Offset.offset(offset);
    }
}
