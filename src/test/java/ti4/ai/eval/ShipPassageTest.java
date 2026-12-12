package ti4.ai.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// SHIP_PASSAGE: a Sol destroyer one system out of Nekro's home ends movement for ordinary ships (LRR 58.4b). Units with
// their own passage text skip that block, each searched with its own passage key.
class ShipPassageTest extends BaseTi4Test {

    private final MoveLine line = new MoveLine(4);
    private final Game game = line.test.game;
    private final Player seat = line.test.nekro;

    @BeforeEach
    void wall() {
        line.test.units(line.at(1), "space", line.test.sol, UnitType.Destroyer, 1);
    }

    private void flagship(String unitId) {
        seat.removeOwnedUnitByID("nekro_flagship");
        seat.addOwnedUnitByID(unitId);
    }

    private void corsair() {
        seat.removeOwnedUnitByID("cruiser");
        seat.addOwnedUnitByID("mentak_cruiser3");
    }

    @Test
    void theYssarilFlagshipMovesThroughOtherPlayersShips() {
        flagship("yssaril_flagship");

        assertThat(ShipPassage.of(game, seat, UnitType.Flagship, line.at(2)))
                .isEqualTo(MovementGraph.Passage.THROUGH_SHIPS);
        assertThat(MoveBudget.canJoin(game, seat, line.at(0), line.at(2), UnitType.Flagship))
                .isTrue();
        assertThat(MoveBudget.canJoin(game, seat, line.at(0), line.at(2), UnitType.Cruiser))
                .isFalse();
    }

    // The flagship carries its three infantry past the wall; the move is legal without any card.
    @Test
    void theYssarilFlagshipCarriesInfantryPastTheWall() {
        flagship("yssaril_flagship");
        line.ships(0, UnitType.Flagship, 1);
        line.ships(0, UnitType.Infantry, 3);
        String home = line.positions.getFirst();

        assertThat(MoveBudget.feasible(
                        game,
                        seat,
                        line.at(2),
                        List.of(new Departure(home, UnitType.Flagship, 1), new Departure(home, UnitType.Infantry, 3))))
                .isTrue();
    }

    @Test
    void withTheExperimentOffTheFlagshipStopsAtTheWall() {
        flagship("yssaril_flagship");
        AiExperiments.disable(seat, Set.of(Experiment.SHIP_PASSAGE));

        assertThat(ShipPassage.of(game, seat, UnitType.Flagship, line.at(2))).isEqualTo(MovementGraph.Passage.NONE);
        assertThat(MoveBudget.canJoin(game, seat, line.at(0), line.at(2), UnitType.Flagship))
                .isFalse();
    }

    // The Luminous passes only through systems that hold the seat's own units, here infantry on the walled planet. Each
    // such system adds 1 to its move value, so passing one costs no move.
    @Test
    void theLuminousPassesOnlyThroughSystemsWithOwnUnits() {
        flagship("deepwrought_flagship");
        MovementGraph.Passage passage = ShipPassage.of(game, seat, UnitType.Flagship, line.at(2));
        assertThat(passage).isEqualTo(MovementGraph.Passage.THROUGH_OWN_UNITS);
        String home = line.positions.getFirst();
        String beyond = line.positions.get(2);

        assertThat(MovementGraph.distances(game, seat, home, 2, Set.of(), passage))
                .doesNotContainKey(beyond);

        String planet = line.at(1).getPlanetUnitHolders().iterator().next().getName();
        line.test.units(line.at(1), planet, seat, UnitType.Infantry, 1);

        assertThat(MovementGraph.distances(game, seat, home, 1, Set.of(), passage))
                .containsEntry(beyond, 1);
        assertThat(MovementGraph.distances(game, seat, home, 2)).doesNotContainKey(beyond);
    }

    // The D.W.S. Luminous has move 1; with own infantry in the walled system it still joins a fight two systems out.
    @Test
    void theLuminousMoveOneFlagshipReachesPastAnOwnUnitSystem() {
        flagship("deepwrought_flagship");
        String planet = line.at(1).getPlanetUnitHolders().iterator().next().getName();
        line.test.units(line.at(1), planet, seat, UnitType.Infantry, 1);

        assertThat(MoveBudget.canJoin(game, seat, line.at(0), line.at(2), UnitType.Flagship))
                .isTrue();
    }

    // The experiment is judged for the seat that decides, not the seat that moves: Nekro, with SHIP_PASSAGE off,
    // models Sol's Yssaril flagship as stopped by the wall, while Sol's own view still lets it pass.
    @Test
    void anOpponentsPassageFollowsTheDecidingSeatsExperiment() {
        Player sol = line.test.sol;
        sol.removeOwnedUnitByID("sol_flagship");
        sol.addOwnedUnitByID("yssaril_flagship");
        line.test.units(line.at(1), "space", seat, UnitType.Destroyer, 1);
        AiExperiments.disable(seat, Set.of(Experiment.SHIP_PASSAGE));

        assertThat(DecidingSeat.of(
                        seat, () -> MoveBudget.canJoin(game, sol, line.at(0), line.at(2), UnitType.Flagship)))
                .isFalse();
        assertThat(DecidingSeat.of(sol, () -> MoveBudget.canJoin(game, sol, line.at(0), line.at(2), UnitType.Flagship)))
                .isTrue();
    }

    // The Corsair passes only when the active system holds another player's non-fighter ships.
    @Test
    void theCorsairPassesOnlyIntoASystemWithOtherNonFighterShips() {
        corsair();
        assertThat(ShipPassage.of(game, seat, UnitType.Cruiser, line.at(2))).isEqualTo(MovementGraph.Passage.NONE);
        assertThat(MoveBudget.canJoin(game, seat, line.at(0), line.at(2), UnitType.Cruiser))
                .isFalse();

        line.test.units(line.at(2), "space", line.test.sol, UnitType.Fighter, 2);
        assertThat(ShipPassage.of(game, seat, UnitType.Cruiser, line.at(2))).isEqualTo(MovementGraph.Passage.NONE);

        line.test.units(line.at(2), "space", line.test.sol, UnitType.Carrier, 1);
        assertThat(ShipPassage.of(game, seat, UnitType.Cruiser, line.at(2)))
                .isEqualTo(MovementGraph.Passage.THROUGH_SHIPS);
        assertThat(MoveBudget.canJoin(game, seat, line.at(0), line.at(2), UnitType.Cruiser))
                .isTrue();
    }

    // Light/Wave Deflector already lets every ship pass, so no unit needs a passage search of its own.
    @Test
    void lightWaveDeflectorNeedsNoPerShipPassage() {
        flagship("yssaril_flagship");
        seat.addTech("lwd");

        assertThat(ShipPassage.of(game, seat, UnitType.Flagship, line.at(2))).isEqualTo(MovementGraph.Passage.NONE);
        assertThat(ShipPassage.passesEveryShip(game, seat)).isTrue();
        assertThat(MovementGraph.distances(game, seat, line.positions.getFirst(), 2))
                .containsKey(line.positions.get(2));
    }
}
