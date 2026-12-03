package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.ProductionPlanner.BuildPlan;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// CAPACITY_TRANSPORT and CAPACITY_PRODUCTION in production: every capacity ship's room counts, not the number of
// carriers. Each case plans the same
// dock with the flag on and off. Mordai II gives the Nekro home dock production 6.
class CapacityUseProductionTest extends BaseTi4Test {

    private AiTestGame test;
    private Tile home;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setRound(4);
        home = test.nekroHome();
        test.nekro.setFleetCC(5);
        test.game
                .getRealPlayers()
                .forEach(seat -> AiExperiments.enable(
                        seat, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION)));
    }

    private BuildPlan plan() {
        return ProductionPlanner.plan(test.game, test.nekro, home);
    }

    private BuildPlan planWithoutCapacityUse() {
        AiExperiments.disable(test.nekro, Set.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        return plan();
    }

    // A war sun at home holds six ground forces, more than the dock can afford to send out. Without the flag no
    // carrier means "build one"; with it, the war sun carries the expansion to the one free system.
    @Test
    void aWarSunsRoomReplacesTheExpansionCarrier() {
        test.claimableSystemsBeside(AiTestGame.HOME, 1);
        test.nekro.addOwnedUnitByID("warsun");
        test.units(home, "space", test.nekro, UnitType.Warsun, 1);

        assertThat(plan().units(UnitType.Carrier)).isZero();
        assertThat(planWithoutCapacityUse().units(UnitType.Carrier)).isPositive();
    }

    // Room alone is not enough: a transport lands its ground forces in one system per tactical action and then sits
    // under the command token, so two free systems still want a second transport beside the war sun.
    @Test
    void eachClaimableSystemStillWantsItsOwnTransport() {
        test.claimableSystemsBeside(AiTestGame.HOME, 2);
        test.nekro.addOwnedUnitByID("warsun");
        test.units(home, "space", test.nekro, UnitType.Warsun, 1);

        assertThat(plan().units(UnitType.Carrier)).isEqualTo(1);
    }

    // Seven ground forces wait beside one carrier (capacity 4) and nothing says where they will go. The undetermined
    // room is split: half the carrier stays for ground forces, half for fighters, on top of the dock's own three.
    @Test
    void spareGroundForcesKeepOnlyTheGroundShareOfTheRoom() {
        test.nekro.setFleetCC(1);
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 5);
        test.units(home, "mordaiii", test.nekro, UnitType.Mech, 2);
        test.nekro.setTg(20);

        int carrier = BoardView.capacity(test.nekro, UnitType.Carrier);
        assertThat(plan().units(UnitType.Fighter)).isEqualTo(BoardView.DOCK_FIGHTER_ALLOWANCE + carrier / 2);
    }

    // Three carriers at home hold twelve and only two mechs wait to board. The spare infantry target grows past four
    // by the ground share of that room (six), not by all of it, so the six slots split between infantry and fighters.
    @Test
    void theSpareInfantryTargetGrowsByTheGroundShareOfTheRoom() {
        test.nekro.setFleetCC(3);
        test.units(home, "space", test.nekro, UnitType.Carrier, 3);
        test.units(home, "mordaiii", test.nekro, UnitType.Mech, 2);
        test.nekro.setTg(6);

        BuildPlan with = plan();
        BuildPlan without = planWithoutCapacityUse();

        assertThat(with.units(UnitType.Infantry)).isGreaterThan(without.units(UnitType.Infantry));
        assertThat(with.units(UnitType.Infantry)).isEqualTo(4);
        assertThat(with.units(UnitType.Fighter)).isEqualTo(2);
    }

    // An L1Z1X-like seat: two Super-Dreadnoughts (capacity 2 each) at the dock, four infantry already home and no
    // claimable system or waiting ground force to say what the room is for. Two seats stay for ground forces and two
    // go to fighters, so fighter room is five (three on the dock, two aboard). Two defensive mechs take two of the six
    // slots and the other four become fighters; the old all-ground rule gave fighters only the dock's three.
    @Test
    void capacityDreadnoughtsCarryABalanceWithoutAKnownGroundNeed() {
        superDreadnoughtsAtHome();

        BuildPlan plan = plan();

        assertThat(plan.units(UnitType.Fighter)).isEqualTo(BoardView.DOCK_FIGHTER_ALLOWANCE + 1);
        assertThat(plan.units(UnitType.Infantry)).isZero();
    }

    // The same seat with four free systems in reach: those landings are a known ground need, so ground forces keep
    // all four seats first and fighters get only the dock's three; the slot left over becomes an infantry.
    @Test
    void aKnownGroundNeedTakesTheRoomFirst() {
        superDreadnoughtsAtHome();
        test.claimableSystemsBeside(AiTestGame.HOME, 4);

        BuildPlan plan = plan();

        assertThat(plan.units(UnitType.Fighter)).isEqualTo(BoardView.DOCK_FIGHTER_ALLOWANCE);
        assertThat(plan.units(UnitType.Infantry)).isEqualTo(1);
    }

    // Three carriers at home (twelve seats) and three infantry on Lodor next door with no ship to carry them. Those
    // three are a known ground need and take their seats first; the other nine are split, five for ground forces and
    // four for fighters. The waiting infantry must be counted once: the room next door already nets them out, so the
    // infantry target is 3 + 5 - 3 = 5, not the 4 floor a second subtraction would leave.
    @Test
    void groundWaitingNextDoorIsCountedOnce() {
        test.nekro.setFleetCC(3);
        test.units(home, "space", test.nekro, UnitType.Carrier, 3);
        test.units(home, "mordaiii", test.nekro, UnitType.Mech, 2);
        Tile lodor = test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.nekro.addPlanet("lodor");
        test.units(lodor, "lodor", test.nekro, UnitType.Infantry, 3);
        test.nekro.setTg(20);

        BuildPlan plan = plan();

        assertThat(plan.units(UnitType.Infantry)).isEqualTo(3);
        assertThat(plan.units(UnitType.Fighter)).isEqualTo(3);
    }

    private void superDreadnoughtsAtHome() {
        test.nekro.removeOwnedUnitByID("dreadnought");
        test.nekro.addOwnedUnitByID("l1z1x_dreadnought");
        test.nekro.setFleetCC(2);
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 2);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 4);
        test.nekro.setTg(20);
    }
}
