package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.GameHorizon;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// LAST_ROUND_SCORING, from game aiab9914b round 5: Hacan had a ready Styx strike, but a production that shifted ground
// forces toward Occupy the Fringe ranked above it. The secret could not be finished that round (the stack's system
// was activated by the production) and Sol won with Imperial during the action phase, so the progress was worth
// nothing and the Styx point was lost.
//
// The board: the Fracture next to Nekro's home, three dreadnoughts, a carrier and three infantry beside Styx on frac3
// (a ready strike, space win at least 0.9), Nekro holding Occupy the Fringe with a dock system (Qucenn with the dock
// and
// eight infantry, Rarron with one) and two carriers there. Sardakk is on nine with Imperial and Mecatol Rex, so it wins
// during the action phase: the round is likely the last and the status phase is unlikely to come.
class LastRoundScoringTest extends BaseTi4Test {

    private static final int IMPERIAL = 8;
    private static final String OCCUPY_THE_FRINGE = "otf";

    private FractureScenario fracture;
    private Tile dock;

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

    private void scoringOff() {
        AiExperiments.disable(nekro(), Set.of(Experiment.LAST_ROUND_SCORING));
    }

    private void rivalWinsWithImperial() {
        Player sardakk = fracture.board.sardakk;
        fracture.board.test.points(sardakk, 9);
        sardakk.addSC(IMPERIAL);
        fracture.board.test.place("18", "000");
        sardakk.addPlanet("mr");
    }

    private void readyStyxStrike() {
        Tile beside = fracture.fracture("frac3");
        fracture.ships(beside, UnitType.Dreadnought, 3);
        fracture.ships(beside, UnitType.Carrier, 1);
        fracture.ships(beside, UnitType.Infantry, 3);
    }

    private void fringeDock(int carriers, int stacked) {
        dock = fracture.board.test.place("29", fracture.board.beyondStaging());
        nekro().addPlanet("qucenn");
        nekro().addPlanet("rarron");
        fracture.board.test.units(dock, "qucenn", nekro(), UnitType.Spacedock, 1);
        fracture.board.test.units(dock, "qucenn", nekro(), UnitType.Infantry, 8);
        fracture.board.test.units(dock, "rarron", nekro(), UnitType.Infantry, stacked);
        if (carriers > 0) fracture.board.test.units(dock, "space", nekro(), UnitType.Carrier, carriers);
        nekro().setSecret(OCCUPY_THE_FRINGE);
        nekro().setTg(12);
    }

    private void the9914bBoard() {
        rivalWinsWithImperial();
        readyStyxStrike();
        fringeDock(2, 1);
    }

    private static int rankOf(List<TacticalPlan> ranked, Kind kind, String target) {
        for (int index = 0; index < ranked.size(); index++) {
            TacticalPlan plan = ranked.get(index);
            if (plan.kind() == kind && plan.target().equals(target)) return index;
        }
        return Integer.MAX_VALUE;
    }

    private Planet rarron() {
        return dock.getPlanetUnitHolders().stream()
                .filter(planet -> "rarron".equals(planet.getName()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void anImperialHolderOnNineLeavesAlmostNoStatusPhase() {
        the9914bBoard();

        assertThat(GameHorizon.likelyLastRound(game(), nekro())).isTrue();
        assertThat(GameHorizon.statusPhaseChance(game(), nekro())).isLessThan(0.05);
        assertThat(GameHorizon.statusPointShare(game(), nekro())).isLessThan(0.05);
        scoringOff();
        assertThat(GameHorizon.statusPointShare(game(), nekro())).isEqualTo(1.0);
    }

    // Once the status phase is scoring, the action phase is over: nobody can win before it any more, whatever WinOdds
    // says about the Imperial holder.
    @Test
    void duringStatusScoringTheStatusPhaseIsCertain() {
        the9914bBoard();
        game().setPhaseOfGame("statusScoring");

        assertThat(GameHorizon.statusPhaseChance(game(), nekro())).isEqualTo(1.0);
    }

    // Without a rival who can finish in the action phase the status phase comes for sure.
    @Test
    void withNobodyNearTheGoalTheStatusPhaseIsReached() {
        readyStyxStrike();

        assertThat(GameHorizon.statusPhaseChance(game(), nekro())).isCloseTo(1.0, within(1e-9));
        assertThat(GameHorizon.lastRoundScoring(game(), nekro())).isFalse();
    }

    // The 9914b case: with the flag off the Fringe production ranks above the Styx strike and is taken; with it on the
    // strike ranks first.
    // STYX_FORFEIT_CARGO is switched off with it in the off arm: its delay cost (the strike's score times the chance it
    // is gone by the next turn, about 1 here) also drops the production below the strike on its own.
    @Test
    void theStyxStrikeNowRanksAboveTheFringeProduction() {
        the9914bBoard();
        String dockPosition = dock.getPosition();
        List<TacticalPlan> on = TacticalPlanner.ranked(game(), nekro());
        Optional<TacticalPlan> bestOn = TacticalPlanner.best(game(), nekro());
        AiExperiments.disable(nekro(), Set.of(Experiment.LAST_ROUND_SCORING, Experiment.STYX_FORFEIT_CARGO));
        List<TacticalPlan> off = TacticalPlanner.ranked(game(), nekro());
        Optional<TacticalPlan> bestOff = TacticalPlanner.best(game(), nekro());

        assertThat(rankOf(off, Kind.PRODUCE, dockPosition)).isLessThan(rankOf(off, Kind.ATTACK, FractureScenario.STYX));
        assertThat(bestOff.orElseThrow().kind()).isEqualTo(Kind.PRODUCE);
        assertThat(rankOf(on, Kind.ATTACK, FractureScenario.STYX)).isLessThan(rankOf(on, Kind.PRODUCE, dockPosition));
        assertThat(bestOn.orElseThrow().kind()).isEqualTo(Kind.ATTACK);
        assertThat(bestOn.orElseThrow().target()).isEqualTo(FractureScenario.STYX);
    }

    // STYX_FORFEIT_CARGO alone (LAST_ROUND_SCORING off): the production pays for putting the strike off in a likely
    // last
    // round and ranks below it.
    @Test
    void theDelayCostAlonePutsTheStyxStrikeAboveTheFringeProduction() {
        the9914bBoard();
        String dockPosition = dock.getPosition();
        scoringOff();
        List<TacticalPlan> ranked = TacticalPlanner.ranked(game(), nekro());

        assertThat(rankOf(ranked, Kind.ATTACK, FractureScenario.STYX))
                .isLessThan(rankOf(ranked, Kind.PRODUCE, dockPosition));
    }

    // Partial Fringe progress onto the anchor is worth nothing in the likely last round (the stack's system is
    // activated by the drop), and a drop that completes the secret is worth only the chance the status phase comes.
    @Test
    void fringeDropsAreWorthOnlyWhatTheStatusPhaseCanScore() {
        the9914bBoard();
        double partialOn = GroundCampaign.of(game(), nekro()).fringeDropValue(rarron(), 3);
        double completingOn = GroundCampaign.of(game(), nekro()).fringeDropValue(rarron(), 8);
        double ferryOn = GroundCampaign.of(game(), nekro()).ferryPull(rarron(), 8);
        scoringOff();
        double partialOff = GroundCampaign.of(game(), nekro()).fringeDropValue(rarron(), 3);
        double completingOff = GroundCampaign.of(game(), nekro()).fringeDropValue(rarron(), 8);
        double ferryOff = GroundCampaign.of(game(), nekro()).ferryPull(rarron(), 8);

        assertThat(partialOn).isZero();
        assertThat(partialOff).isPositive();
        assertThat(completingOff).isPositive();
        assertThat(completingOn).isLessThan(0.05 * completingOff);
        assertThat(ferryOff).isPositive();
        assertThat(ferryOn).isLessThan(0.05 * ferryOff);
    }

    // ObjectiveValue: partial progress toward the Fringe stack is gated, a status-phase completion is discounted.
    @Test
    void objectiveProgressToAStatusPhaseSecretIsGated() {
        the9914bBoard();
        double partialOn = new ObjectiveValue(game(), nekro()).gainAt(OCCUPY_THE_FRINGE, 8);
        double completeOn = new ObjectiveValue(game(), nekro()).gainAt(OCCUPY_THE_FRINGE, 9);
        scoringOff();
        double partialOff = new ObjectiveValue(game(), nekro()).gainAt(OCCUPY_THE_FRINGE, 8);
        double completeOff = new ObjectiveValue(game(), nekro()).gainAt(OCCUPY_THE_FRINGE, 9);

        assertThat(partialOn).isZero();
        assertThat(partialOff).isPositive();
        assertThat(completeOff).isPositive();
        assertThat(completeOn).isLessThan(0.05 * completeOff);
    }

    // A carrier built for hauling Fringe ground forces sits under the command token of the dock it was built at, so in
    // the likely last round it hauls nothing: the enabler part of its value is gone.
    @Test
    void aHaulerCarrierLosesItsEnablerValueInTheLastRound() {
        rivalWinsWithImperial();
        fringeDock(0, 6);
        assertThat(GroundCampaign.of(game(), nekro()).haulerWanted(dock)).isTrue();
        Optional<Double> on = scoringCarrierValue();
        scoringOff();
        Optional<Double> off = scoringCarrierValue();

        assertThat(off).isPresent();
        assertThat(on).isPresent();
        assertThat(on.get()).isCloseTo(off.get() - 0.3 * ObjectiveValue.VICTORY_POINT_VALUE, within(1e-9));
    }

    private Optional<Double> scoringCarrierValue() {
        return ProductionPlanner.plan(game(), nekro(), dock).orders().stream()
                .filter(order -> order.type() == UnitType.Carrier && order.scoring())
                .map(ProductionPlanner.BuildOrder::value)
                .findFirst();
    }

    // The swap in plan selection: a PRODUCE that survives being done later steps behind a ready Styx strike, but only
    // when the strike is the best non-PRODUCE plan and only with the flag on.
    @Test
    void aReadyStyxStrikeGoesBeforeAProductionThatCanWait() {
        the9914bBoard();
        TacticalPlanner.Context context = new TacticalPlanner.Context(game(), nekro());
        TacticalPlan strike = TacticalPlanner.ranked(game(), nekro()).stream()
                .filter(plan -> plan.kind() == Kind.ATTACK && FractureScenario.STYX.equals(plan.target()))
                .findFirst()
                .orElseThrow();
        TacticalPlan production = new TacticalPlan(Kind.PRODUCE, dock.getPosition(), List.of(), Map.of(), 30);
        TacticalPlan biggerAttack = new TacticalPlan(Kind.ATTACK, "000", List.of(), Map.of(), strike.score() + 5);

        assertThat(TacticalPlanner.immediatePointBeforeProduction(context, List.of(production, strike), production))
                .contains(strike);
        assertThat(TacticalPlanner.immediatePointBeforeProduction(
                        context, List.of(production, biggerAttack, strike), production))
                .isEmpty();

        TacticalPlan productionAtStyx = new TacticalPlan(Kind.PRODUCE, FractureScenario.STYX, List.of(), Map.of(), 30);
        assertThat(TacticalPlanner.immediatePointBeforeProduction(
                        context, List.of(productionAtStyx, strike), productionAtStyx))
                .isEmpty();

        scoringOff();
        assertThat(TacticalPlanner.immediatePointBeforeProduction(
                        new TacticalPlanner.Context(game(), nekro()), List.of(production, strike), production))
                .isEmpty();
    }
}
