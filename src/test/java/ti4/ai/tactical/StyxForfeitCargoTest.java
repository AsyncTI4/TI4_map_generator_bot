package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.eval.BoardView;
import ti4.ai.scoring.WinOdds;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.service.map.FractureService;
import ti4.testUtils.BaseTi4Test;

// Group C of the untaken-Styx diagnosis: ready Styx strikes outranked by other plans (aiab9910b PRODUCE, 9918a ATTACK,
// 9920a RAID, 9928b ATTACK, 9921a EXPAND). STYX_FORFEIT_CARGO extends STYX_STRIKE_FORFEIT three ways:
// 1. the forfeit also prices the strike's ground forces a plan carries off, including those on the origin's planets
//    (9921a: EXPAND@104 took a carrier and 4 of the 5 infantry from Mecatol and was charged only the carrier);
// 2. Warfare's token-free action (bestForWarfare) pays the same march and strike forfeits as a tactical action;
// 3. a plan that leaves the strike intact but comes first pays strike score x P(strike gone by the next turn),
//    with P = lastRoundChance + counter/value clipped to [0, 1].
class StyxForfeitCargoTest extends BaseTi4Test {

    private static final String STYX = "frac4";
    private static final String BESIDE_STYX = "frac3";
    private static final String EGRESS = "frac2";

    private static UnitMove ships(String origin, UnitType type, int count) {
        return new UnitMove(origin, BoardView.SPACE, type, count);
    }

    private static void cargoOff(Player seat) {
        AiExperiments.disable(seat, Set.of(Experiment.STYX_FORFEIT_CARGO));
    }

    // Cause 1: a strike-ready stack on an ingress with its infantry on the ingress planet. An expansion that takes the
    // infantry (not the ships) used to pay nothing; now it pays the infantry's share of the strike.
    static final class IngressPlanet {
        final FractureScenario fracture = new FractureScenario();
        final String ingress = fracture.ingress.getPosition();
        final String planet = fracture.ingress.getPlanetUnitHolders().getFirst().getName();
        final TacticalPlan strike;

        IngressPlanet() {
            fracture.ships(fracture.ingress, UnitType.Dreadnought, 6);
            fracture.ships(fracture.ingress, UnitType.Carrier, 2);
            fracture.board.test.units(fracture.ingress, planet, fracture.nekro(), UnitType.Infantry, 6);
            fracture.board.test.game.setLastModifiedDate(99);
            strike = new TacticalPlan(
                    Kind.ATTACK,
                    STYX,
                    List.of(
                            ships(ingress, UnitType.Dreadnought, 6),
                            ships(ingress, UnitType.Carrier, 2),
                            new UnitMove(ingress, planet, UnitType.Infantry, 6)),
                    Map.of("styx", 6),
                    15);
        }

        TacticalPlan expansionTaking(int infantry) {
            return new TacticalPlan(
                    Kind.EXPAND,
                    fracture.board.stagingPosition,
                    List.of(new UnitMove(ingress, planet, UnitType.Infantry, infantry)),
                    Map.of(),
                    18);
        }

        TacticalPlanner.Context context() {
            return new TacticalPlanner.Context(fracture.board.test.game, fracture.nekro());
        }
    }

    @Test
    void takingTheStrikesInfantryOffTheIngressPlanetPaysTheirShare() {
        IngressPlanet board = new IngressPlanet();
        TacticalPlanner.Context context = board.context();
        assertThat(ReadyStyxStrike.isReady(board.fracture.board.test.game, board.fracture.nekro(), board.strike))
                .isTrue();

        double fourOfSix = TacticalPlanner.strikeForfeit(context, board.expansionTaking(4), board.strike);

        assertThat(fourOfSix).isGreaterThanOrEqualTo(15 * 4.0 / 6 - 1e-9);
        double allSix = TacticalPlanner.strikeForfeit(context, board.expansionTaking(6), board.strike);
        assertThat(allSix).isCloseTo(fourOfSix * 6 / 4, within(1e-6));
    }

    @Test
    void withTheFlagOffTakingOnlyTheInfantryIsFree() {
        IngressPlanet board = new IngressPlanet();
        cargoOff(board.fracture.nekro());

        assertThat(TacticalPlanner.strikeForfeit(board.context(), board.expansionTaking(4), board.strike))
                .isZero();
    }

    // Infantry the strike does not need may leave for free: 8 on the planet, the strike carries 6, so 2 are spare.
    @Test
    void spareInfantryOnThePlanetLeaveWithoutCharge() {
        IngressPlanet board = new IngressPlanet();
        board.fracture.board.test.units(
                board.fracture.ingress, board.planet, board.fracture.nekro(), UnitType.Infantry, 2);
        board.fracture.board.test.game.setLastModifiedDate(100);
        TacticalPlanner.Context context = board.context();

        assertThat(TacticalPlanner.strikeForfeit(context, board.expansionTaking(2), board.strike))
                .isZero();
        assertThat(TacticalPlanner.strikeForfeit(context, board.expansionTaking(3), board.strike))
                .isPositive();
    }

    // Causes 2 and 3 on the StyxStrikeForfeitTest board: five dreadnoughts, two carriers and six infantry beside Styx.
    static final class BesideStyx {
        final AiTestGame test = new AiTestGame();
        final Player rival;
        private long modified = 1;

        BesideStyx() {
            test.game.setRound(4);
            test.game.setVp(10);
            test.nekroHome();
            test.nekro.setTacticalCC(2);
            test.nekro.setFleetCC(12);
            rival = test.addSeat("200000000000000002", "sardakk", "red");
            test.aiIsActive("action");
            FractureService.spawnFracture(null, test.game);
            Tile beside = test.game.getTileByPosition(BESIDE_STYX);
            test.units(beside, "space", test.nekro, UnitType.Dreadnought, 5);
            test.units(beside, "space", test.nekro, UnitType.Carrier, 2);
            test.units(beside, "space", test.nekro, UnitType.Infantry, 6);
            changed();
        }

        void changed() {
            test.game.setLastModifiedDate(modified++);
        }

        TacticalPlanner.Context context() {
            return new TacticalPlanner.Context(test.game, test.nekro);
        }

        Optional<TacticalPlan> strike(TacticalPlanner.Context context) {
            return TacticalPlanner.readyStyxStrike(context, TacticalPlanner.ranked(test.game, test.nekro));
        }

        // A plan at home that leaves the strike's fleet alone (a PRODUCE, RAID or ATTACK elsewhere).
        static TacticalPlan elsewhere(double score) {
            return new TacticalPlan(Kind.PRODUCE, AiTestGame.HOME, List.of(), Map.of(), score);
        }

        double charged(TacticalPlanner.Context context, TacticalPlan plan) {
            return plan.score() - TacticalPlanner.marchForfeitOf(context, plan, strike(context));
        }
    }

    @Test
    void aPlanThatPutsTheStrikeOffPaysTheChanceItIsGone() {
        BesideStyx board = new BesideStyx();
        TacticalPlanner.Context context = board.context();
        TacticalPlan strike = board.strike(context).orElseThrow();
        TacticalPlan produce = BesideStyx.elsewhere(10);
        double chance = TacticalPlanner.strikeGoneChance(context, strike);

        assertThat(chance).isBetween(0.0, 1.0);
        assertThat(TacticalPlanner.strikeDelayCost(context, produce, strike))
                .isCloseTo(strike.score() * chance, within(1e-6));
        assertThat(TacticalPlanner.strikeDelayCost(context, strike, strike)).isZero();
        assertThat(TacticalPlanner.marchForfeitOf(context, produce, Optional.of(strike)))
                .isCloseTo(strike.score() * chance, within(1e-6));
    }

    @Test
    void withTheFlagOffAPlanThatLeavesTheStrikeAlonePaysNothing() {
        BesideStyx board = new BesideStyx();
        cargoOff(board.test.nekro);
        board.changed();
        TacticalPlanner.Context context = board.context();
        TacticalPlan strike = board.strike(context).orElseThrow();

        assertThat(TacticalPlanner.marchForfeitOf(context, BesideStyx.elsewhere(10), Optional.of(strike)))
                .isZero();
    }

    // WinOdds forced to say a rival at 9 VP finishes this round with the given chance.
    private static MockedStatic<WinOdds> rivalFinishes(double chance) {
        MockedStatic<WinOdds> odds = Mockito.mockStatic(WinOdds.class, Mockito.CALLS_REAL_METHODS);
        odds.when(() -> WinOdds.reachesGoal(any(), any(), any())).thenReturn(chance);
        return odds;
    }

    private static BesideStyx rivalAtNine() {
        BesideStyx board = new BesideStyx();
        board.test.points(board.rival, 9);
        board.changed();
        return board;
    }

    // A rival about to win makes this round likely the last, so putting the strike off costs more.
    @Test
    void theDelayCostRisesWhenARivalIsCloseToWinning() {
        BesideStyx early = new BesideStyx();
        TacticalPlanner.Context quiet = early.context();
        TacticalPlan quietStrike = early.strike(quiet).orElseThrow();
        double quietChance = TacticalPlanner.strikeGoneChance(quiet, quietStrike);

        try (MockedStatic<WinOdds> ignored = rivalFinishes(0.6)) {
            BesideStyx late = rivalAtNine();
            TacticalPlanner.Context pressed = late.context();
            TacticalPlan pressedStrike = late.strike(pressed).orElseThrow();
            double pressedChance = TacticalPlanner.strikeGoneChance(pressed, pressedStrike);

            assertThat(pressed.lastRoundChance()).isGreaterThan(quiet.lastRoundChance());
            assertThat(pressedChance).isGreaterThan(quietChance);
            assertThat(pressedChance).isLessThanOrEqualTo(1.0);
        }
    }

    // aiab9920a RAID@000 10.12 over a strike of 5.80: a plan a little above the strike drops below it in a likely last
    // round, while a win-denial attack on a seat at 9 VP far above the strike still outranks it, whether it takes the
    // strike's whole fleet or leaves it alone.
    @Test
    void aBigWinDenialAttackOnASeatAtNineStillWins() {
        try (MockedStatic<WinOdds> ignored = rivalFinishes(0.9)) {
            BesideStyx board = rivalAtNine();
            TacticalPlanner.Context context = board.context();
            double strikeScore = board.strike(context).orElseThrow().score();
            TacticalPlan leaving = new TacticalPlan(
                    Kind.ATTACK,
                    EGRESS,
                    List.of(
                            ships(BESIDE_STYX, UnitType.Dreadnought, 5),
                            ships(BESIDE_STYX, UnitType.Carrier, 2),
                            ships(BESIDE_STYX, UnitType.Infantry, 6)),
                    Map.of(),
                    2 * strikeScore + 5);
            TacticalPlan away =
                    new TacticalPlan(Kind.ATTACK, AiTestGame.HOME, List.of(), Map.of(), 2 * strikeScore + 5);

            assertThat(board.charged(context, leaving)).isGreaterThan(strikeScore);
            assertThat(board.charged(context, away)).isGreaterThan(strikeScore);
        }
    }

    @Test
    void aPlanJustAboveTheStrikeDropsBelowItWhenTheRoundIsLikelyTheLast() {
        try (MockedStatic<WinOdds> ignored = rivalFinishes(0.9)) {
            BesideStyx board = rivalAtNine();
            TacticalPlanner.Context context = board.context();
            TacticalPlan strike = board.strike(context).orElseThrow();
            double chance = TacticalPlanner.strikeGoneChance(context, strike);
            TacticalPlan raid = BesideStyx.elsewhere(strike.score() * (1 + chance / 2));

            assertThat(chance).isGreaterThanOrEqualTo(0.9);
            assertThat(board.charged(context, raid)).isLessThan(strike.score());

            cargoOff(board.test.nekro);
            board.changed();
            TacticalPlanner.Context off = board.context();
            assertThat(board.charged(off, raid)).isGreaterThan(strike.score());
        }
    }

    // Cause 2: the Warfare (token-free) ranking now pays the same forfeits as a tactical action. A plan that strips the
    // strike's fleet pays the full strike charge; the strike itself pays nothing.
    @Test
    void warfareRankingChargesAPlanThatStripsTheStrike() {
        BesideStyx board = new BesideStyx();
        TacticalPlanner.Context context = TacticalPlanner.Context.tokenFree(board.test.game, board.test.nekro);
        TacticalPlan strike = board.strike(board.context()).orElseThrow();
        TacticalPlan stripping = new TacticalPlan(
                Kind.ATTACK,
                EGRESS,
                List.of(
                        ships(BESIDE_STYX, UnitType.Dreadnought, 5),
                        ships(BESIDE_STYX, UnitType.Carrier, 2),
                        ships(BESIDE_STYX, UnitType.Infantry, 6)),
                Map.of(),
                strike.score() + 5);

        List<TacticalPlan> charged = TacticalPlanner.withForfeits(context, List.of(strike, stripping))
                .toList();

        assertThat(charged.get(0).score()).isEqualTo(strike.score());
        assertThat(charged.get(1).score()).isLessThan(strike.score());
    }

    // With the flag off Warfare's pick is unchanged: the Styx strike here either way, at the same score.
    @Test
    void warfarePicksTheSameWithTheFlagOff() {
        BesideStyx board = new BesideStyx();
        Optional<TacticalPlan> on = TacticalPlanner.bestForWarfare(board.test.game, board.test.nekro);

        cargoOff(board.test.nekro);
        board.changed();
        Optional<TacticalPlan> off = TacticalPlanner.bestForWarfare(board.test.game, board.test.nekro);

        assertThat(on.map(TacticalPlan::target)).contains(STYX);
        assertThat(off.map(TacticalPlan::target)).contains(STYX);
        assertThat(on.orElseThrow().score()).isEqualTo(off.orElseThrow().score());
    }
}
