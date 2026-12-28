package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.GameHorizon;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// STYX_REACH_FLEET: Styx (frac4) is two systems from an egress (frac2 or frac6). A move-2 ship (cruiser, destroyer,
// Carrier II) strikes it from the egress in one activation; a move-1 dreadnought needs two, so two more rounds. In a
// short game the rounds left (GameHorizon.roundsLeft, the chance this round is the last) cut what an approach that only
// reaches Styx after the likely end is worth. A breach with room aboard also brings the ground forces the later Styx
// landing needs, and the dock near an ingress builds ships that can make the jump when its dreadnoughts cannot.
class StyxReachFleetTest extends BaseTi4Test {

    private FractureScenario fracture;

    @BeforeEach
    void setUp() {
        fracture = new FractureScenario();
    }

    private Game game() {
        return fracture.board.test.game;
    }

    private Player nekro() {
        return fracture.nekro();
    }

    private Player sol() {
        return fracture.board.test.sol;
    }

    private Tile styx() {
        return fracture.fracture(FractureScenario.STYX);
    }

    private TacticalPlanner.Context context() {
        return new TacticalPlanner.Context(game(), nekro());
    }

    private void reachOff() {
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_REACH_FLEET));
    }

    // Sol on seven of ten: about two rounds left (GameHorizon.roundsLeft), so one round after this one.
    private void solNearTheEnd() {
        game().scorePublicObjective(sol().getUserID(), game().addCustomPO("Nearly there", 7));
    }

    private double share(UnitType type) {
        List<UnitMove> ships = List.of(new UnitMove("frac2", BoardView.SPACE, type, 1));
        return TacticalPlanner.styxShare(context(), fracture.fracture("frac2"), styx(), ships, false);
    }

    private double[] shares() {
        return new double[] {share(UnitType.Cruiser), share(UnitType.Dreadnought)};
    }

    @Test
    void earlyInTheGameTheRoundsToStyxChangeNothing() {
        double[] on = shares();
        reachOff();
        double[] off = shares();

        assertThat(on[0]).isPositive().isCloseTo(off[0], offset(1e-12));
        assertThat(on[1]).isPositive().isCloseTo(off[1], offset(1e-12));
    }

    // The cruiser strikes Styx next round; the dreadnought gets there a round after the likely end, so its approach
    // keeps half of what the cruiser's keeps.
    @Test
    void nearTheEndASlowApproachLosesMoreThanAFastOne() {
        solNearTheEnd();
        double lastRound = GameHorizon.lastRoundChance(game(), nekro());
        double[] on = shares();
        reachOff();
        double[] off = shares();

        assertThat(lastRound).isLessThan(0.5);
        assertThat(on[0] / off[0]).isCloseTo(1 - lastRound, offset(1e-9));
        assertThat(on[1] / off[1]).isCloseTo(0.5 * (1 - lastRound), offset(1e-9));
    }

    @Test
    void laterRoundsShareCountsRoundsPastTheHorizon() {
        solNearTheEnd();
        assertThat(GameHorizon.roundsLeft(game())).isEqualTo(2);
        assertThat(GameHorizon.laterRoundsShare(game(), 0, 0.3)).isEqualTo(1);
        assertThat(GameHorizon.laterRoundsShare(game(), 1, 0.3)).isCloseTo(0.7, offset(1e-12));
        assertThat(GameHorizon.laterRoundsShare(game(), 3, 0.3)).isCloseTo(0.7 * 0.25, offset(1e-12));
    }

    private void wallBothEgresses() {
        fracture.board.test.units(fracture.fracture("frac2"), "space", game().getNeutral(), UnitType.Destroyer, 1);
        fracture.board.test.units(fracture.fracture("frac6"), "space", sol(), UnitType.Cruiser, 1);
    }

    private void dreadnoughtFleetAtIngress() {
        fracture.ships(fracture.ingress, UnitType.Dreadnought, 3);
        fracture.ships(fracture.ingress, UnitType.Carrier, 1);
        fracture.ships(fracture.ingress, UnitType.Infantry, 4);
    }

    private TacticalPlanner.Candidate bestBreach(TacticalPlanner.Context context) {
        return TacticalPlanner.candidatePool(context, fracture.fracture("frac2"), game().getNeutral()).stream()
                .max(Comparator.comparingDouble(found -> found.terms().breach()))
                .orElseThrow();
    }

    // The dreadnoughts that break the pirate on frac2 need two more rounds to reach Styx, one past the likely end.
    @Test
    void nearTheEndABreachThatCannotReachStyxInTimeIsWorthLess() {
        dreadnoughtFleetAtIngress();
        wallBothEgresses();
        solNearTheEnd();
        double on = bestBreach(context()).terms().breach();
        reachOff();
        double off = bestBreach(context()).terms().breach();

        assertThat(off).isPositive();
        assertThat(on).isLessThan(off);
    }

    private static int ground(List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> BoardView.GROUND_FORCES.contains(move.type()))
                .mapToInt(UnitMove::count)
                .sum();
    }

    // The carrier that joins the breach is empty and four Nekro infantry stand on Lodor, the ingress planet. Nothing
    // lands on frac2 (it has no planet), so before the experiment the infantry stayed on Lodor; now the carrier picks
    // it up and it waits in frac2 for the Styx landing. (Infantry already in space rides with its carrier either way.)
    @Test
    void aBreachWithRoomAboardBringsTheGroundForcesForStyx() {
        fracture.ships(fracture.ingress, UnitType.Dreadnought, 3);
        fracture.ships(fracture.ingress, UnitType.Carrier, 1);
        nekro().addPlanet("lodor");
        fracture.board.test.units(fracture.ingress, "lodor", nekro(), UnitType.Infantry, 4);
        wallBothEgresses();
        TacticalPlanner.Candidate on =
                TacticalPlanner.candidatePool(context(), fracture.fracture("frac2"), game().getNeutral()).stream()
                        .filter(found -> found.moves().stream().anyMatch(move -> move.type() == UnitType.Carrier))
                        .max(Comparator.comparingDouble(found -> found.terms().breach()))
                        .orElseThrow();
        reachOff();
        TacticalPlanner.Candidate off =
                TacticalPlanner.candidatePool(context(), fracture.fracture("frac2"), game().getNeutral()).stream()
                        .filter(found -> found.moves().stream().anyMatch(move -> move.type() == UnitType.Carrier))
                        .max(Comparator.comparingDouble(found -> found.terms().breach()))
                        .orElseThrow();

        assertThat(ground(on.moves())).isPositive();
        assertThat(ground(off.moves())).isZero();
        assertThat(on.terms().breach()).isGreaterThanOrEqualTo(off.terms().breach());
    }

    // The Styx fleet (three dreadnoughts, two carriers) is complete, but every ship in it moves one system. With
    // money to spare the dock near the ingress adds cruisers (move 2), which strike Styx from an egress in one
    // activation, instead of a surplus dreadnought.
    @Test
    void theDockBuildsShipsThatJumpToStyxWhenItsDreadnoughtsCannot() {
        fracture.ships(fracture.board.home, UnitType.Dreadnought, 3);
        fracture.ships(fracture.board.home, UnitType.Carrier, 2);
        fracture.board.test.units(fracture.board.home, "mordaiii", nekro(), UnitType.Infantry, 5);
        nekro().setTg(14);
        ProductionPlanner.BuildPlan on = ProductionPlanner.plan(game(), nekro(), fracture.board.home);
        reachOff();
        ProductionPlanner.BuildPlan off = ProductionPlanner.plan(game(), nekro(), fracture.board.home);

        assertThat(on.units(UnitType.Cruiser)).isGreaterThan(off.units(UnitType.Cruiser));
    }
}
