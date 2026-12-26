package ti4.ai.l1z1x;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// The Helmsman (L1Z1X hero, Dark Space Navigation): "Choose 1 system that does not contain other players' ships; you
// may move your flagship and any number of your dreadnoughts from other systems into the chosen system." Ships move
// directly, so range does not matter; they carry units only out of systems without the L1Z1X command token
// (docs/rules/factions/l1z1x.md, Helmsman II) and never into a nebula or supernova (V). The plan imagines the board
// after the move and asks the tactical planner what the fleet could do from there next turn.
class HelmsmanPlanTest extends BaseTi4Test {

    private AiTestGame test;
    private Tile home;
    private Tile mecatol;
    private Tile beside;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.newGameSetup();
        test.game.setRound(4);
        test.game.setVp(10);
        home = test.nekroHome();
        mecatol = test.place("18", "000");
        beside = test.place("47", "101");
        test.sol.addPlanet("mr");
        test.units(mecatol, "mr", test.sol, UnitType.Infantry, 1);
        test.aiIsActive("action");
        test.nekro.setTacticalCC(3);
        test.nekro.setStrategicCC(2);
    }

    private void fleetAtHome() {
        test.units(home, "space", test.nekro, UnitType.Flagship, 1);
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 2);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 4);
    }

    private static int moved(List<UnitMove> moves, String holder, UnitType type) {
        return moves.stream()
                .filter(move -> move.holder().equals(holder) && move.type() == type)
                .mapToInt(UnitMove::count)
                .sum();
    }

    @Test
    void receivesAnEmptySystemOrOneWithOnlyEnemyGroundForces() {
        assertThat(HelmsmanPlan.receives(test.game, test.nekro, mecatol)).isTrue();
    }

    @Test
    void neverEntersASystemWithAnotherPlayersShips() {
        test.units(mecatol, "space", test.sol, UnitType.Destroyer, 1);

        assertThat(HelmsmanPlan.receives(test.game, test.nekro, mecatol)).isFalse();
    }

    @Test
    void neverEntersANebulaOrASupernova() {
        Tile nebula = test.place("42", "102");
        Tile supernova = test.place("43", "103");

        assertThat(HelmsmanPlan.receives(test.game, test.nekro, nebula)).isFalse();
        assertThat(HelmsmanPlan.receives(test.game, test.nekro, supernova)).isFalse();
    }

    // A system holding the seat's own command token could not be activated next turn to land the cargo.
    @Test
    void skipsASystemThatHoldsItsOwnCommandToken() {
        mecatol.addCC(Mapper.getCCID(test.nekro.getColor()));

        assertThat(HelmsmanPlan.receives(test.game, test.nekro, mecatol)).isFalse();
    }

    @Test
    void movesTheFlagshipAndEveryDreadnoughtWithAsMuchCargoAsFits() {
        fleetAtHome();

        List<UnitMove> moves = HelmsmanPlan.fleetMoves(test.game, test.nekro, mecatol);

        assertThat(moved(moves, "space", UnitType.Flagship)).isEqualTo(1);
        assertThat(moved(moves, "space", UnitType.Dreadnought)).isEqualTo(2);
        // Every planet keeps one ground force, so three of the four infantry can leave.
        assertThat(moved(moves, "mordaiii", UnitType.Infantry)).isEqualTo(3);
        assertThat(moves).allMatch(move -> AiTestGame.HOME.equals(move.origin()));
    }

    // Helmsman II: ships leaving a system that holds the L1Z1X command token may not transport anything.
    @Test
    void carriesNothingOutOfASystemWithItsCommandToken() {
        fleetAtHome();
        home.addCC(Mapper.getCCID(test.nekro.getColor()));

        List<UnitMove> moves = HelmsmanPlan.fleetMoves(test.game, test.nekro, mecatol);

        assertThat(moved(moves, "mordaiii", UnitType.Infantry)).isZero();
        assertThat(moved(moves, "space", UnitType.Dreadnought)).isEqualTo(2);
    }

    // The tactical planner lands ground forces carried in from another system, not ones already waiting in the target,
    // so the hero stages the fleet beside a goal rather than in it.
    @Test
    void stagesBesideMecatolRatherThanInIt() {
        assertThat(HelmsmanPlan.candidates(test.game, test.nekro))
                .contains(beside)
                .doesNotContain(mecatol);
    }

    // The fleet sits three systems from Mecatol Rex and its dreadnoughts move one; the hero drops it next door, and
    // the next tactical action takes Mecatol Rex from Sol's lone infantry.
    @Test
    void sendsAFarFleetBesideMecatolToTakeItNextTurn() {
        fleetAtHome();

        Optional<HelmsmanPlan.Choice> choice = HelmsmanPlan.best(test.game, test.nekro, false);

        assertThat(choice).isPresent();
        TacticalPlan move = choice.get().move();
        assertThat(move.target()).as("choice %s", choice.get()).isEqualTo(beside.getPosition());
        assertThat(choice.get().gain()).as("choice %s", choice.get()).isPositive();
        assertThat(HelmsmanRules.worthIt(choice.get(), test.game.getRound(), false))
                .as("choice %s", choice.get())
                .isTrue();
    }

    @Test
    void hasNothingToMoveWithoutAFleet() {
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 1);

        assertThat(HelmsmanPlan.best(test.game, test.nekro, false)).isEmpty();
    }
}
