package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.strategy.CardValueScale;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;
import ti4.testUtils.BaseTi4Test;

// FAILED_STRIKE_COSTS: a strike that can lose its space combat also pays for rebuilding and bringing back what it
// loses, wastes the activation's command token, and values a combat secret only for what scoring it now gains over
// trying again later. Modelled on Sardakk in seed 20261127: one loaded carrier against one defending carrier in a
// rival's home system, for Darken the Skies.
class FailedStrikeCostsTest extends BaseTi4Test {

    private static final String HOME = DefenseScenario.SARDAKK_HOME_POSITION;

    private final DefenseScenario board = new DefenseScenario();

    private Player nekro() {
        return board.test.nekro;
    }

    private Player sardakk() {
        return board.sardakk;
    }

    private String nextToSardakkHome() {
        List<String> skip = List.of(AiTestGame.HOME);
        return MapPositionMapper.getAdjacentTilePositions(HOME).stream()
                .filter(position -> !"x".equals(position))
                .filter(position -> !skip.contains(position) && board.test.game.getTileByPosition(position) == null)
                .findFirst()
                .orElseThrow();
    }

    private void loneLoadedCarrier() {
        Tile launch = board.test.place("47", nextToSardakkHome());
        board.test.units(launch, "space", nekro(), UnitType.Carrier, 1);
        board.test.units(launch, "space", nekro(), UnitType.Infantry, 4);
        Tile sardakkHome = board.test.game.getTileByPosition(HOME);
        board.test.units(sardakkHome, "space", sardakk(), UnitType.Carrier, 1);
        board.test.units(sardakkHome, "quinarra", sardakk(), UnitType.Infantry, 1);
    }

    private StrikeValue breakdown() {
        return TacticalPlanner.explainAttack(board.test.game, nekro(), HOME).orElseThrow();
    }

    private StrikeValue breakdownWithoutTheExperiment() {
        AiExperiments.disable(nekro(), Set.of(Experiment.FAILED_STRIKE_COSTS));
        try {
            return breakdown();
        } finally {
            AiExperiments.enable(nekro(), Set.of(Experiment.FAILED_STRIKE_COSTS));
        }
    }

    @Test
    void aCoinFlipStrikePaysForTheTokenAndTheRebuild() {
        loneLoadedCarrier();

        StrikeValue priced = breakdown();
        StrikeValue plain = breakdownWithoutTheExperiment();

        // At least the wasted token on the losing share, plus the rebuild of the carrier and its cargo.
        assertThat(priced.losses()).isGreaterThan(plain.losses() + 0.2 * CardValueScale.HELD_TOKEN);
        assertThat(priced.score()).isLessThan(plain.score());
    }

    @Test
    void aSecretThatCanWaitIsWorthLessOnACoinFlip() {
        loneLoadedCarrier();
        nekro().setSecret("dts");

        StrikeValue priced = breakdown();
        StrikeValue plain = breakdownWithoutTheExperiment();

        assertThat(plain.existing()).isPositive();
        assertThat(priced.existing()).isLessThan(plain.existing());
    }

    @Test
    void anUncontestedLandingCostsNothingMore() {
        Tile launch = board.test.place("47", nextToSardakkHome());
        board.test.units(launch, "space", nekro(), UnitType.Carrier, 1);
        board.test.units(launch, "space", nekro(), UnitType.Dreadnought, 1);
        board.test.units(launch, "space", nekro(), UnitType.Infantry, 4);
        board.test.units(board.test.game.getTileByPosition(HOME), "quinarra", sardakk(), UnitType.Infantry, 1);

        StrikeValue priced = breakdown();
        StrikeValue plain = breakdownWithoutTheExperiment();

        assertThat(priced.losses()).isEqualTo(plain.losses());
    }
}
