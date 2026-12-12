package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// STYX_LANDING_CARGO: a strike that clears Styx's space but lands nothing is worth a later landing only for ground
// forces that can really be in Styx next round: ground forces it brings into the space area now (they wait there and
// land when Styx is activated again, LRR 49.2), and ground forces aboard or loadable by ships that reach Styx next
// round, including ships that stay behind at the strike's own origins.
class StyxLandingCargoTest extends BaseTi4Test {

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

    private Tile styx() {
        return fracture.fracture(FractureScenario.STYX);
    }

    private TacticalPlanner.Context context() {
        return new TacticalPlanner.Context(game(), nekro());
    }

    private List<TacticalPlanner.Candidate> pool() {
        return TacticalPlanner.candidatePool(context(), styx(), game().getNeutral());
    }

    // These cases pin the cargo count, so STYX_LANDING_FOLLOWUP (which also asks whether that cargo would win the
    // planet) stays off for them; StyxLandingFollowupTest covers it.
    private void followupOff() {
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_LANDING_FOLLOWUP));
    }

    private void cargoOff() {
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_LANDING_CARGO, Experiment.STYX_LANDING_FOLLOWUP));
    }

    private static boolean moves(TacticalPlanner.Candidate candidate, String origin, UnitType type) {
        return candidate.moves().stream()
                .anyMatch(move -> move.origin().equals(origin) && move.type() == type && move.count() > 0);
    }

    private static int ground(List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> BoardView.GROUND_FORCES.contains(move.type()))
                .mapToInt(UnitMove::count)
                .sum();
    }

    private double clearLaterLanding() {
        return pool().stream()
                .filter(found -> found.estimate().landings().isEmpty() && moves(found, "frac3", UnitType.Dreadnought))
                .filter(found -> !moves(found, "frac5", UnitType.Carrier))
                .findFirst()
                .orElseThrow()
                .terms()
                .laterLanding();
    }

    // An empty carrier next to Styx has nothing to bring, so the clear earns no later landing. The old count took its
    // capacity as if it were full.
    @Test
    void anEmptyCarrierNextToStyxEarnsNoLaterLanding() {
        followupOff();
        fracture.ships("frac3", UnitType.Dreadnought, 4);
        fracture.ships("frac5", UnitType.Carrier, 1);

        assertThat(clearLaterLanding()).isZero();

        cargoOff();
        assertThat(clearLaterLanding()).isPositive();
    }

    @Test
    void aLoadedCarrierNextToStyxEarnsALaterLanding() {
        fracture.ships("frac3", UnitType.Dreadnought, 4);
        fracture.ships("frac5", UnitType.Carrier, 1);
        fracture.ships("frac5", UnitType.Infantry, 4);

        assertThat(clearLaterLanding()).isPositive();
    }

    // The dreadnoughts leave frac3 for Styx, but a carrier with two infantry stays there and can follow next round.
    // The old count skipped the strike's origins entirely.
    @Test
    void aLoadedCarrierLeftAtTheStrikeOriginCounts() {
        fracture.ships("frac3", UnitType.Dreadnought, 4);
        fracture.ships("frac3", UnitType.Carrier, 1);
        fracture.ships("frac3", UnitType.Infantry, 2);
        TacticalPlanner.Context context = context();
        List<UnitMove> dreadnoughts = List.of(new UnitMove("frac3", BoardView.SPACE, UnitType.Dreadnought, 4));
        List<UnitMove> everything = List.of(
                new UnitMove("frac3", BoardView.SPACE, UnitType.Dreadnought, 4),
                new UnitMove("frac3", BoardView.SPACE, UnitType.Carrier, 1),
                new UnitMove("frac3", BoardView.SPACE, UnitType.Infantry, 2));

        assertThat(context.laterGround(styx(), dreadnoughts, 4)).isEqualTo(2);
        assertThat(context.laterGround(styx(), everything, 5)).isZero();
        assertThat(context.laterCapacity(styx(), List.of(fracture.fracture("frac3")), 4))
                .isZero();
    }

    // With four more neutral infantry on Styx, one infantry cannot win the planet, so the strike lands nothing. The
    // infantry rides along in the carrier and waits in the space area for next round, which counts as a later landing.
    // The old count left it out: it skipped the strike's origins and ignored the cargo the strike brings. (Infantry in
    // space rides with its carrier either way; the experiment also keeps cargo picked up from a planet, which this
    // board cannot show because no system next to Styx has a planet.)
    @Test
    void cargoThatCannotLandYetWaitsInStyxSpace() {
        followupOff();
        fracture.ships("frac3", UnitType.Dreadnought, 4);
        fracture.ships("frac3", UnitType.Carrier, 1);
        fracture.ships("frac3", UnitType.Infantry, 1);
        fracture.board.test.units(styx(), "styx", game().getNeutral(), UnitType.Infantry, 4);

        TacticalPlanner.Candidate with = carrierClear();
        assertThat(ground(with.moves())).isEqualTo(1);
        assertThat(with.terms().laterLanding()).isPositive();

        cargoOff();
        assertThat(carrierClear().terms().laterLanding()).isZero();
    }

    private TacticalPlanner.Candidate carrierClear() {
        return pool().stream()
                .filter(found -> found.estimate().landings().isEmpty())
                .filter(found -> moves(found, "frac3", UnitType.Carrier))
                .findFirst()
                .orElseThrow();
    }

    // Next round: Styx's space is clear and Nekro's ships hold four infantry there. Activating Styx with no movement
    // lands them on the planet (LRR 49.2), so an attack plan exists that moves nothing.
    @Test
    void groundForcesWaitingInStyxSpaceLandNextRound() {
        BoardView.space(styx()).removeAllUnits(game().getNeutral().getColor());
        fracture.ships(styx(), UnitType.Dreadnought, 2);
        fracture.ships(styx(), UnitType.Carrier, 1);
        fracture.ships(styx(), UnitType.Infantry, 4);

        Optional<TacticalPlanner.Candidate> inPlace =
                pool().stream().filter(found -> found.parts().isEmpty()).findFirst();
        assertThat(inPlace).isPresent();
        assertThat(inPlace.get().estimate().landings()).isNotEmpty();
        Optional<TacticalPlan> plan = TacticalPlanner.fullPlan(context(), styx(), inPlace.get());
        assertThat(plan).isPresent();
        assertThat(plan.get().kind()).isEqualTo(Kind.ATTACK);
        assertThat(plan.get().moves()).isEmpty();
        assertThat(plan.get().landings()).isNotEmpty();

        cargoOff();
        assertThat(pool().stream().filter(found -> found.parts().isEmpty())).isEmpty();
    }

    // The same waiting infantry when more ships also move in: they commit to this invasion too (LRR 49.2), so a strike
    // that brings dreadnoughts from frac3 lands them now instead of waiting for a later landing. The moves never take
    // them from the dreadnoughts' cargo.
    @Test
    void groundForcesWaitingInStyxSpaceLandWithAStrikeThatMovesShips() {
        BoardView.space(styx()).removeAllUnits(game().getNeutral().getColor());
        fracture.ships(styx(), UnitType.Carrier, 1);
        fracture.ships(styx(), UnitType.Infantry, 4);
        fracture.ships("frac3", UnitType.Dreadnought, 2);

        TacticalPlanner.Candidate withShips = dreadnoughtStrike();
        assertThat(withShips.estimate().landings()).isNotEmpty();
        assertThat(ground(withShips.moves())).isZero();

        cargoOff();
        assertThat(dreadnoughtStrike().estimate().landings()).isEmpty();
    }

    private TacticalPlanner.Candidate dreadnoughtStrike() {
        return pool().stream()
                .filter(found -> moves(found, "frac3", UnitType.Dreadnought))
                .findFirst()
                .orElseThrow();
    }
}
