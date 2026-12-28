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
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;
import ti4.testUtils.BaseTi4Test;

// Capacity is only worth moving when it carries something. A carrier that arrives empty is wasted unless it goes
// somewhere to pick units up.
class CapacityUseTest extends BaseTi4Test {

    private static final String HOME_PLANET = "mordaiii";

    private final DefenseScenario board = new DefenseScenario();

    @BeforeEach
    void setUp() {
        board.test
                .game
                .getRealPlayers()
                .forEach(seat -> AiExperiments.enable(
                        seat, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION)));
    }

    private Player nekro() {
        return board.test.nekro;
    }

    private Optional<TacticalPlan> best() {
        return TacticalPlanner.best(board.test.game, nekro());
    }

    private static boolean carriesNothing(TacticalPlan plan) {
        return plan.moves().stream()
                .noneMatch(move -> move.type() == UnitType.Infantry
                        || move.type() == UnitType.Mech
                        || move.type() == UnitType.Fighter);
    }

    private static boolean movesACarrier(TacticalPlan plan) {
        return plan.moves().stream().anyMatch(move -> move.type() == UnitType.Carrier);
    }

    private static boolean movesOnlyCarriers(TacticalPlan plan) {
        return plan.moves().stream().allMatch(move -> move.type() == UnitType.Carrier);
    }

    private static List<UnitMove> carrierFrom(String origin) {
        return List.of(new UnitMove(origin, "space", UnitType.Carrier, 1));
    }

    private String emptySystemBeside(String position, String... excluded) {
        List<String> skip = List.of(excluded);
        return MapPositionMapper.getAdjacentTilePositions(position).stream()
                .filter(candidate -> !"x".equals(candidate)
                        && !skip.contains(candidate)
                        && board.test.game.getTileByPosition(candidate) == null)
                .findFirst()
                .orElseThrow();
    }

    private void controlSeat() {
        AiExperiments.disable(nekro(), EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
    }

    private void solAdvancedCarrierII() {
        nekro().removeOwnedUnitByID("carrier");
        nekro().addOwnedUnitByID("sol_carrier2");
    }

    // Any moving ship with capacity can ferry ground forces (a dreadnought, a war sun, the flagship), but only a
    // carrier is a dedicated carrier whose empty trip is penalised. A Nekro cruiser and destroyer have no capacity.
    @Test
    void anyShipWithCapacityFerriesButOnlyCarriersAreDedicated() {
        nekro().addOwnedUnitByID("warsun");
        for (UnitType type : List.of(UnitType.Carrier, UnitType.Dreadnought, UnitType.Warsun, UnitType.Flagship)) {
            assertThat(CapacityUse.canFerry(nekro(), type)).as(type.name()).isTrue();
        }
        assertThat(CapacityUse.canFerry(nekro(), UnitType.Cruiser)).isFalse();
        assertThat(CapacityUse.canFerry(nekro(), UnitType.Destroyer)).isFalse();
        assertThat(CapacityUse.canFerry(nekro(), UnitType.Spacedock)).isFalse();

        assertThat(CapacityUse.dedicatedCarrier(nekro(), UnitType.Carrier)).isTrue();
        for (UnitType type : List.of(UnitType.Dreadnought, UnitType.Warsun, UnitType.Flagship, UnitType.Cruiser)) {
            assertThat(CapacityUse.dedicatedCarrier(nekro(), type))
                    .as(type.name())
                    .isFalse();
        }
    }

    // Without CAPACITY_TRANSPORT and CAPACITY_PRODUCTION the old rule holds for both: a hauler is a ship of capacity 3
    // or more without sustain.
    @Test
    void controlSeatKeepsTheOldHaulerRule() {
        controlSeat();
        nekro().addOwnedUnitByID("warsun");

        assertThat(CapacityUse.canFerry(nekro(), UnitType.Carrier)).isTrue();
        assertThat(CapacityUse.dedicatedCarrier(nekro(), UnitType.Carrier)).isTrue();
        for (UnitType type : List.of(UnitType.Dreadnought, UnitType.Warsun, UnitType.Flagship)) {
            assertThat(CapacityUse.canFerry(nekro(), type)).as(type.name()).isFalse();
            assertThat(CapacityUse.dedicatedCarrier(nekro(), type))
                    .as(type.name())
                    .isFalse();
        }
    }

    // Sol's Advanced Carrier II sustains damage but is still a carrier: it ferries, and an empty trip is penalised.
    // The old rule skipped it because of sustain.
    @Test
    void solAdvancedCarrierIIIsACarrier() {
        solAdvancedCarrierII();

        assertThat(CapacityUse.canFerry(nekro(), UnitType.Carrier)).isTrue();
        assertThat(CapacityUse.emptyHaulerPenalty(nekro(), carrierFrom("301")))
                .isEqualTo(CapacityUse.EMPTY_SLOT_VALUE * 8);

        controlSeat();
        assertThat(CapacityUse.canFerry(nekro(), UnitType.Carrier)).isFalse();
        assertThat(CapacityUse.emptyHaulerPenalty(nekro(), carrierFrom("301"))).isZero();
    }

    // A war sun moving alone and empty is a warship move, not a wasted carrier.
    @Test
    void aWarSunMovingEmptyIsNotPenalised() {
        nekro().addOwnedUnitByID("warsun");
        List<UnitMove> warSun = List.of(new UnitMove("301", "space", UnitType.Warsun, 1));

        assertThat(CapacityUse.emptyHaulerPenalty(nekro(), warSun)).isZero();
        assertThat(CapacityUse.loneHaulerPenalty(nekro(), warSun)).isZero();
    }

    // Opening holds treat any moving ship with capacity as a transport; the control seat only a carrier.
    @Test
    void anyShipWithCapacityOpensAsATransport() {
        assertThat(TacticalPlanner.opensAsTransport(nekro(), UnitType.Carrier)).isTrue();
        assertThat(TacticalPlanner.opensAsTransport(nekro(), UnitType.Dreadnought))
                .isTrue();
        assertThat(TacticalPlanner.opensAsTransport(nekro(), UnitType.Destroyer))
                .isFalse();

        controlSeat();
        assertThat(TacticalPlanner.opensAsTransport(nekro(), UnitType.Carrier)).isTrue();
        assertThat(TacticalPlanner.opensAsTransport(nekro(), UnitType.Dreadnought))
                .isFalse();
    }

    private Tile warSunAwayWithInfantryAtHome(int infantry) {
        nekro().addOwnedUnitByID("warsun");
        board.test.units(board.home, HOME_PLANET, nekro(), UnitType.Infantry, infantry);
        board.test.nekro.exhaustPlanet(HOME_PLANET);
        Tile away = board.test.place("49", emptySystemBeside(AiTestGame.HOME, board.stagingPosition));
        board.test.units(away, "space", nekro(), UnitType.Warsun, 1);
        return away;
    }

    private Optional<TacticalPlan> pickupAtHome() {
        return TacticalPlanner.forTarget(board.test.game, nekro(), AiTestGame.HOME)
                .filter(plan -> plan.kind() == Kind.PICKUP);
    }

    // Infantry wait at the dock and the only ship with room is a war sun one system away: it is sent for them. The
    // control seat never used a war sun to pick up.
    @Test
    void aWarSunIsSentToPickUpWaitingInfantry() {
        Tile away = warSunAwayWithInfantryAtHome(4);

        TacticalPlan plan = pickupAtHome().orElseThrow();
        assertThat(plan.moves()).containsExactly(new UnitMove(away.getPosition(), "space", UnitType.Warsun, 1));

        controlSeat();
        assertThat(pickupAtHome()).isEmpty();
    }

    // Damage does not reduce capacity: a damaged war sun still makes the pickup.
    @Test
    void aDamagedWarSunStillPicksUp() {
        Tile away = warSunAwayWithInfantryAtHome(4);
        away.addUnitDamage("space", Units.getUnitKey(UnitType.Warsun, nekro().getColor()), 1);

        assertThat(pickupAtHome()).isPresent();
    }

    // Five infantry wait; one war sun (capacity 6) carries them all, three dreadnoughts (capacity 1 each) do not. The
    // pickup sends the single war sun rather than a stack of dreadnoughts plus the war sun.
    @Test
    void thePickupPrefersFewerShips() {
        Tile away = warSunAwayWithInfantryAtHome(5);
        board.test.units(away, "space", nekro(), UnitType.Dreadnought, 3);

        TacticalPlan plan = pickupAtHome().orElseThrow();

        assertThat(plan.moves()).containsExactly(new UnitMove(away.getPosition(), "space", UnitType.Warsun, 1));
    }

    // Two carriers and one infantry: the first carrier is in use, so only the second is wasted. A carrier with room
    // to spare but something aboard is not penalised, because there was nothing more to carry.
    @Test
    void onlyACarrierWithNothingAboardIsPenalised() {
        int capacity = ti4.ai.eval.BoardView.capacity(nekro(), UnitType.Carrier);
        List<UnitMove> twoCarriersOneInfantry = List.of(
                new UnitMove("301", "space", UnitType.Carrier, 2), new UnitMove("301", "space", UnitType.Infantry, 1));

        assertThat(CapacityUse.emptyHaulerPenalty(nekro(), twoCarriersOneInfantry))
                .isEqualTo(CapacityUse.EMPTY_SLOT_VALUE * capacity);
        assertThat(CapacityUse.emptyHaulerPenalty(nekro(), carrierFrom("301")))
                .isEqualTo(CapacityUse.EMPTY_SLOT_VALUE * capacity);
        assertThat(CapacityUse.emptyHaulerPenalty(
                        nekro(),
                        List.of(
                                new UnitMove("301", "space", UnitType.Carrier, 1),
                                new UnitMove("301", "space", UnitType.Infantry, 1))))
                .isZero();
    }

    // A carrier among warships is a fleet member and is not penalised; only a hauler moving with no other ship is.
    @Test
    void aCarrierInsideAFleetIsNotALoneHauler() {
        List<UnitMove> fleet = List.of(
                new UnitMove("301", "space", UnitType.Carrier, 1), new UnitMove("301", "space", UnitType.Cruiser, 2));

        assertThat(CapacityUse.loneHaulerPenalty(nekro(), fleet)).isZero();
        assertThat(CapacityUse.loneHaulerPenalty(nekro(), carrierFrom("301"))).isPositive();
    }

    // The reported bug: with a presence objective out ("Deep Space": units in systems without planets) the cheapest
    // progress was to send the only ship in reach, a carrier with nothing aboard, to stand in an empty system. Nothing
    // is gained by the carrier being there that a ship without capacity could not do, and it leaves the dock.
    @Test
    void doesNotSendALoneEmptyCarrierToStandInAnEmptySystem() {
        board.reveal("deep_space");
        board.test.units(board.home, "space", nekro(), UnitType.Carrier, 1);

        assertThat(best().filter(CapacityUseTest::carriesNothing).filter(CapacityUseTest::movesACarrier))
                .isEmpty();
        assertThat(TacticalPlanner.ranked(board.test.game, nekro()))
                .noneMatch(plan -> carriesNothing(plan) && movesACarrier(plan));
    }

    // The same objective still gets its ship when one without capacity is there to send: positioning to be present is
    // an intentional empty move, it just is not made by the carrier.
    @Test
    void positionsAShipWithoutCapacityForAPresenceObjective() {
        board.reveal("deep_space");
        board.test.units(board.home, "space", nekro(), UnitType.Carrier, 1);
        board.test.units(board.home, "space", nekro(), UnitType.Destroyer, 1);

        TacticalPlan plan = best().orElseThrow();

        assertThat(plan.kind()).isEqualTo(Kind.POSITION);
        assertThat(plan.moves()).containsExactly(new UnitMove(AiTestGame.HOME, "space", UnitType.Destroyer, 1));
    }

    // An empty carrier still moves when what it achieves is worth a point: two other empty systems already hold our
    // ships, and the carrier is the only ship that can reach a third, which completes the objective.
    @Test
    void sendsAnEmptyCarrierWhenItCompletesAnObjective() {
        board.reveal("deep_space");
        String second = board.otherNeighbourOfHome();
        board.test.place("48", second);
        String third = emptySystemBeside(AiTestGame.HOME, board.stagingPosition, second);
        board.test.place("49", third);
        board.test.units(board.staging, "space", nekro(), UnitType.Destroyer, 1);
        board.test.units(board.test.game.getTileByPosition(second), "space", nekro(), UnitType.Destroyer, 1);
        board.test.units(board.home, "space", nekro(), UnitType.Carrier, 1);

        TacticalPlan plan = best().orElseThrow();

        assertThat(plan.kind()).isEqualTo(Kind.POSITION);
        assertThat(plan.target()).isEqualTo(third);
        assertThat(plan.moves()).containsExactly(new UnitMove(AiTestGame.HOME, "space", UnitType.Carrier, 1));
    }

    // Infantry wait at the dock with no ship at home to carry them; the carrier that delivered the last ones is two
    // systems away. Sending it back to the dock is how its capacity gets used next time.
    @Test
    void sendsACarrierBackToTheDockWhereInfantryWait() {
        board.test.units(board.home, HOME_PLANET, nekro(), UnitType.Infantry, 4);
        board.test.nekro.exhaustPlanet(HOME_PLANET);
        Tile away = board.test.place("49", emptySystemBeside(AiTestGame.HOME, board.stagingPosition));
        board.test.units(away, "space", nekro(), UnitType.Carrier, 1);

        TacticalPlan plan = TacticalPlanner.forTarget(board.test.game, nekro(), AiTestGame.HOME)
                .orElseThrow();

        assertThat(plan.kind()).isEqualTo(Kind.PICKUP);
        assertThat(plan.target()).isEqualTo(AiTestGame.HOME);
        assertThat(plan.moves()).isEqualTo(carrierFrom(away.getPosition()));
        assertThat(plan.score()).isPositive();
    }

    // Newly built units sit in the dock's space area. A carrier elsewhere is sent for them.
    @Test
    void collectsUnitsBuiltInTheDockSpaceArea() {
        board.test.units(board.home, "space", nekro(), UnitType.Infantry, 3);
        board.test.nekro.exhaustPlanet(HOME_PLANET);
        Tile away = board.test.place("49", emptySystemBeside(AiTestGame.HOME, board.stagingPosition));
        board.test.units(away, "space", nekro(), UnitType.Carrier, 1);

        TacticalPlan plan = TacticalPlanner.forTarget(board.test.game, nekro(), AiTestGame.HOME)
                .orElseThrow();

        assertThat(plan.kind()).isEqualTo(Kind.PICKUP);
        assertThat(plan.moves()).isEqualTo(carrierFrom(away.getPosition()));
    }

    // Home is exposed (one infantry against a raiding fleet) and a carrier one system away sits beside three infantry
    // on a planet of ours. Reinforcing home with the carrier alone would leave its capacity unused; the defence takes
    // the infantry along and lands them on the home planet.
    @Test
    void aCarrierDefendingHomeBringsGroundForcesAlong() {
        board.raidingFleet(1, 2, 4);
        board.reveal("conquer");
        board.test.units(board.home, HOME_PLANET, nekro(), UnitType.Infantry, 1);
        String awayPosition = board.otherNeighbourOfHome();
        Tile away = board.test.place("26", awayPosition);
        nekro().addPlanet("lodor");
        nekro().exhaustPlanet("lodor");
        board.test.units(away, "lodor", nekro(), UnitType.Infantry, 3);
        board.test.units(away, "space", nekro(), UnitType.Carrier, 1);
        nekro().exhaustPlanet(HOME_PLANET);
        nekro().setTg(0);

        TacticalPlan plan = best().orElseThrow();

        assertThat(plan.kind()).isEqualTo(Kind.DEFEND);
        assertThat(plan.target()).isEqualTo(AiTestGame.HOME);
        assertThat(plan.moves()).contains(new UnitMove(awayPosition, "space", UnitType.Carrier, 1));
        assertThat(plan.moves()).anyMatch(move -> "lodor".equals(move.holder()) && move.type() == UnitType.Infantry);
        assertThat(plan.landings()).containsKey(HOME_PLANET);
    }

    // Nothing waits at the dock: no reason to bring the carrier back.
    @Test
    void doesNotRecallACarrierWhenNothingIsWaiting() {
        board.test.nekro.exhaustPlanet(HOME_PLANET);
        Tile away = board.test.place("49", emptySystemBeside(AiTestGame.HOME, board.stagingPosition));
        board.test.units(away, "space", nekro(), UnitType.Carrier, 1);

        assertThat(TacticalPlanner.forTarget(board.test.game, nekro(), AiTestGame.HOME)
                        .filter(plan -> plan.kind() == Kind.PICKUP))
                .isEmpty();
    }

    // A carrier already at the dock carries what waits there, so a second carrier is not called in for it.
    @Test
    void doesNotRecallACarrierWhenOneIsAlreadyAtTheDock() {
        board.test.units(board.home, HOME_PLANET, nekro(), UnitType.Infantry, 3);
        board.test.units(board.home, "space", nekro(), UnitType.Carrier, 1);
        board.test.nekro.exhaustPlanet(HOME_PLANET);
        Tile away = board.test.place("49", emptySystemBeside(AiTestGame.HOME, board.stagingPosition));
        board.test.units(away, "space", nekro(), UnitType.Carrier, 1);

        assertThat(TacticalPlanner.forTarget(board.test.game, nekro(), AiTestGame.HOME)
                        .filter(plan -> plan.kind() == Kind.PICKUP))
                .isEmpty();
    }

    // A carrier that is itself needed to carry units where it stands does not leave them behind to fetch others.
    @Test
    void doesNotPullACarrierOffUnitsItIsCarrying() {
        board.test.units(board.home, HOME_PLANET, nekro(), UnitType.Infantry, 4);
        board.test.nekro.exhaustPlanet(HOME_PLANET);
        Tile away = board.test.place("49", emptySystemBeside(AiTestGame.HOME, board.stagingPosition));
        board.test.units(away, "space", nekro(), UnitType.Carrier, 1);
        board.test.units(away, "space", nekro(), UnitType.Infantry, 2);

        assertThat(TacticalPlanner.forTarget(board.test.game, nekro(), AiTestGame.HOME)
                        .filter(plan -> plan.kind() == Kind.PICKUP)
                        .filter(plan -> movesOnlyCarriers(plan) && carriesNothing(plan)))
                .isEmpty();
    }
}
