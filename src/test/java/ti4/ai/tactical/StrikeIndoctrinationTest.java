package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// The strike planner counts Yin Indoctrination (YIN_STYX): at the start of the ground combat the invader pays 2
// influence to replace one defending infantry with one of its own, so 3 infantry against 3 neutral infantry is a
// much better bet. The seat here is the Nekro test seat given the ability; it has no Yin mech, so the replacement is
// an infantry. Its home (Mordai II) has no influence, so trade goods pay.
class StrikeIndoctrinationTest extends BaseTi4Test {

    private static final String INDOCTRINATION = "indoctrination";
    private static final String HOME_PLANET = "mordaiii";
    private static final String LODOR = "lodor";

    private DefenseScenario board;
    private Tile target;
    private Player neutral;

    @BeforeEach
    void setUp() {
        board = new DefenseScenario();
        board.test.nekro.setFleetCC(10);
        target = board.test.place("26", board.otherNeighbourOfHome());
        neutral = board.test.game.getNeutral();
        neutral.addPlanet(LODOR);
        board.test.units(target, LODOR, neutral, UnitType.Infantry, 3);
        board.test.nekro.setTg(4);
    }

    private double groundWin() {
        List<UnitMove> moves = List.of(
                new UnitMove(AiTestGame.HOME, "space", UnitType.Carrier, 1),
                new UnitMove(AiTestGame.HOME, "space", UnitType.Dreadnought, 1),
                new UnitMove(AiTestGame.HOME, HOME_PLANET, UnitType.Infantry, 3));
        StrikeRules rules = new StrikeRules(false, 0.5, true, false);
        Strike strike = Strike.of(board.test.nekro, target, neutral, List.of(board.home), moves, rules);
        return StrikeEvaluator.estimate(board.test.game, board.test.nekro, strike)
                .groundWins()
                .getOrDefault(LODOR, 0.0);
    }

    @Test
    void indoctrinationRaisesTheOddsAgainstNeutralInfantry() {
        double plain = groundWin();
        board.test.nekro.addAbility(INDOCTRINATION);

        assertThat(groundWin()).isGreaterThan(plain + 0.1);
    }

    @Test
    void flagOffLeavesTheOddsAlone() {
        double plain = groundWin();
        board.test.nekro.addAbility(INDOCTRINATION);
        AiExperiments.disable(board.test.nekro, EnumSet.of(Experiment.YIN_STYX));

        assertThat(groundWin()).isEqualTo(plain);
    }

    // No trade goods and no influence: Indoctrination cannot be paid, so the odds stay as they were.
    @Test
    void aBrokeSeatCannotIndoctrinate() {
        board.test.nekro.setTg(0);
        double plain = groundWin();
        board.test.nekro.addAbility(INDOCTRINATION);

        assertThat(groundWin()).isEqualTo(plain);
    }
}
