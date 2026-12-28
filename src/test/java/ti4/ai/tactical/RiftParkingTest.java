package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Offset.offset;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.eval.Departure;
import ti4.ai.eval.MoveEnablers;
import ti4.ai.eval.RiftRisk;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;
import ti4.testUtils.BaseTi4Test;

// RIFT_PARKING_COST: ships parked in a gravity rift must roll to leave it later (LRR 41.2), so a plan that parks them
// there pays for that roll now, and a fleet that leaves a rift is priced on what is expected to arrive instead of the
// chance that every rolling ship survives.
class RiftParkingTest extends BaseTi4Test {

    static final String RIFT = "41";
    private static final String CALM = "19";

    private AiTestGame test;
    private String middle;
    private String beyond;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setRound(3);
        test.nekroHome();
        middle = AiTestGame.neighbourOf(AiTestGame.HOME);
        beyond = MapPositionMapper.getAdjacentTilePositions(middle).stream()
                .filter(position -> !"x".equals(position) && !AiTestGame.HOME.equals(position))
                .filter(position -> !MapPositionMapper.getAdjacentTilePositions(AiTestGame.HOME)
                        .contains(position))
                .findFirst()
                .orElseThrow();
        test.place("26", beyond);
    }

    // The Letnev fleet from the recorded game: 2 destroyers, a cruiser, 2 carriers, a dreadnought, a fighter and five
    // infantry. Each unit is lost with 0.3, carried units with their carrier: 0.3 x (2 + 2 + 6 + 4 + 0.5 + 2.5) = 5.1.
    private List<UnitMove> letnevFleet(String origin) {
        return List.of(
                new UnitMove(origin, "space", UnitType.Destroyer, 2),
                new UnitMove(origin, "space", UnitType.Cruiser, 1),
                new UnitMove(origin, "space", UnitType.Carrier, 2),
                new UnitMove(origin, "space", UnitType.Dreadnought, 1),
                new UnitMove(origin, "space", UnitType.Fighter, 1),
                new UnitMove(origin, "space", UnitType.Infantry, 5));
    }

    private double parkingLoss(Tile destination, List<UnitMove> moves) {
        return RiftRisk.parkingLoss(
                test.game,
                test.nekro,
                destination,
                TacticalPlanner.departuresOf(moves),
                type -> TacticalPlanner.cost(test.nekro, type));
    }

    @Test
    void parkingTheLetnevFleetInARiftRisksFivePointOne() {
        Tile rift = test.place(RIFT, middle);

        assertThat(parkingLoss(rift, letnevFleet(AiTestGame.HOME))).isCloseTo(5.1, offset(1e-9));
    }

    @Test
    void parkingInACalmSystemOrWithNavSuiteRisksNothing() {
        Tile calm = test.place(CALM, middle);
        assertThat(parkingLoss(calm, letnevFleet(AiTestGame.HOME))).isZero();

        Tile rift = test.place(RIFT, middle);
        double withNavSuite = MoveEnablers.assuming(
                test.nekro, MoveEnablers.Enabler.NAV_SUITE, () -> parkingLoss(rift, letnevFleet(AiTestGame.HOME)));
        assertThat(withNavSuite).isZero();
    }

    // Ships already in the rift are not charged again for staying.
    @Test
    void shipsAlreadyInTheRiftAreNotChargedAgain() {
        Tile rift = test.place(RIFT, middle);

        assertThat(parkingLoss(rift, letnevFleet(middle))).isZero();
    }

    // A stage into the rift pays the whole later roll, a position half of it; with the experiment off neither pays.
    @Test
    void stagingIntoARiftPaysForTheLaterExitRoll() {
        test.place(RIFT, middle);
        TacticalPlanner.Context context = new TacticalPlanner.Context(test.game, test.nekro);
        TacticalPlan stage = new TacticalPlan(Kind.STAGE, middle, letnevFleet(AiTestGame.HOME), Map.of(), 10.0);
        TacticalPlan position = new TacticalPlan(Kind.POSITION, middle, letnevFleet(AiTestGame.HOME), Map.of(), 10.0);

        assertThat(TacticalPlanner.riftPriced(context, stage).score()).isCloseTo(10.0 - 5.1, offset(1e-9));
        assertThat(TacticalPlanner.riftPriced(context, position).score()).isCloseTo(10.0 - 0.5 * 5.1, offset(1e-9));

        AiExperiments.disable(test.nekro, Set.of(Experiment.RIFT_PARKING_COST));
        TacticalPlanner.Context off = new TacticalPlanner.Context(test.game, test.nekro);
        assertThat(TacticalPlanner.riftPriced(off, stage).score()).isEqualTo(10.0);
    }

    // Ground forces that land on a planet of the rift system stay there and never roll.
    @Test
    void landedGroundForcesAreLeftOutOfTheParkingCharge() {
        List<UnitMove> parked = TacticalPlanner.withoutLanded(letnevFleet(AiTestGame.HOME), Map.of("planet", 3));

        assertThat(parked).contains(new UnitMove(AiTestGame.HOME, "space", UnitType.Infantry, 2));
        assertThat(parked.stream()
                        .filter(move -> move.type() == UnitType.Infantry)
                        .mapToInt(UnitMove::count)
                        .sum())
                .isEqualTo(2);
    }

    // The recorded strike out of the rift was worth 22.02. Scaled by 0.7^6 for six rolling ships it fell below every
    // minimum and the fleet stayed parked for the rest of the game. Priced on the cost share expected to arrive (0.7
    // here, since every unit rolls or rides with a roller) it is 0.7 x 22.02 - 5.1, well above the neutral minimum.
    @Test
    void aStrongStrikeOutOfARiftStillClearsTheNeutralMinimum() {
        Tile rift = test.place(RIFT, middle);
        List<UnitMove> fleet = letnevFleet(middle);
        fleet.forEach(move -> test.units(rift, "space", test.nekro, move.type(), move.count()));
        Tile target = test.game.getTileByPosition(beyond);

        double priced = TacticalPlanner.riftPricedScore(
                new TacticalPlanner.Context(test.game, test.nekro), target, fleet, 22.02);

        assertThat(priced).isCloseTo(0.7 * 22.02 - 5.1, offset(1e-9));
        assertThat(priced).isGreaterThan(TacticalPlanner.NEUTRAL_ATTACK_MIN_SCORE);

        AiExperiments.disable(test.nekro, Set.of(Experiment.RIFT_PARKING_COST));
        double old = TacticalPlanner.riftPricedScore(
                new TacticalPlanner.Context(test.game, test.nekro), target, fleet, 22.02);
        assertThat(old).isLessThan(TacticalPlanner.NEUTRAL_ATTACK_MIN_SCORE);
    }

    @Test
    void aSingleRollerKeepsTheSameScaleAsBefore() {
        Tile rift = test.place(RIFT, middle);
        test.units(rift, "space", test.nekro, UnitType.Carrier, 1);
        List<Departure> departures = List.of(new Departure(middle, UnitType.Carrier, 1));

        assertThat(RiftRisk.arrivingShare(0.3 * 3, departures, type -> TacticalPlanner.cost(test.nekro, type)))
                .isCloseTo(RiftRisk.allArrive(1), offset(1e-9));
    }

    // Six rolling ships lose round(1.8) = 2. Each type's expected loss is 0.3 x count, so the two pairs (destroyers,
    // carriers) lose one each; the carrier goes before the destroyer because removal is conservative on ties. The lost
    // carrier's capacity (4) leaves 5 for 6 carried units, so one infantry is left behind.
    @Test
    void expectedSurvivorsDropTheLikeliestLossesAndTheirCargo() {
        Map<UnitType, Integer> ships = new EnumMap<>(UnitType.class);
        ships.put(UnitType.Destroyer, 2);
        ships.put(UnitType.Cruiser, 1);
        ships.put(UnitType.Carrier, 2);
        ships.put(UnitType.Dreadnought, 1);
        ships.put(UnitType.Fighter, 1);
        Map<UnitType, Integer> ground = Map.of(UnitType.Infantry, 5);

        RiftRisk.Survivors survivors =
                RiftRisk.expectedSurvivors(test.nekro, ships, ground, type -> TacticalPlanner.cost(test.nekro, type));

        assertThat(survivors.ships())
                .containsEntry(UnitType.Destroyer, 1)
                .containsEntry(UnitType.Cruiser, 1)
                .containsEntry(UnitType.Carrier, 1)
                .containsEntry(UnitType.Dreadnought, 1)
                .containsEntry(UnitType.Fighter, 1);
        assertThat(survivors.ground()).containsEntry(UnitType.Infantry, 4);
    }

    // The staging test's board: a neighbour about to win, its home two moves from the fleet (a carrier, a dreadnought
    // and four infantry), and an empty system between. The same gathering is scored once with a calm system between and
    // once with a gravity rift there. The rift stage pays for the later exit roll and its future strike counts only the
    // expected survivors, so the calm system wins. With the experiment off both are scored alike.
    @Test
    void stagingPrefersACalmSystemToARiftAtTheSameDistance() {
        DefenseScenario board = nearlyWinningNeighbour();
        String[] approach = approach(board);
        Tile launch = board.test.place("47", approach[0]);
        board.test.units(launch, "space", board.test.nekro, UnitType.Carrier, 1);
        board.test.units(launch, "space", board.test.nekro, UnitType.Dreadnought, 1);
        board.test.units(launch, "space", board.test.nekro, UnitType.Infantry, 4);
        Tile calm = board.test.place("48", approach[1]);
        Tile target = board.test.game.getTileByPosition(DefenseScenario.SARDAKK_HOME_POSITION);
        TacticalPlanner.Gathering gathering = TacticalPlanner.gather(
                        new TacticalPlanner.Context(board.test.game, board.test.nekro),
                        target,
                        calm,
                        TacticalPlanner.stageLead(board.sardakk))
                .orElseThrow();
        double calmStage = stageScore(board, target, gathering);

        Tile rift = board.test.place(RIFT, approach[1]);
        TacticalPlanner.Gathering intoRift =
                new TacticalPlanner.Gathering(rift, gathering.contributions(), gathering.cost(), gathering.counter());
        double riftStage = stageScore(board, target, intoRift);
        AiExperiments.disable(board.test.nekro, Set.of(Experiment.RIFT_PARKING_COST));
        double riftStageOff = stageScore(board, target, intoRift);

        assertThat(calmStage).isGreaterThan(riftStage);
        assertThat(riftStageOff).isCloseTo(calmStage, offset(1e-9));
    }

    // The future strike alone, without the parking charge: from the rift only the expected survivors (the carrier or
    // the dreadnought, round(0.3 x 2) = 1 lost) arrive, so the future is lower than from the calm system. The
    // last-round
    // gate is lifted so the board's nearly winning neighbour does not zero both futures.
    @Test
    void aFutureStrikeFromARiftCountsOnlyTheExpectedSurvivors() {
        DefenseScenario board = nearlyWinningNeighbour();
        AiExperiments.disable(board.test.nekro, Set.of(Experiment.LAST_ROUND_FUTURE));
        String[] approach = approach(board);
        Tile launch = board.test.place("47", approach[0]);
        board.test.units(launch, "space", board.test.nekro, UnitType.Carrier, 1);
        board.test.units(launch, "space", board.test.nekro, UnitType.Dreadnought, 1);
        board.test.units(launch, "space", board.test.nekro, UnitType.Infantry, 4);
        Tile calm = board.test.place("48", approach[1]);
        Tile target = board.test.game.getTileByPosition(DefenseScenario.SARDAKK_HOME_POSITION);
        TacticalPlanner.Gathering gathering = TacticalPlanner.gather(
                        new TacticalPlanner.Context(board.test.game, board.test.nekro),
                        target,
                        calm,
                        TacticalPlanner.stageLead(board.sardakk))
                .orElseThrow();
        double calmFuture = future(board, target, calm, gathering);

        Tile rift = board.test.place(RIFT, approach[1]);
        double riftFuture = future(board, target, rift, gathering);

        assertThat(calmFuture).isPositive();
        assertThat(riftFuture).isLessThan(calmFuture);
    }

    // One rolling ship rounds to no expected loss, so the lone survivor keeps the fleet whole but its strike is scaled
    // by the 0.7 survival share instead of being counted as certain.
    @Test
    void aLoneRollingShipKeepsTheSurvivalShare() {
        RiftRisk.Survivors survivors = RiftRisk.expectedSurvivors(
                test.nekro, Map.of(UnitType.Dreadnought, 1), Map.of(), type -> TacticalPlanner.cost(test.nekro, type));

        assertThat(survivors.ships()).containsEntry(UnitType.Dreadnought, 1);
        assertThat(survivors.share()).isEqualTo(RiftRisk.SURVIVAL);

        Map<UnitType, Integer> pair = Map.of(UnitType.Dreadnought, 1, UnitType.Carrier, 1);
        assertThat(RiftRisk.expectedSurvivors(
                                test.nekro, pair, Map.of(), type -> TacticalPlanner.cost(test.nekro, type))
                        .share())
                .isEqualTo(1.0);
    }

    private static double future(
            DefenseScenario board, Tile target, Tile staging, TacticalPlanner.Gathering gathering) {
        TacticalPlanner.Context context = new TacticalPlanner.Context(board.test.game, board.test.nekro);
        return TacticalPlanner.futureScore(
                context, target, board.sardakk, staging, gathering.ships(), gathering.cargo());
    }

    static DefenseScenario nearlyWinningNeighbour() {
        DefenseScenario board = new DefenseScenario();
        board.reveal("sway_council");
        board.sardakk.setTg(8);
        board.test.game.scorePublicObjective(board.sardakk.getUserID(), board.test.game.addCustomPO("Nearly there", 9));
        board.test.units(
                board.test.game.getTileByPosition(DefenseScenario.SARDAKK_HOME_POSITION),
                "quinarra",
                board.sardakk,
                UnitType.Infantry,
                3);
        return board;
    }

    private static double stageScore(DefenseScenario board, Tile target, TacticalPlanner.Gathering gathering) {
        TacticalPlanner.Context context = new TacticalPlanner.Context(board.test.game, board.test.nekro);
        return TacticalPlanner.stagePlan(context, target, board.sardakk, gathering)
                .map(TacticalPlan::score)
                .orElse(Double.NEGATIVE_INFINITY);
    }

    private static List<String> neighbours(String position) {
        return MapPositionMapper.getAdjacentTilePositions(position).stream()
                .filter(candidate -> !"x".equals(candidate))
                .toList();
    }

    // A free launch system two steps from the target and a free system between them.
    static String[] approach(DefenseScenario board) {
        String target = DefenseScenario.SARDAKK_HOME_POSITION;
        List<String> nearTarget = neighbours(target);
        for (String staging : nearTarget) {
            if (board.test.game.getTileByPosition(staging) != null) continue;
            for (String launch : neighbours(staging)) {
                boolean twoAway = !nearTarget.contains(launch) && !target.equals(launch);
                if (twoAway && board.test.game.getTileByPosition(launch) == null) {
                    return new String[] {launch, staging};
                }
            }
        }
        throw new IllegalStateException("no two-step approach to " + target);
    }
}
