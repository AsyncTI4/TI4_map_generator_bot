package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Comparator;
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

// STYX_LANDING_FOLLOWUP: a Styx strike that wins space but lands nothing used to be paid for a later landing by
// capacity alone. Self-play aiab9918a: Hacan struck with ground win 0.00 for that credit alone and never landed. The
// credit now needs ground forces that can be in Styx next round and win the planet at least 60% of the time. Once the
// space area is held, a pickup that loads ground forces for Styx is worth the take, not just a forward ground force.
class StyxLandingFollowupTest extends BaseTi4Test {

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

    private void followupOff() {
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_LANDING_FOLLOWUP));
    }

    private static boolean moves(TacticalPlanner.Candidate candidate, String origin, UnitType type) {
        return candidate.moves().stream()
                .anyMatch(move -> move.origin().equals(origin) && move.type() == type && move.count() > 0);
    }

    // The four dreadnoughts from frac3 clear Styx's space and land nothing; the carrier on frac5 stays behind.
    private double clearLaterLanding() {
        return TacticalPlanner.candidatePool(context(), styx(), game().getNeutral()).stream()
                .filter(found -> found.estimate().landings().isEmpty() && moves(found, "frac3", UnitType.Dreadnought))
                .filter(found -> !moves(found, "frac5", UnitType.Carrier))
                .findFirst()
                .orElseThrow()
                .terms()
                .laterLanding();
    }

    private void moreNeutralInfantry(int count) {
        fracture.board.test.units(styx(), "styx", game().getNeutral(), UnitType.Infantry, count);
    }

    // One infantry next to Styx against six neutral infantry cannot take the planet next round, so clearing the space
    // earns no later landing. Without the experiment the carrier's capacity alone paid for it.
    @Test
    void aLandingThatWouldFailEarnsNoLaterLanding() {
        moreNeutralInfantry(3);
        fracture.ships("frac3", UnitType.Dreadnought, 4);
        fracture.ships("frac5", UnitType.Carrier, 1);
        fracture.ships("frac5", UnitType.Infantry, 1);

        assertThat(clearLaterLanding()).isZero();

        followupOff();
        assertThat(clearLaterLanding()).isPositive();
    }

    // Four infantry and four bombarding dreadnoughts against the three neutral infantry is a real follow-up.
    @Test
    void aLandingThatWouldWinKeepsItsLaterLanding() {
        fracture.ships("frac3", UnitType.Dreadnought, 4);
        fracture.ships("frac5", UnitType.Carrier, 1);
        fracture.ships("frac5", UnitType.Infantry, 4);

        assertThat(clearLaterLanding()).isPositive();
    }

    @Test
    void theFollowupGroundWinGrowsWithTheGroundForcesBrought() {
        Strike strike = Strike.of(
                nekro(),
                styx(),
                game().getNeutral(),
                List.of(),
                List.of(),
                TacticalPlanner.rules(context(), styx(), game().getNeutral(), true));
        var dreadnoughts = java.util.Map.of(UnitType.Dreadnought, 2);

        double one = StyxLandingFollowup.groundWin(game(), nekro(), strike, dreadnoughts, 1);
        double five = StyxLandingFollowup.groundWin(game(), nekro(), strike, dreadnoughts, 5);

        assertThat(one).isLessThan(StyxLandingFollowup.MIN_GROUND_WIN);
        assertThat(five)
                .isGreaterThanOrEqualTo(StyxLandingFollowup.MIN_GROUND_WIN)
                .isGreaterThan(one);
        assertThat(StyxLandingFollowup.groundWin(game(), nekro(), strike, dreadnoughts, 0))
                .isZero();
    }

    // Styx's space is Nekro's (two dreadnoughts, the neutral ships gone) and three neutral infantry hold the planet.
    // The only ground forces are on the home planet and the only transport is an empty carrier on the ingress.
    private void spaceHeldWithInfantryAtHome() {
        BoardView.space(styx()).removeAllUnits(game().getNeutral().getColor());
        fracture.ships(styx(), UnitType.Dreadnought, 2);
        fracture.ships(fracture.ingress, UnitType.Carrier, 1);
        fracture.board.test.units(fracture.board.home, "mordaiii", nekro(), UnitType.Infantry, 4);
    }

    private List<UnitMove> carrierFromIngress() {
        return List.of(new UnitMove(fracture.ingress.getPosition(), BoardView.SPACE, UnitType.Carrier, 1));
    }

    private Optional<TacticalPlan> pickupAtHome() {
        Game game = game();
        return TacticalPlanner.candidates(context(), tile -> TacticalPlanner.activatable(game, nekro(), tile)).stream()
                .filter(plan -> plan.kind() == Kind.PICKUP && plan.target().equals(fracture.board.home.getPosition()))
                .max(Comparator.comparingDouble(TacticalPlan::score));
    }

    @Test
    void withStyxSpaceHeldAPickupForStyxIsWorthTheTake() {
        spaceHeldWithInfantryAtHome();

        double credit = TacticalPlanner.styxFollowupCredit(context(), fracture.board.home, carrierFromIngress(), 4);
        assertThat(credit).isPositive();
        double withFollowup = pickupAtHome().orElseThrow().score();

        followupOff();
        assertThat(TacticalPlanner.styxFollowupCredit(context(), fracture.board.home, carrierFromIngress(), 4))
                .isZero();
        assertThat(pickupAtHome().orElseThrow().score()).isLessThan(withFollowup);
    }

    // While the neutral ships still hold Styx's space, the pickup is not a landing follow-up: the strike plans price
    // it.
    @Test
    void withoutStyxSpaceHeldAPickupEarnsNoFollowup() {
        fracture.ships(fracture.ingress, UnitType.Carrier, 1);
        fracture.board.test.units(fracture.board.home, "mordaiii", nekro(), UnitType.Infantry, 4);

        assertThat(TacticalPlanner.styxFollowupCredit(context(), fracture.board.home, carrierFromIngress(), 4))
                .isZero();
    }
}
