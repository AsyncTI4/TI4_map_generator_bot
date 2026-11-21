package ti4.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.eval.ValueScale;
import ti4.ai.strategy.CardValueScale;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class BoardScoreTest extends BaseTi4Test {

    private static final BoardScore.Tolerance TIES = new BoardScore.Tolerance(0.25, 1.0);

    @Test
    void economyCountsTokensTradeGoodsUnitsAndTechnology() {
        AiTestGame test = new AiTestGame();
        Tile home = test.nekroHome();
        test.nekro.setTacticalCC(3);
        test.nekro.setFleetCC(3);
        test.nekro.setStrategicCC(2);
        test.nekro.setTg(4);
        test.nekro.setTechs(new ArrayList<>(List.of("dd", "aa")));
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 1);
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "space", test.nekro, UnitType.Cruiser, 1);
        home.getSpaceUnitHolder()
                .addDamagedUnit(ti4.helpers.Units.getUnitKey(UnitType.Cruiser, test.nekro.getColor()), 1);
        ti4.game.Planet mordai = test.game.getUnitHolderFromPlanet("mordaiii");
        // nekroHome puts a space dock on Mordai II (4 resources by the structure value); the dreadnought costs 4, the
        // carrier 3 and the damaged cruiser half of 2. Mordai II counts as the better of its resources and influence.
        double expected = 8 * CardValueScale.HELD_TOKEN
                + 4 * ValueScale.TRADE_GOOD
                + 2 * BoardScore.TECHNOLOGY
                + (BoardScore.SPACE_DOCK_RESOURCES + 4 + 3 + 1) * ValueScale.RESOURCE
                + Math.max(mordai.getResources(), mordai.getInfluence()) * ValueScale.RESOURCE;

        assertThat(BoardScore.economy(test.game, test.nekro)).isCloseTo(expected, within(0.01));
    }

    @Test
    void withoutTieBandsTheHighestValueWins() {
        Map<String, BoardScore> options = Map.of(
                "a", new BoardScore(1, 40, 0, 50),
                "b", new BoardScore(1, 40.1, 0, 50));

        assertThat(BoardScore.rank(List.copyOf(options.keySet()), options::get, new BoardScore.Tolerance(0, 0)))
                .containsExactly("b", "a");
    }

    @Test
    void pointsComeBeforeEconomyAndEconomyBeforeRivals() {
        Map<String, BoardScore> options = Map.of(
                "rich", new BoardScore(0, 60, 0, 30),
                "scores", new BoardScore(1, 40, 1, 50),
                "scoresAndRich", new BoardScore(1.1, 45, 1, 50),
                "scoresRivalsPoor", new BoardScore(1, 44.5, 0.5, 50));

        List<String> ranked = BoardScore.rank(List.copyOf(options.keySet()), options::get, TIES);

        // scoresAndRich and scoresRivalsPoor tie on points (within 0.25) and on economy (within 1.0); fewer rival
        // points decides. scores is 4 economy behind, and rich scores nothing.
        assertThat(ranked).containsExactly("scoresRivalsPoor", "scoresAndRich", "scores", "rich");
    }

    @Test
    void rivalEconomyBreaksTheLastTie() {
        Map<String, BoardScore> options = Map.of(
                "rivalsRich", new BoardScore(1, 40, 0, 60),
                "rivalsPoor", new BoardScore(1, 40.5, 0.1, 50));

        assertThat(BoardScore.rank(List.copyOf(options.keySet()), options::get, TIES))
                .containsExactly("rivalsPoor", "rivalsRich");
    }
}
