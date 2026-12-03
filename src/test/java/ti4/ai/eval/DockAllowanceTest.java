package ti4.ai.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// A space dock lets up to 3 fighters in its system stay without capacity (unit card); the Vuil'Raith Dimensional Tear
// holds 6 (12 upgraded); Saar's Floating Factory has a plain capacity of 4/5 in the space area. The engine's
// ButtonHelper.checkFleetAndCapacity applies the same numbers, per dock, once movement is over.
class DockAllowanceTest extends BaseTi4Test {

    private static final ToDoubleFunction<UnitType> COST = type -> switch (type) {
        case Dreadnought -> 4;
        case Carrier, Cruiser -> 3;
        case Infantry, Fighter -> 0.5;
        default -> 1;
    };

    private static void capacityUseOn(AiTestGame test) {
        AiExperiments.enable(test.nekro, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        AiExperiments.enable(test.sol, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
    }

    // The Dimensional Tear has no capacity value on its unit model, so reading the model alone gave Vuil'Raith 0.
    @Test
    void dimensionalTearHoldsSixAndTwelve() {
        AiTestGame test = new AiTestGame();
        capacityUseOn(test);
        Player cabal = test.addSeat("300000000000000003", "cabal", "red");
        AiExperiments.enable(cabal, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        Tile home = test.place("08", AiTestGame.HOME);
        test.units(home, "mordaiii", cabal, UnitType.Spacedock, 1);

        assertThat(BoardView.dockCapacity(cabal, home)).isEqualTo(6);
        assertThat(FighterWings.dockAllowance(cabal, home)).isEqualTo(6);

        cabal.removeOwnedUnitByID("cabal_spacedock");
        cabal.addOwnedUnitByID("cabal_spacedock2");
        assertThat(FighterWings.dockAllowance(cabal, home)).isEqualTo(12);

        AiExperiments.disable(cabal, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        assertThat(FighterWings.dockAllowance(cabal, home)).isEqualTo(BoardView.DOCK_FIGHTER_ALLOWANCE);
        assertThat(FighterWings.capacityUseDockAllowance(cabal, cabal, home)).isZero();
    }

    // The deciding seat's flag picks the rule even when the dock belongs to someone else.
    @Test
    void deciderPicksTheRuleForAnotherSeatsDock() {
        AiTestGame test = new AiTestGame();
        capacityUseOn(test);
        test.sol.removeOwnedUnitByID("spacedock");
        test.sol.addOwnedUnitByID("saar_spacedock");
        Tile floating = test.place("46", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.units(floating, "space", test.sol, UnitType.Spacedock, 1);

        assertThat(FighterWings.dockAllowance(test.nekro, test.sol, floating)).isEqualTo(4);
        assertThat(FighterWings.capacityUseDockAllowance(test.nekro, test.sol, floating))
                .isEqualTo(4);

        AiExperiments.disable(test.nekro, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        assertThat(FighterWings.dockAllowance(test.nekro, test.sol, floating)).isZero();
        assertThat(FighterWings.capacityUseDockAllowance(test.nekro, test.sol, floating))
                .isZero();
    }

    // Fighters already parked under the dock use up its allowance.
    @Test
    void unusedAllowanceSubtractsParkedFighters() {
        AiTestGame test = new AiTestGame();
        capacityUseOn(test);
        Tile home = test.nekroHome();
        test.units(home, "space", test.nekro, UnitType.Fighter, 2);

        assertThat(FighterWings.unusedDockAllowance(test.nekro, test.nekro, home))
                .isEqualTo(1);
        assertThat(FighterWings.carriedFighters(5, 3)).isEqualTo(2);
        assertThat(FighterWings.carriedFighters(2, 3)).isZero();
    }

    // A Floating Factory's capacity also holds ground forces: 3 infantry beside it leave room for only 1 more fighter.
    // A planet dock holds fighters only, but ships there can carry the infantry, so its 3 stay free.
    @Test
    void floatingFactoryRoomShrinksWithGroundForcesInSpace() {
        AiTestGame test = new AiTestGame();
        capacityUseOn(test);
        test.sol.removeOwnedUnitByID("spacedock");
        test.sol.addOwnedUnitByID("saar_spacedock");
        Tile floating = test.place("46", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.units(floating, "space", test.sol, UnitType.Spacedock, 1);
        test.units(floating, "space", test.sol, UnitType.Infantry, 3);

        assertThat(FighterWings.unusedDockAllowance(test.sol, test.sol, floating))
                .isEqualTo(1);

        Tile home = test.nekroHome();
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "space", test.nekro, UnitType.Infantry, 4);
        assertThat(FighterWings.unusedDockAllowance(test.nekro, test.nekro, home))
                .isEqualTo(3);

        AiExperiments.disable(test.sol, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        assertThat(FighterWings.unusedDockAllowance(test.sol, test.sol, floating))
                .isZero();
    }

    // Four Fighter IIs fly home on their own with one fleet slot left: the dock takes 3 of them, the slot the 4th.
    // The control seat keeps the old count: only the slot.
    @Test
    void fighterIIsFlyingHomeRestUnderTheDock() {
        MoveLine line = new MoveLine(2);
        capacityUseOn(line.test);
        Game game = line.test.game;
        Player seat = line.test.nekro;
        seat.removeOwnedUnitByID("fighter");
        seat.addOwnedUnitByID("fighter2");
        line.ships(1, UnitType.Fighter, 4);
        Map<String, Map<UnitType, Integer>> available = Map.of(line.positions.get(1), Map.of(UnitType.Fighter, 4));

        assertThat(MoveBudget.allocate(game, seat, line.home, available, COST, 1)
                        .get(line.positions.get(1)))
                .containsEntry(UnitType.Fighter, 4);

        AiExperiments.disable(seat, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        assertThat(MoveBudget.allocate(game, seat, line.home, available, COST, 1)
                        .get(line.positions.get(1)))
                .containsEntry(UnitType.Fighter, 1);
    }

    // Sol's three Fighter IIs parked at its own dock take no fleet slot, so its dreadnought next door can still come.
    // Without CAPACITY_TRANSPORT and CAPACITY_PRODUCTION the threat read counts them as three slots and Sol's fleet of
    // 3 is full.
    @Test
    void residentFightersUnderTheMoversDockLeaveTheFleetFree() {
        AiTestGame test = new AiTestGame();
        capacityUseOn(test);
        Player sol = test.sol;
        sol.removeOwnedUnitByID("fighter");
        sol.addOwnedUnitByID("fighter2");
        sol.setFleetCC(3);
        Tile home = test.nekroHome();
        Tile lodor = test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.units(lodor, "lodor", sol, UnitType.Spacedock, 1);
        test.units(lodor, "space", sol, UnitType.Fighter, 3);
        test.units(home, "space", sol, UnitType.Dreadnought, 1);

        assertThat(Threats.incomingFleetCost(test.game, sol, lodor)).isCloseTo(4.0, Offset.offset(1e-9));

        AiExperiments.disable(sol, EnumSet.of(Experiment.CAPACITY_TRANSPORT, Experiment.CAPACITY_PRODUCTION));
        assertThat(Threats.incomingFleetCost(test.game, sol, lodor)).isZero();
    }
}
