package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.Journey;
import ti4.ai.eval.MoveBudget;
import ti4.ai.eval.MovementGraph;
import ti4.ai.tactical.TacticalPlan.UnitMove;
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
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH, Experiment.STYX_WEAK_WALL));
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

        // Same board, with only the last-round gates lifted: the zero above comes from the gates. STYX_REACH_FLEET
        // prices the rounds left to reach Styx, and with Sol on ten no round is left.
        AiExperiments.disable(nekro(), Set.of(Experiment.LAST_ROUND_FUTURE, Experiment.STYX_REACH_FLEET));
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

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH, Experiment.STYX_WEAK_WALL));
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

        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH, Experiment.STYX_WEAK_WALL));
        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac6")))
                .isFalse();
    }

    private void yssarilFlagship() {
        nekro().removeOwnedUnitByID("nekro_flagship");
        nekro().addOwnedUnitByID("yssaril_flagship");
    }

    private Tile styx() {
        return fracture.fracture(FractureScenario.STYX);
    }

    private double breachFromIngress(TacticalPlanner.Context context, String position, Player opponent) {
        return TacticalPlanner.candidatePool(context, fracture.fracture(position), opponent).stream()
                .filter(found -> found.strike().origins().equals(List.of(fracture.ingress)))
                .mapToDouble(found -> found.terms().breach())
                .max()
                .orElse(0);
    }

    // SHIP_PASSAGE: Light/Wave Deflector lets every ship pass the pirate and the Sol cruiser, so nothing is walled. A
    // regression guard: MovementGraph honoured Light/Wave Deflector before SHIP_PASSAGE too.
    @Test
    void aSeatWithLightWaveDeflectorIsNeverWalledAndEarnsNoBreach() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        nekro().addTech("lwd");
        TacticalPlanner.Context context = context();

        assertThat(context.breaches()).isEmpty();
        assertThat(bestOn(context, "frac2").map(found -> found.terms().breach()))
                .hasValueSatisfying(breach -> assertThat(breach).isZero());
        assertThat(StyxBreach.describe(game(), nekro())).isEqualTo("open");
    }

    // The Yssaril flagship (move 2) carries three infantry; it may move through the pirate on frac2 and the Sol cruiser
    // on frac6, so the ingress has a route to Styx and is not walled. Home holds no ships, so it stays walled.
    @Test
    void aYssarilFlagshipWithInfantryReachesStyxPastBothWalls() {
        yssarilFlagship();
        fracture.ships(fracture.ingress, UnitType.Flagship, 1);
        fracture.ships(fracture.ingress, UnitType.Infantry, 3);
        wallBothEgresses();

        assertThat(StyxBreach.passesToStyx(game(), nekro(), fracture.ingress, styx()))
                .isTrue();
        assertThat(MovementGraph.distances(
                        game(),
                        nekro(),
                        fracture.ingress.getPosition(),
                        TacticalPlanner.STYX_MARCH_HORIZON,
                        Set.of(),
                        MovementGraph.Passage.THROUGH_SHIPS))
                .containsKey(FractureScenario.STYX);
        assertThat(StyxBreach.describe(game(), nekro())).startsWith("open");
        assertThat(breachFromIngress(context(), "frac2", game().getNeutral())).isZero();

        AiExperiments.disable(nekro(), Set.of(Experiment.SHIP_PASSAGE));
        assertThat(StyxBreach.passesToStyx(game(), nekro(), fracture.ingress, styx()))
                .isFalse();
        assertThat(StyxBreach.describe(game(), nekro())).doesNotStartWith("open");
    }

    // The Corsair passes when the active system holds another player's non-fighter ships: Styx holds neutral ships.
    @Test
    void aCorsairPassesIntoAStyxHeldByNeutralShips() {
        nekro().removeOwnedUnitByID("cruiser");
        nekro().addOwnedUnitByID("mentak_cruiser3");
        fracture.ships(fracture.ingress, UnitType.Cruiser, 2);
        fracture.ships("frac3", UnitType.Infantry, 2);
        wallBothEgresses();

        assertThat(StyxBreach.passesToStyx(game(), nekro(), fracture.ingress, styx()))
                .isTrue();
        assertThat(StyxBreach.describe(game(), nekro())).startsWith("open");
    }

    // Dreadnoughts beside a Yssaril flagship still cannot pass, so the ingress stays walled for them and the attack on
    // the egress keeps its breach value.
    @Test
    void shipsThatCannotPassStillEarnTheBreach() {
        yssarilFlagship();
        fleetAt(fracture.ingress);
        fracture.ships(fracture.ingress, UnitType.Flagship, 1);
        wallBothEgresses();
        TacticalPlanner.Context context = context();

        assertThat(StyxBreach.passesToStyx(game(), nekro(), fracture.ingress, styx()))
                .isFalse();
        assertThat(context.breaches()).containsKey("frac2");
        assertThat(breachFromIngress(context, "frac2", game().getNeutral())).isPositive();
    }

    // Only the Yssaril flagship sits on the ingress with Sol on frac6. Without passage frac2 is its last lane; the
    // flagship passes a pirate there, so a pirate on frac2 no longer cuts the route. Styx itself always does.
    @Test
    void aPirateDoesNotCutTheLaneOfAShipThatPassesIt() {
        yssarilFlagship();
        fracture.ships(fracture.ingress, UnitType.Flagship, 1);
        fracture.ships(fracture.ingress, UnitType.Infantry, 3);
        solCruiserOn(fracture.fracture("frac6"));

        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac2")))
                .isFalse();
        assertThat(StyxBreach.cutsRoute(game(), nekro(), styx())).isTrue();

        AiExperiments.disable(nekro(), Set.of(Experiment.SHIP_PASSAGE));
        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac2")))
                .isTrue();
    }

    // Sol holds Aerie Hololattice and a PDS on frac6, which no ship may pass, so frac2 is the seat's last lane. A
    // pirate
    // there would end movement for ordinary ships, but Light/Wave Deflector passes it, so it cuts nothing. With
    // SHIP_PASSAGE off the old check counts the pirate as a wall and refuses it.
    @Test
    void aPirateNeverCutsTheRouteOfASeatWithLightWaveDeflector() {
        fleetAt(fracture.ingress);
        Tile frac6 = fracture.fracture("frac6");
        sol().addTech("ah");
        String holder = frac6.getPlanetUnitHolders().isEmpty()
                ? "space"
                : frac6.getPlanetUnitHolders().iterator().next().getName();
        fracture.board.test.units(frac6, holder, sol(), UnitType.Pds, 1);
        nekro().addTech("lwd");

        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac2")))
                .isFalse();
        assertThat(StyxBreach.cutsRoute(game(), nekro(), styx())).isTrue();

        AiExperiments.disable(nekro(), Set.of(Experiment.SHIP_PASSAGE));
        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac2")))
                .isTrue();
    }

    @Test
    void closingOneLaneLeavesTheOtherOpen() {
        fleetAt(fracture.ingress);

        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac2")))
                .isFalse();
        assertThat(StyxBreach.cutsRoute(game(), nekro(), fracture.fracture("frac1")))
                .isFalse();
    }

    // A Sol cruiser on 401, beside the ingress, could be fought before frac2, but the fleet on the ingress already
    // reaches frac2 as an end point, so 401 is no second-fight breach.
    @Test
    void aWallBesideAReachableFirstFightIsNoSecondFight() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        solCruiserOn(game().getTileByPosition("401"));
        TacticalPlanner.Context context = context();

        assertThat(context.breaches()).containsKeys("frac2", "frac6").doesNotContainKey("401");
        assertThat(StyxBreach.stagePrize(context, game().getTileByPosition("401")))
                .isZero();
    }

    // Two fights deep, the ingress pays a discounted share of the frac2 breach only: never the planets, kills or
    // territory of the frac2 attack itself.
    @Test
    void aSecondFightPaysOnlyTheBreachPartOfTheFirstFight() {
        fleetAt(fracture.board.home);
        wallBothEgresses();
        solCruiserOn(fracture.ingress);
        TacticalPlanner.Context context = context();

        double second = StyxBreach.stagePrize(context, fracture.ingress);
        double first = StyxBreach.stagePrize(context, fracture.fracture("frac2"));

        assertThat(second).isPositive().isLessThanOrEqualTo(TacticalPlanner.FRACTURE_STEP_SHARE * first + 1e-9);
    }

    // The wall walls the fleet on the ingress off Styx. Once frac2 is cleared, the fleet reaches Styx within the
    // Fracture stage lead through it.
    @Test
    void aClearedWallLetsTheFleetBehindItReachStyx() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        Journey lead = Journey.rounds(3);

        assertThat(MoveBudget.shipsWithin(
                        game(), nekro(), styx(), lead, tile -> tile == fracture.ingress, type -> 1, 16))
                .isEmpty();
        assertThat(MoveBudget.shipsWithin(
                        game(),
                        nekro(),
                        styx(),
                        lead,
                        tile -> tile == fracture.ingress,
                        type -> 1,
                        16,
                        Set.of(),
                        Set.of("frac2")))
                .containsKey(fracture.ingress.getPosition());
        assertThat(StyxBreach.cleared(context(), fracture.fracture("frac2"))).containsExactly("frac2");
    }

    // A lone cruiser takes frac2; its single survivor is no march fleet, but the fleet waiting on the ingress joins
    // through the cleared wall, so the attack is worth close to the full march prize.
    @Test
    void aLoneAttackerOpensTheRouteForTheFleetBehindIt() {
        fleetAt(fracture.ingress);
        fracture.ships(fracture.ingress, UnitType.Cruiser, 1);
        wallBothEgresses();
        TacticalPlanner.Context context = context();
        Tile frac2 = fracture.fracture("frac2");
        Player neutral = game().getNeutral();
        List<UnitMove> cruiser = List.of(new UnitMove(fracture.ingress.getPosition(), "space", UnitType.Cruiser, 1));
        Strike strike = Strike.of(
                nekro(),
                frac2,
                neutral,
                List.of(fracture.ingress),
                cruiser,
                TacticalPlanner.rules(context, frac2, neutral, false));
        StrikeEstimate estimate = StrikeEvaluator.estimate(game(), nekro(), strike);

        double breach = StyxBreach.value(context, frac2, List.of(fracture.ingress), estimate, List.of(), cruiser);
        double prize = StyxBreach.stagePrize(context, frac2);

        assertThat(estimate.spaceWin()).isPositive();
        assertThat(prize).isPositive();
        assertThat(breach).isGreaterThanOrEqualTo(0.8 * estimate.spaceWin() * prize);
        assertThat(breach).isLessThanOrEqualTo(estimate.spaceWin() * prize + 1e-9);
    }

    // A carrier on the void (frac3) strikes frac2 with the three fighters and two infantry there; a second carrier
    // stays
    // on the void, one system from Styx. When it joins at Styx it must not carry the infantry that already left with
    // the attack, nor the fighters, which are among the survivors on frac2.
    @Test
    void unitsThatLeftWithTheAttackDoNotJoinAgainFromTheirOrigin() {
        fracture.ships("frac3", UnitType.Carrier, 2);
        fracture.ships("frac3", UnitType.Fighter, 3);
        fracture.ships("frac3", UnitType.Infantry, 2);
        wallBothEgresses();
        TacticalPlanner.Context context = context();
        Tile frac2 = fracture.fracture("frac2");
        String voidSystem = fracture.fracture("frac3").getPosition();
        List<UnitMove> departed = List.of(
                new UnitMove(voidSystem, "space", UnitType.Carrier, 1),
                new UnitMove(voidSystem, "space", UnitType.Fighter, 3),
                new UnitMove(voidSystem, "space", UnitType.Infantry, 2));
        List<UnitMove> survivors = List.of(
                new UnitMove(frac2.getPosition(), "space", UnitType.Carrier, 1),
                new UnitMove(frac2.getPosition(), "space", UnitType.Fighter, 3));
        Map<UnitType, Integer> ships = new EnumMap<>(UnitType.class);
        ships.put(UnitType.Carrier, 1);
        ships.put(UnitType.Fighter, 3);

        TacticalPlanner.Joined counted = TacticalPlanner.styxJoiners(
                context, styx(), frac2, survivors, List.of(), ships, departed.subList(0, 1));
        TacticalPlanner.Joined joined =
                TacticalPlanner.styxJoiners(context, styx(), frac2, survivors, List.of(), ships, departed);

        // Subtracting only the departed carrier, the staying carrier is credited with the infantry again.
        assertThat(counted.ships()).containsEntry(UnitType.Carrier, 2);
        assertThat(counted.ground()).isPositive();
        assertThat(joined.ships()).containsEntry(UnitType.Carrier, 2).containsEntry(UnitType.Fighter, 3);
        assertThat(joined.ground()).isZero();
    }

    @Test
    void withTheExperimentOffNoWallIsCleared() {
        fleetAt(fracture.ingress);
        wallBothEgresses();
        AiExperiments.disable(nekro(), Set.of(Experiment.STYX_FIGHT_THROUGH, Experiment.STYX_WEAK_WALL));

        assertThat(StyxBreach.cleared(context(), fracture.fracture("frac2"))).isEmpty();
        assertThat(StyxBreach.stagePrize(context(), fracture.fracture("frac2"))).isZero();
    }
}
