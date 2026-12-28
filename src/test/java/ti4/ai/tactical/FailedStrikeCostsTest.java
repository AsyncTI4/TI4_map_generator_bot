package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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

// FAILED_STRIKE_COSTS: a strike that can lose its space combat pays a third of the units lost for rebuilding them and
// wastes the activation's command token, both on the losing share, and a combat secret also pays, on the losing
// share, for the chance to score it next round that the lost fleet would have had. Modelled on Sardakk in seed
// 20261127: one loaded carrier against one defending
// carrier in a
// rival's home system, for Darken the Skies.
class FailedStrikeCostsTest extends BaseTi4Test {

    private static final String HOME = DefenseScenario.SARDAKK_HOME_POSITION;

    private static final double SECRET = 8;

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

    private String launchPosition;

    private void loneLoadedCarrier() {
        launchPosition = nextToSardakkHome();
        Tile launch = board.test.place("47", launchPosition);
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

        StrikeEstimate estimate = strikeEstimate(1, 0);
        double token = (1 - estimate.spaceWin()) * CardValueScale.HELD_TOKEN;
        assertThat(token).isPositive();
        assertThat(estimate.failedLoss()).isPositive();
        assertThat(priced.losses()).isCloseTo(plain.losses() + token + estimate.failedLoss() / 3, within(1e-6));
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

    private Strike strike(int carriers, int dreadnoughts) {
        Map<UnitType, Integer> ships = new EnumMap<>(UnitType.class);
        if (carriers > 0) ships.put(UnitType.Carrier, carriers);
        if (dreadnoughts > 0) ships.put(UnitType.Dreadnought, dreadnoughts);
        return new Strike(
                board.test.game.getTileByPosition(HOME),
                sardakk(),
                List.of(),
                List.of(),
                ships,
                Map.of(),
                Map.of(UnitType.Infantry, 4),
                Map.of(),
                Map.of(),
                new StrikeRules(false, 0, true, true),
                Map.of());
    }

    private StrikeEstimate strikeEstimate(int carriers, int dreadnoughts) {
        return StrikeEvaluator.estimate(board.test.game, nekro(), strike(carriers, dreadnoughts));
    }

    private double secretValue(Strike strike) {
        LaterStrike later = new LaterStrike(board.test.game, nekro(), new DefenseOutlook(board.test.game, nekro()));
        double now = StrikeEvaluator.estimate(board.test.game, nekro(), strike).spaceWin();
        return later.secretValue(strike, now, SECRET, LaterStrike.SPACE_WON);
    }

    // Losing the only fleet in reach burns next round's chance too; with dreadnoughts in reserve it can be tried again.
    @Test
    void losingTheOnlyFleetCostsMoreOfTheSecretThanLosingOneWithReserves() {
        loneLoadedCarrier();
        double chanceNow = strikeEstimate(1, 0).spaceWin() * SECRET;
        double onlyFleet = secretValue(strike(1, 0));

        Tile launch = board.test.game.getTileByPosition(launchPosition);
        board.test.units(launch, "space", nekro(), UnitType.Dreadnought, 2);

        assertThat(onlyFleet).isLessThan(chanceNow);
        assertThat(secretValue(strike(1, 0))).isGreaterThan(onlyFleet);
    }

    // Only a failed strike burns the later chance, so a sure secret is never put off round after round.
    @Test
    void aSureSecretKeepsNearlyAllItsValue() {
        loneLoadedCarrier();

        double gain = secretValue(strike(1, 6));

        assertThat(strikeEstimate(1, 6).spaceWin()).isGreaterThan(0.95);
        assertThat(gain).isGreaterThan(0.9 * SECRET);
    }

    @Test
    void aSecretIsWorthNoMoreThanItsChanceAndNeverLessThanNothing() {
        loneLoadedCarrier();

        double now = strikeEstimate(1, 0).spaceWin() * SECRET;

        assertThat(secretValue(strike(1, 0))).isBetween(0.0, now);
    }
}
