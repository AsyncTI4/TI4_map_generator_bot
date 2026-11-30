package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// STYX_FIGHT_THROUGH: every route into Styx runs ingress system -> egress (frac2 or frac6) -> void (frac3 or frac5)
// -> Styx (frac4). Ships of another owner end movement (LRR 58.4b), so with a pirate destroyer on frac2 and a Sol
// cruiser on frac6 the Nekro fleet on the ingress has no route to Styx at all. Fighting at one egress takes its space
// area; next round the survivors start there and Styx is two systems away. That attack earns a share of the march
// value.
class StyxBreachTest extends BaseTi4Test {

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

    private TacticalPlanner.Context context() {
        return new TacticalPlanner.Context(game(), nekro());
    }

    private void fleetAt(Tile tile) {
        fracture.ships(tile, UnitType.Dreadnought, 3);
        fracture.ships(tile, UnitType.Carrier, 1);
        fracture.ships(tile, UnitType.Infantry, 4);
    }

    private void pirateOn(String position) {
        fracture.board.test.units(fracture.fracture(position), "space", game().getNeutral(), UnitType.Destroyer, 1);
    }

    private void solCruiserOn(Tile tile) {
        fracture.board.test.units(tile, "space", sol(), UnitType.Cruiser, 1);
    }

    private void wallBothEgresses() {
        pirateOn("frac2");
        solCruiserOn(fracture.fracture("frac6"));
    }

    private Optional<TacticalPlanner.Candidate> bestOn(TacticalPlanner.Context context, String position) {
        return bestOn(context, position, game().getNeutral());
    }

    private Optional<TacticalPlanner.Candidate> bestOn(
            TacticalPlanner.Context context, String position, Player opponent) {
        return TacticalPlanner.candidatePool(context, fracture.fracture(position), opponent).stream()
                .max(Comparator.comparingDouble(found -> found.terms().breach()));
    }

    @Test
    void bothEgressesHeldMakeBothBreachesOneFightDeep() {
        fleetAt(fracture.ingress);
        wallBothEgresses();

        assertThat(context().breaches())
                .containsEntry("frac2", StyxBreach.FIRST_FIGHT)
                .containsEntry("frac6", StyxBreach.FIRST_FIGHT)
                .doesNotContainKey(FractureScenario.STYX);
    }

    @Test
    void anAttackOnABreachEarnsAShareOfTheStyxMarch() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        TacticalPlanner.Context context = context();

        TacticalPlanner.Candidate best = bestOn(context, "frac2").orElseThrow();

        assertThat(best.terms().breach()).isPositive();
        assertThat(best.terms().breach())
                .isLessThanOrEqualTo(TacticalPlanner.stagePrize(
                        context, fracture.fracture(FractureScenario.STYX), game().getNeutral()));
        assertThat(context.attackPlan(fracture.fracture("frac2"))).isPresent();
        assertThat(bestOn(context, "frac6", sol()).orElseThrow().terms().breach())
                .isPositive();
    }

    @Test
    void withTheExperimentOffNothingIsABreach() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH));
        TacticalPlanner.Context context = context();

        assertThat(context.breaches()).isEmpty();
        assertThat(bestOn(context, "frac2").orElseThrow().terms().breach()).isZero();
        assertThat(StyxBreach.describe(game(), nekro())).isEqualTo("off");
    }

    @Test
    void withOneLaneOpenThereIsNoBreach() {
        fleetAt(fracture.ingress);
        pirateOn("frac2");
        TacticalPlanner.Context context = context();

        assertThat(context.breaches()).isEmpty();
        assertThat(bestOn(context, "frac2").map(found -> found.terms().breach()))
                .hasValueSatisfying(breach -> assertThat(breach).isZero());
        assertThat(StyxBreach.describe(game(), nekro())).isEqualTo("open");
    }

    // A Nekro destroyer already in the void beside Styx has its own route; the main fleet on the ingress is still
    // walled, so the breach still counts for an attack from the ingress alone.
    @Test
    void aStrayShipWithAnOpenRouteDoesNotHideTheWallFromTheMainFleet() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        fracture.ships("frac5", UnitType.Destroyer, 1);
        TacticalPlanner.Context context = context();

        assertThat(context.breaches()).containsKey("frac2");
        double fromIngress =
                TacticalPlanner.candidatePool(context, fracture.fracture("frac2"), game().getNeutral()).stream()
                        .filter(found -> found.strike().origins().equals(List.of(fracture.ingress)))
                        .mapToDouble(found -> found.terms().breach())
                        .max()
                        .orElseThrow();
        assertThat(fromIngress).isPositive();
    }

    @Test
    void inTheLikelyLastRoundABreachIsWorthNothing() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        game().setVp(10);
        fracture.board.test.points(sol(), 10);

        assertThat(bestOn(context(), "frac2").orElseThrow().terms().breach()).isZero();

        // Same board, with only the last-round gate lifted: the zero above comes from the gate.
        AiExperiments.disable(nekro(), Set.of(Experiment.LAST_ROUND_FUTURE));
        assertThat(bestOn(context(), "frac2").orElseThrow().terms().breach()).isPositive();
    }

    // A breach is a stage target even for a fleet the egress walls hold up for rounds, but its feasibility weighs the
    // fleet gathered within the Fracture stage lead, not the whole board over the ten-system march horizon.
    @Test
    void aBreachIsStagedOnTheFractureLeadNotTheMarchHorizon() {
        fleetAt(fracture.board.home);
        wallBothEgresses();
        TacticalPlanner.Context context = context();

        assertThat(TacticalPlanner.stageLead(context, sol(), fracture.fracture("frac6")))
                .isEqualTo(TacticalPlanner.stageLead(game().getNeutral()))
                .isLessThan(TacticalPlanner.STYX_MARCH_HORIZON);
    }

    // Two owners in one system make it a shared-system fight, never a breach.
    @Test
    void aSystemWithTwoOwnersIsNotABreach() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        solCruiserOn(fracture.fracture("frac2"));

        assertThat(context().breaches()).doesNotContainKey("frac2").containsKey("frac6");
    }

    @Test
    void aHomeSystemIsNeverABreach() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        solCruiserOn(fracture.board.home);

        assertThat(context().breaches()).doesNotContainKey(fracture.board.home.getPosition());
    }

    @Test
    void aStrikeOnStyxItselfEarnsNoBreach() {
        fracture.ships("frac3", UnitType.Dreadnought, 4);
        pirateOn("frac2");
        solCruiserOn(fracture.fracture("frac6"));

        assertThat(TacticalPlanner.candidatePool(
                        context(), fracture.fracture(FractureScenario.STYX), game().getNeutral()))
                .allSatisfy(found -> assertThat(found.terms().breach()).isZero());
    }

    // The fleet waits at home, one system further back: it cannot reach an egress this turn, so it stages toward one.
    @Test
    void aWalledSeatKeepsStagingTowardStyxThroughABreach() {
        fleetAt(fracture.board.home);
        wallBothEgresses();
        TacticalPlanner.Context context = context();

        assertThat(context.attackPlan(fracture.fracture("frac2"))).isEmpty();
        assertThat(TacticalPlanner.stageTargets(context).stream().map(Tile::getPosition))
                .containsAnyOf("frac2", "frac6");

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH));
        assertThat(TacticalPlanner.stageTargets(context()).stream().map(Tile::getPosition))
                .doesNotContain("frac2", "frac6");
    }

    // Sol also holds the ingress system: the fleet at home must fight there first, then at an egress, then reach Styx.
    // Pricing that chain recurses through the first-fight breaches and must terminate.
    @Test
    void aBlockedIngressBeforeBlockedEgressesIsATwoFightBreach() {
        fleetAt(fracture.board.home);
        wallBothEgresses();
        solCruiserOn(fracture.ingress);
        TacticalPlanner.Context context = context();

        assertThat(context.breaches())
                .containsEntry(fracture.ingress.getPosition(), StyxBreach.SECOND_FIGHT)
                .containsEntry("frac2", StyxBreach.FIRST_FIGHT);
        assertThatCode(() -> TacticalPlanner.stageTargets(context)).doesNotThrowAnyException();
        assertThat(StyxBreach.stagePrize(context, fracture.ingress)).isPositive();
        assertThat(bestOn(context, fracture.ingress.getPosition(), sol())
                        .orElseThrow()
                        .terms()
                        .breach())
                .isPositive();
    }

    @Test
    void cuttingTheLastOpenLaneCutsTheRoute() {
        fleetAt(fracture.ingress);
        solCruiserOn(fracture.fracture("frac6"));

        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac2")))
                .isTrue();
        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture(FractureScenario.STYX)))
                .isTrue();
    }

    // With both egresses walled no start reaches Styx, so no single lane cuts the route. A pirate posted on a breach
    // would still give that wall a second owner and end the breach, so a breach counts as cutting the route; a system
    // that is no breach does not. With STYX_FIGHT_THROUGH off nothing is a breach.
    @Test
    void aWalledSeatTreatsItsBreachesAsItsRoute() {
        fleetAt(fracture.ingress);
        wallBothEgresses();

        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac6")))
                .isTrue();
        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac1")))
                .isFalse();

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH));
        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac6")))
                .isFalse();
    }

    @Test
    void closingOneLaneLeavesTheOtherOpen() {
        fleetAt(fracture.ingress);

        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac2")))
                .isFalse();
        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac1")))
                .isFalse();
    }
}
