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
import ti4.ai.AiTestGame;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.service.map.FractureService;
import ti4.testUtils.BaseTi4Test;

// Cause 1c of the untaken-Styx diagnosis: a bigger attack elsewhere outranked a ready Styx strike (aiab9917a three
// times, gaps 2.9 to 21.3) and nothing charged it for taking the strike's fleet away. fractureStrikeForfeit skips Styx
// and styxMarchForfeit charges only the staging march value. STYX_STRIKE_FORFEIT charges such a plan
// max(march value, the strike's score) times the share of the strike's ships (by cost) that leave, so a near-equal
// attack loses to the strike while a win-denial attack far above it (aiab9925b, aiab9920a) still wins.
class StyxStrikeForfeitTest extends BaseTi4Test {

    private static final String STYX = "frac4";
    private static final String BESIDE_STYX = "frac3";
    private static final String EGRESS = "frac2";

    private AiTestGame test;
    private long modified = 1;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setRound(4);
        test.nekroHome();
        test.nekro.setTacticalCC(2);
        test.nekro.setFleetCC(12);
        test.aiIsActive("action");
        FractureService.spawnFracture(null, test.game);
        Tile beside = test.game.getTileByPosition(BESIDE_STYX);
        test.units(beside, "space", test.nekro, UnitType.Dreadnought, 5);
        test.units(beside, "space", test.nekro, UnitType.Carrier, 2);
        test.units(beside, "space", test.nekro, UnitType.Infantry, 6);
        changed();
    }

    private void changed() {
        test.game.setLastModifiedDate(modified++);
    }

    private void forfeitOff() {
        AiExperiments.disable(test.nekro, Set.of(Experiment.STYX_STRIKE_FORFEIT));
        changed();
    }

    private TacticalPlanner.Context context() {
        return new TacticalPlanner.Context(test.game, test.nekro);
    }

    private Optional<TacticalPlan> strike(TacticalPlanner.Context context) {
        return TacticalPlanner.readyStyxStrike(context, TacticalPlanner.ranked(test.game, test.nekro));
    }

    private static UnitMove ships(String origin, UnitType type, int count) {
        return new UnitMove(origin, BoardView.SPACE, type, count);
    }

    // An attack on the egress worth `score` that takes the whole Styx fleet (and its infantry) with it.
    private static TacticalPlan wholeFleetAttack(double score) {
        return new TacticalPlan(
                Kind.ATTACK,
                EGRESS,
                List.of(
                        ships(BESIDE_STYX, UnitType.Dreadnought, 5),
                        ships(BESIDE_STYX, UnitType.Carrier, 2),
                        ships(BESIDE_STYX, UnitType.Infantry, 6)),
                Map.of(),
                score);
    }

    private double charged(TacticalPlanner.Context context, TacticalPlan plan) {
        return plan.score() - TacticalPlanner.marchForfeitOf(context, plan, strike(context));
    }

    @Test
    void theStrikeBesideStyxIsReady() {
        Optional<TacticalPlan> strike = strike(context());

        assertThat(strike).isPresent();
        assertThat(strike.get().target()).isEqualTo(STYX);
        assertThat(strike.get().score()).isPositive();
    }

    @Test
    void withTheFlagOffThereIsNoReadyStrikeToCharge() {
        forfeitOff();

        assertThat(strike(context())).isEmpty();
    }

    // aiab9917a: attacks up to 21.3 above the strike took its fleet. With the flag off it pays only the march value
    // (about half the strike here) and still outranks the strike; with the flag on it pays the strike's whole score and
    // drops below it.
    @Test
    void aNearlyEqualAttackThatTakesTheFleetLosesToTheStrike() {
        TacticalPlanner.Context context = context();
        double strikeScore = strike(context).orElseThrow().score();
        TacticalPlan attack = wholeFleetAttack(strikeScore + 10);

        assertThat(charged(context, attack)).isLessThan(strikeScore);

        forfeitOff();
        TacticalPlanner.Context off = context();
        assertThat(charged(off, attack)).isGreaterThan(strikeScore);
    }

    // aiab9925b / aiab9920a: a win-denial attack more than twice the strike's score still outranks it.
    @Test
    void aBigWinDenialAttackStillOutranksTheStrike() {
        TacticalPlanner.Context context = context();
        double strikeScore = strike(context).orElseThrow().score();
        TacticalPlan denial = wholeFleetAttack(2 * strikeScore + 5);

        assertThat(charged(context, denial)).isGreaterThan(strikeScore);
    }

    // Two of five dreadnoughts leave: the charge is the strike's score times their share of the fleet's cost.
    @Test
    void aPartialDetachmentPaysItsShareOfTheStrike() {
        TacticalPlanner.Context context = context();
        TacticalPlan strike = strike(context).orElseThrow();
        TacticalPlan detachment = new TacticalPlan(
                Kind.ATTACK, EGRESS, List.of(ships(BESIDE_STYX, UnitType.Dreadnought, 2)), Map.of(), 10);
        double dreadnought =
                TacticalPlanner.fleetCost(test.nekro, List.of(ships(BESIDE_STYX, UnitType.Dreadnought, 1)));
        double carrier = TacticalPlanner.fleetCost(test.nekro, List.of(ships(BESIDE_STYX, UnitType.Carrier, 1)));
        double share = 2 * dreadnought / (5 * dreadnought + 2 * carrier);

        assertThat(TacticalPlanner.strikeForfeit(context, detachment, strike))
                .isCloseTo(strike.score() * share, within(1e-6));
    }

    // The strike holds two of the five dreadnoughts back. Moving those two leaves the strike intact and pays nothing;
    // moving three takes one of the strike's own dreadnoughts and pays for that one only.
    @Test
    void shipsTheStrikeHoldsBackLeaveWithoutCharge() {
        TacticalPlanner.Context context = context();
        TacticalPlan strike = new TacticalPlan(
                Kind.ATTACK,
                STYX,
                List.of(ships(BESIDE_STYX, UnitType.Dreadnought, 3), ships(BESIDE_STYX, UnitType.Carrier, 2)),
                Map.of(),
                16);
        TacticalPlan spares = new TacticalPlan(
                Kind.ATTACK, EGRESS, List.of(ships(BESIDE_STYX, UnitType.Dreadnought, 2)), Map.of(), 10);
        TacticalPlan oneTooMany = new TacticalPlan(
                Kind.ATTACK, EGRESS, List.of(ships(BESIDE_STYX, UnitType.Dreadnought, 3)), Map.of(), 10);
        double dreadnought =
                TacticalPlanner.fleetCost(test.nekro, List.of(ships(BESIDE_STYX, UnitType.Dreadnought, 1)));
        double carrier = TacticalPlanner.fleetCost(test.nekro, List.of(ships(BESIDE_STYX, UnitType.Carrier, 1)));
        double oneShare = dreadnought / (3 * dreadnought + 2 * carrier);

        // Taking the whole stack takes every ship the strike uses, so it pays the full charge.
        double whole = TacticalPlanner.strikeForfeit(context, wholeFleetAttack(0), strike);

        assertThat(whole).isGreaterThanOrEqualTo(16);
        assertThat(TacticalPlanner.strikeForfeit(context, spares, strike)).isZero();
        assertThat(TacticalPlanner.strikeForfeit(context, oneTooMany, strike))
                .isCloseTo(whole * oneShare, within(1e-6));
    }

    @Test
    void theStrikeItselfAndPlansThatLeaveItsFleetAlonePayNothing() {
        TacticalPlanner.Context context = context();
        TacticalPlan strike = strike(context).orElseThrow();
        TacticalPlan elsewhere = new TacticalPlan(
                Kind.ATTACK, EGRESS, List.of(ships(AiTestGame.HOME, UnitType.Dreadnought, 2)), Map.of(), 10);

        assertThat(TacticalPlanner.strikeForfeit(context, strike, strike)).isZero();
        assertThat(TacticalPlanner.strikeForfeit(context, elsewhere, strike)).isZero();
    }

    // Hold the door: a strike-ready fleet on an ingress system (not a Fracture tile, so styxMarchForfeit skips it)
    // that a plan moves away is charged the strike it gives up.
    @Test
    void movingAStrikeReadyFleetOffTheIngressIsCharged() {
        FractureScenario fracture = new FractureScenario();
        String ingress = fracture.ingress.getPosition();
        fracture.ships(fracture.ingress, UnitType.Dreadnought, 6);
        fracture.ships(fracture.ingress, UnitType.Carrier, 2);
        fracture.board.test.units(fracture.ingress, "space", fracture.nekro(), UnitType.Infantry, 6);
        fracture.board.test.game.setLastModifiedDate(99);
        TacticalPlan strike = new TacticalPlan(
                Kind.ATTACK,
                STYX,
                List.of(
                        ships(ingress, UnitType.Dreadnought, 6),
                        ships(ingress, UnitType.Carrier, 2),
                        ships(ingress, UnitType.Infantry, 6)),
                Map.of("styx", 6),
                15);
        TacticalPlan away = new TacticalPlan(
                Kind.ATTACK,
                fracture.board.stagingPosition,
                List.of(ships(ingress, UnitType.Dreadnought, 6), ships(ingress, UnitType.Carrier, 2)),
                Map.of(),
                18);
        TacticalPlanner.Context context = new TacticalPlanner.Context(fracture.board.test.game, fracture.nekro());
        assertThat(ReadyStyxStrike.isReady(fracture.board.test.game, fracture.nekro(), strike))
                .isTrue();
        assertThat(TacticalPlanner.readyStyxStrike(context, List.of(strike, away)))
                .contains(strike);

        double uncharged = TacticalPlanner.marchForfeitOf(context, away, Optional.empty());
        double charged = TacticalPlanner.marchForfeitOf(context, away, Optional.of(strike));

        assertThat(charged).isGreaterThanOrEqualTo(15);
        assertThat(away.score() - charged).isLessThan(strike.score());
        assertThat(away.score() - uncharged).isGreaterThan(strike.score());
    }
}
