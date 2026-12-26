package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.l1z1x.HarrowRules;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// The strike planner counts L1Z1X Harrow: the dreadnoughts that come along roll their bombardment after every round
// of the ground combat, so a landing too weak on its own is planned once they are overhead.
class StrikeHarrowTest extends BaseTi4Test {

    private static final String HOME_PLANET = "mordaiii";
    private static final double LAND_MIN_WIN = 0.5;

    private DefenseScenario board;
    private Tile target;

    @BeforeEach
    void setUp() {
        board = new DefenseScenario();
        board.test.nekro.setFleetCC(10);
        target = board.test.place("26", board.otherNeighbourOfHome());
        board.sardakk.addPlanet("lodor");
        board.test.units(target, "lodor", board.sardakk, UnitType.Infantry, 4);
    }

    private StrikeEstimate estimate() {
        return estimate(1, 3);
    }

    private StrikeEstimate estimate(int carriers, int infantry) {
        List<UnitMove> moves = List.of(
                new UnitMove(AiTestGame.HOME, "space", UnitType.Carrier, carriers),
                new UnitMove(AiTestGame.HOME, "space", UnitType.Dreadnought, 2),
                new UnitMove(AiTestGame.HOME, HOME_PLANET, UnitType.Infantry, infantry));
        StrikeRules rules = new StrikeRules(false, LAND_MIN_WIN, true, false);
        Strike strike = Strike.of(board.test.nekro, target, board.sardakk, List.of(board.home), moves, rules);
        return StrikeEvaluator.estimate(board.test.game, board.test.nekro, strike);
    }

    @Test
    void aDreadnoughtSupportedInvasionBelowTheThresholdIsPlannedWithHarrow() {
        StrikeEstimate plain = estimate();
        board.test.nekro.addAbility(HarrowRules.ABILITY);
        StrikeEstimate harrowed = estimate();

        assertThat(plain.groundWins().get("lodor")).isLessThan(LAND_MIN_WIN);
        assertThat(plain.landings()).doesNotContainKey("lodor");
        assertThat(harrowed.groundWins().get("lodor")).isGreaterThanOrEqualTo(LAND_MIN_WIN);
        assertThat(harrowed.landings()).containsKey("lodor");
    }

    @Test
    void flagOffPlansAsBefore() {
        StrikeEstimate plain = estimate();
        board.test.nekro.addAbility(HarrowRules.ABILITY);
        AiExperiments.disable(board.test.nekro, EnumSet.of(Experiment.FACTION_AUDIT_FIXES));
        StrikeEstimate flagOff = estimate();

        assertThat(flagOff.groundWins()).isEqualTo(plain.groundWins());
        assertThat(flagOff.landings()).isEqualTo(plain.landings());
    }

    // The whole fleet waits at home; without Harrow the planner finds no tactical action worth taking.
    private Optional<TacticalPlan> best() {
        board.test.units(board.home, "space", board.test.nekro, UnitType.Carrier, 1);
        board.test.units(board.home, "space", board.test.nekro, UnitType.Dreadnought, 2);
        board.test.units(board.home, HOME_PLANET, board.test.nekro, UnitType.Infantry, 4);
        return TacticalPlanner.best(board.test.game, board.test.nekro);
    }

    @Test
    void thePlannerAttacksOnlyWithHarrow() {
        assertThat(best()).isEmpty();

        setUp();
        board.test.nekro.addAbility(HarrowRules.ABILITY);

        TacticalPlan plan = best().orElseThrow();
        assertThat(plan.kind()).isEqualTo(TacticalPlan.Kind.ATTACK);
        assertThat(plan.target()).isEqualTo(target.getPosition());
        assertThat(plan.landings()).containsKey("lodor");
    }

    @Test
    void thePlannerWithTheFlagOffStaysHome() {
        board.test.nekro.addAbility(HarrowRules.ABILITY);
        AiExperiments.disable(board.test.nekro, EnumSet.of(Experiment.FACTION_AUDIT_FIXES));

        assertThat(best()).isEmpty();
    }

    // Harrow I: the Planetary Shield of a PDS on the planet stops it, so the planner counts no Harrow there.
    @Test
    void aPlanetaryShieldBlocksHarrowInThePlanner() {
        board.test.units(target, "lodor", board.sardakk, UnitType.Pds, 1);
        StrikeEstimate plain = estimate();
        board.test.nekro.addAbility(HarrowRules.ABILITY);

        assertThat(estimate().groundWins()).isEqualTo(plain.groundWins());
    }

    // An unlocked 2RAM ignores the Planetary Shield for every bombardment of the seat, Harrow included.
    @Test
    void twoRamLiftsTheShieldInThePlanner() {
        board.test.units(target, "lodor", board.sardakk, UnitType.Pds, 1);
        board.test.nekro.addLeader("l1z1xcommander");
        board.test.nekro.getLeader("l1z1xcommander").orElseThrow().setLocked(false);
        StrikeEstimate plain = estimate();
        board.test.nekro.addAbility(HarrowRules.ABILITY);

        assertThat(estimate().groundWins().get("lodor"))
                .isGreaterThan(plain.groundWins().get("lodor") + 0.1);
    }

    // The engine bombards one planet per Harrow, the first defended one it can bombard, so only that landing gains.
    @Test
    void onlyThePlanetTheEngineBombardsGainsHarrow() {
        List<String> planets = List.of("starpoint", "newalbion");
        target = board.test.place("27", target.getPosition());
        for (String planet : planets) {
            board.sardakk.addPlanet(planet);
            board.test.units(target, planet, board.sardakk, UnitType.Infantry, 2);
        }
        StrikeEstimate plain = estimate(2, 8);
        board.test.nekro.addAbility(HarrowRules.ABILITY);
        StrikeEstimate harrowed = estimate(2, 8);

        assertThat(plain.groundWins()).containsKeys("starpoint", "newalbion");
        long gained = planets.stream()
                .filter(planet ->
                        harrowed.groundWins().get(planet) > plain.groundWins().get(planet) + 1e-9)
                .count();
        assertThat(gained).isEqualTo(1);
    }
}
