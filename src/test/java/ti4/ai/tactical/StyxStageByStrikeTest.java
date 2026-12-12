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
import ti4.ai.nekro.CommandTokenPolicy;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Group A of the untaken-Styx diagnosis (12 of 15 untaken games): a weak stack parked in a void next to Styx was valued
// as if its strike were certain (GatherProgress gives the whole prize at space win 0.5, and a stack at its fleet limit
// gets no joiners), so nothing ever reinforced it. STYX_STAGE_BY_STRIKE caps the stage future by the strike the stack
// can actually make, adds a reinforcement plan priced by the space win it adds, and asks for a fleet token when only
// the fleet limit keeps the stack short of a ready strike.
class StyxStageByStrikeTest extends BaseTi4Test {

    private static final String VOID = "frac3";
    private static final String EGRESS = "frac2";

    private FractureScenario fracture;
    private Game game;
    private Player nekro;
    private long modified = 1;

    @BeforeEach
    void setUp() {
        fracture = new FractureScenario();
        game = fracture.board.test.game;
        nekro = fracture.nekro();
        game.setName("styxStageByStrike");
        fracture.board.test.aiIsActive("action");
    }

    private void changed() {
        game.setLastModifiedDate(modified++);
    }

    private void flagOff() {
        AiExperiments.disable(nekro, Set.of(Experiment.STYX_STAGE_BY_STRIKE));
        changed();
    }

    private TacticalPlanner.Context context() {
        return new TacticalPlanner.Context(game, nekro);
    }

    private Tile styx() {
        return fracture.fracture(FractureScenario.STYX);
    }

    private Tile voidTile() {
        return fracture.fracture(VOID);
    }

    private Player neutral() {
        return TacticalPlanner.singleOpponent(game, nekro, styx());
    }

    private List<TacticalPlan> reinforcements() {
        return TacticalPlanner.styxReinforcements(context(), tile -> TacticalPlanner.activatable(game, nekro, tile));
    }

    // Dreadnoughts and a carrier with four infantry parked in the void next to Styx (2 dreadnoughts, 1 destroyer).
    private void parkInTheVoid(int dreadnoughts) {
        fracture.ships(VOID, UnitType.Dreadnought, dreadnoughts);
        fracture.ships(VOID, UnitType.Carrier, 1);
        fracture.board.test.units(voidTile(), "space", nekro, UnitType.Infantry, 4);
        changed();
    }

    private double parkedFuture() {
        return TacticalPlanner.futureScore(context(), styx(), neutral(), voidTile(), List.of(), List.of());
    }

    // Two dreadnoughts and a carrier at the fleet limit win Styx space about a third of the time. With the flag off the
    // stack's future is about two thirds of the prize; on, it is at most prize x (space win / 0.9) x ground win.
    @Test
    void aWeakStackAtItsFleetLimitIsNotValuedAsACertainStrike() {
        parkInTheVoid(2);
        nekro.setFleetCC(3);
        changed();
        TacticalPlanner.Context context = context();
        StyxStageByStrike.Odds odds =
                TacticalPlanner.styxStackOdds(context, styx(), neutral(), voidTile(), List.of(), List.of());
        double prize = TacticalPlanner.stagePrize(context, styx(), neutral());
        assertThat(odds.spaceWin()).isBetween(0.2, 0.5);
        assertThat(TacticalPlanner.styxSpaceWinAfterGrowth(
                        context, styx(), neutral(), voidTile(), List.of(), List.of()))
                .as("no room under the fleet limit, so nothing joins")
                .isCloseTo(odds.spaceWin(), within(1e-9));

        double on = parkedFuture();
        assertThat(on).isLessThanOrEqualTo(StyxStageByStrike.cap(prize, odds.spaceWin(), odds.groundWin()) + 1e-9);

        flagOff();
        double off = parkedFuture();
        assertThat(on).isLessThan(off * 0.6);
    }

    // Three dreadnoughts already make a ready strike (space win at least 0.9), so the cap barely bites.
    @Test
    void aReadyStackKeepsNearlyItsWholeFuture() {
        parkInTheVoid(3);
        nekro.setFleetCC(4);
        changed();
        double on = parkedFuture();

        flagOff();
        assertThat(on).isGreaterThan(parkedFuture() * 0.9);
    }

    // Two more dreadnoughts wait in the egress, one system back. On, a reinforcement plan moves them into the parked
    // stack for the space win they add; it is the top plan and outscores the same move with the flag off.
    @Test
    void dreadnoughtsInTheEgressReinforceTheParkedStack() {
        parkInTheVoid(2);
        fracture.ships(EGRESS, UnitType.Dreadnought, 2);
        changed();

        List<TacticalPlan> reinforcements = reinforcements();
        assertThat(reinforcements).hasSize(1);
        TacticalPlan reinforce = reinforcements.getFirst();
        assertThat(reinforce.kind()).isEqualTo(Kind.STAGE);
        assertThat(reinforce.target()).isEqualTo(VOID);
        assertThat(reinforce.moves())
                .anyMatch(move -> EGRESS.equals(move.origin()) && move.type() == UnitType.Dreadnought);
        TacticalPlan on = TacticalPlanner.ranked(game, nekro).getFirst();
        assertThat(on.target()).isEqualTo(VOID);

        flagOff();
        assertThat(reinforcements()).isEmpty();
        TacticalPlan off = TacticalPlanner.ranked(game, nekro).getFirst();
        assertThat(off.target()).isEqualTo(VOID);
        assertThat(on.score()).isGreaterThan(off.score() + 2);
    }

    // The stack is at its fleet limit: no reinforcement can enter the void.
    @Test
    void aReinforcementRespectsTheFleetLimit() {
        parkInTheVoid(2);
        fracture.ships(EGRESS, UnitType.Dreadnought, 2);
        nekro.setFleetCC(3);
        changed();

        assertThat(reinforcements()).isEmpty();
    }

    // In the status phase a stack of four ships (already the four-ship taking fleet the token policy asks for) is short
    // of a ready strike only because of the fleet limit: a dreadnought in the egress could join next round. With 6
    // tokens the seat asks for a fifth fleet token; with the flag off its next token goes to strategy.
    @Test
    void aStackShortOnlyByTheFleetLimitAsksForAFleetToken() {
        parkInTheVoid(2);
        fracture.ships(VOID, UnitType.Destroyer, 1);
        fracture.ships(EGRESS, UnitType.Dreadnought, 2);
        nekro.setFleetCC(4);
        nekro.setTacticalCC(2);
        nekro.setStrategicCC(1);
        game.setPhaseOfGame("status");
        changed();

        assertThat(StyxStageByStrike.fleetTokensWanted(game, nekro)).isEqualTo(1);
        assertThat(CommandTokenPolicy.poolToGrow(game, nekro)).isEqualTo("increase_fleet_cc");

        flagOff();
        assertThat(StyxStageByStrike.fleetTokensWanted(game, nekro)).isZero();
        assertThat(CommandTokenPolicy.poolToGrow(game, nekro)).isNotEqualTo("increase_fleet_cc");
    }

    // Once the fifth fleet token is in place the stack reaches a ready strike with next round's joiner; the policy must
    // keep that token rather than move it back out as surplus while it redistributes.
    @Test
    void theAddedFleetTokenIsNotRedistributedAway() {
        parkInTheVoid(2);
        fracture.ships(VOID, UnitType.Destroyer, 1);
        fracture.ships(EGRESS, UnitType.Dreadnought, 2);
        nekro.setFleetCC(5);
        nekro.setTacticalCC(2);
        nekro.setStrategicCC(1);
        game.setPhaseOfGame("status");
        changed();

        assertThat(CommandTokenPolicy.ideal(game, nekro, 8).get(CommandTokenPolicy.Pool.FLEET))
                .isGreaterThanOrEqualTo(5);
        assertThat(CommandTokenPolicy.poolToRedistributeFrom(game, nekro))
                .isNotEqualTo(Optional.of("decrease_fleet_cc"));
    }

    // A stack carrying one infantry against Styx three can land later with the rest, so its ground win is never below
    // the later-landing share a stack carrying nothing gets: carrying ground must not lower the cap.
    @Test
    void carryingAFewInfantryNeverLowersTheGroundWin() {
        StrikeEstimate weakLanding = new StrikeEstimate(
                0.6, false, true, true, Map.of(), Map.of("styx", 0.05), Map.of(), 0, 0, 0, 0, 0, 0, Map.of());
        double later = 0.5;
        assertThat(StyxStageByStrike.groundWin(weakLanding, 1, later)).isEqualTo(later);
        assertThat(StyxStageByStrike.groundWin(weakLanding, 0, later)).isEqualTo(later);
    }

    // With only 3 tokens (all fleet) the seat asks for no Styx fleet token, so the next one goes elsewhere.
    @Test
    void aSeatWithFewTokensDoesNotStarveItsOtherPools() {
        parkInTheVoid(2);
        fracture.ships(EGRESS, UnitType.Dreadnought, 2);
        nekro.setFleetCC(3);
        nekro.setTacticalCC(0);
        nekro.setStrategicCC(0);
        game.setPhaseOfGame("status");
        changed();

        assertThat(StyxStageByStrike.fleetTokensWanted(game, nekro)).isPositive();
        assertThat(CommandTokenPolicy.poolToGrow(game, nekro)).isNotEqualTo("increase_fleet_cc");
    }

    // A ready stack needs no extra fleet token.
    @Test
    void aReadyStackAsksForNoFleetToken() {
        parkInTheVoid(3);
        fracture.ships(EGRESS, UnitType.Dreadnought, 2);
        nekro.setFleetCC(4);
        game.setPhaseOfGame("status");
        changed();

        assertThat(StyxStageByStrike.fleetTokensWanted(game, nekro)).isZero();
    }
}
