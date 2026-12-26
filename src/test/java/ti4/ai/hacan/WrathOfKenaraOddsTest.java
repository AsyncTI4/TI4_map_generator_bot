package ti4.ai.hacan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.eval.CombatOdds;
import ti4.ai.eval.CombatOdds.Combatant;
import ti4.ai.eval.CombatOdds.Force;
import ti4.ai.eval.DecidingSeat;
import ti4.ai.tactical.CombatForecast;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// Wrath of Kenara: "After you roll a die during a space combat in this system, you may spend 1 trade good to apply +1
// to the result." The odds let the Hacan side turn dice that missed by exactly one into hits, up to its spare trade
// goods, assuming each round spends the expected number of near misses (rounded up) so the budget shrinks.
class WrathOfKenaraOddsTest extends BaseTi4Test {

    private static final String SPACE = "space";
    private static final String LODOR = "lodor";

    private AiTestGame test;
    private Player hacan;
    private Tile tile;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        hacan = test.addSeat(AiTestGame.SECOND_AI_ID, "hacan", "yellow");
        test.isActive(hacan, "action");
        tile = test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
        test.game.setActiveSystem(tile.getPosition());
    }

    private double hacanAttackWins() {
        return CombatForecast.spaceOutlook(test.game, hacan, tile.getPosition())
                .orElseThrow()
                .win();
    }

    private void flagshipAndCarriersAgainstCruisers() {
        test.units(tile, SPACE, hacan, UnitType.Flagship, 1);
        test.units(tile, SPACE, hacan, UnitType.Carrier, 2);
        test.units(tile, SPACE, test.sol, UnitType.Cruiser, 4);
    }

    private static Force kenaraFleet() {
        return Force.of(List.of(
                new Combatant(9, 1, false, 3, UnitType.Carrier),
                new Combatant(9, 1, false, 3, UnitType.Carrier),
                new Combatant(7, 2, true, 8, UnitType.Flagship)));
    }

    private static Force cruisers() {
        return Force.of(Collections.nCopies(4, new Combatant(7, 1, false, 2, UnitType.Cruiser)));
    }

    // Duel of single-die ships, both hit on 7. Plain: the attacker wins 0.4 * 0.6 / (1 - 0.6 * 0.6) = 0.375.
    // A boost every round turns a rolled 6 into a hit too, so it hits on 6: 0.5 * 0.6 / (1 - 0.5 * 0.6) = 0.4286.
    @Test
    void aBoostedDieHitsOneFaceMoreOften() {
        Force flagship = Force.of(List.of(new Combatant(7, 1, false, 2, UnitType.Flagship)));
        Force cruiser = Force.of(List.of(new Combatant(7, 1, false, 2, UnitType.Cruiser)));
        Force boosted = flagship.boostingNearMisses(Collections.nCopies(60, 1));

        assertThat(CombatOdds.resolve(flagship, cruiser).attackerWins()).isCloseTo(0.375, within(1e-6));
        assertThat(CombatOdds.resolve(boosted, cruiser).attackerWins()).isCloseTo(0.3 / 0.7, within(1e-6));
    }

    // Only the first round is boosted: the attacker hits on 6 then, 7 afterwards.
    // 0.5 * 0.6 + 0.5 * 0.6 * 0.375 = 0.4125.
    @Test
    void aFirstRoundBoostOnlyHelpsThatRound() {
        Force flagship = Force.of(List.of(new Combatant(7, 1, false, 2, UnitType.Flagship)));
        Force cruiser = Force.of(List.of(new Combatant(7, 1, false, 2, UnitType.Cruiser)));

        assertThat(CombatOdds.resolve(flagship.boostingNearMisses(List.of(1)), cruiser)
                        .attackerWins())
                .isCloseTo(0.4125, within(1e-6));
    }

    // The card only works while the flagship is in the system. A die-less flagship that is the cheapest unit is the
    // first loss; from then on the cruiser rolls plain dice. That beats no boost at all, but loses to a flagship that
    // is itself the cruiser-like shooter and so boosts until the end.
    @Test
    void boostsStopOnceTheFlagshipIsDestroyed() {
        Combatant cruiser = new Combatant(7, 1, false, 2, UnitType.Cruiser);
        List<Integer> everyRound = Collections.nCopies(60, 1);
        Force noFlagship = Force.of(List.of(new Combatant(11, 0, false, 1, UnitType.Carrier), cruiser))
                .boostingNearMisses(everyRound);
        Force flagshipFirst = Force.of(List.of(new Combatant(11, 0, false, 1, UnitType.Flagship), cruiser))
                .boostingNearMisses(everyRound);
        Force flagshipLast = Force.of(List.of(
                        new Combatant(11, 0, false, 1, UnitType.Carrier),
                        new Combatant(7, 1, false, 2, UnitType.Flagship)))
                .boostingNearMisses(everyRound);
        Force enemy = Force.of(List.of(cruiser, cruiser));

        double none = CombatOdds.resolve(noFlagship, enemy).attackerWins();
        double first = CombatOdds.resolve(flagshipFirst, enemy).attackerWins();
        double last = CombatOdds.resolve(flagshipLast, enemy).attackerWins();

        System.out.printf("no flagship %.4f, flagship lost first %.4f, flagship lasts %.4f%n", none, first, last);
        assertThat(none).isLessThan(first);
        assertThat(first).isLessThan(last);
    }

    @Test
    void theRoundCapsShrinkByTheExpectedSpend() {
        // Expected near misses: 2 carrier dice + 2 flagship dice, 0.1 each = 0.4, so 1 trade good a round.
        assertThat(WrathOfKenaraOdds.roundCaps(kenaraFleet(), 3)).containsExactly(3, 2, 1);
        assertThat(WrathOfKenaraOdds.roundCaps(kenaraFleet(), 0)).isEmpty();
    }

    // More trade goods than dice cannot boost more dice than were rolled, so the caps stop at the 4 dice.
    @Test
    void theRoundCapsNeverExceedTheDiceRolled() {
        assertThat(WrathOfKenaraOdds.roundCaps(kenaraFleet(), 6)).containsExactly(4, 4, 4, 3, 2, 1);
    }

    @Test
    void kenaraOddsBeatThePlainOddsInThePureModel() {
        Force boosted = kenaraFleet().boostingNearMisses(WrathOfKenaraOdds.roundCaps(kenaraFleet(), 6));

        double plain = CombatOdds.resolve(kenaraFleet(), cruisers()).attackerWins();
        double kenara = CombatOdds.resolve(boosted, cruisers()).attackerWins();

        System.out.printf("pure model: plain %.4f, kenara %.4f%n", plain, kenara);
        assertThat(kenara).isGreaterThan(plain + 0.03);
    }

    @Test
    void tradeGoodsRaiseTheWinChanceOfTheFlagshipFleet() {
        flagshipAndCarriersAgainstCruisers();
        hacan.setTg(0);
        double broke = hacanAttackWins();
        hacan.setTg(6);
        double rich = hacanAttackWins();

        System.out.printf("board: 0 TG %.4f, 6 TG %.4f%n", broke, rich);
        assertThat(rich).isGreaterThan(broke + 0.03);
    }

    @Test
    void theDefendingHacanAlsoBoostsItsDice() {
        flagshipAndCarriersAgainstCruisers();
        hacan.setTg(0);
        double broke = CombatForecast.spaceOutlook(test.game, test.sol, tile.getPosition())
                .orElseThrow()
                .win();
        hacan.setTg(6);
        double rich = CombatForecast.spaceOutlook(test.game, test.sol, tile.getPosition())
                .orElseThrow()
                .win();

        System.out.printf("sol attacking: hacan 0 TG %.4f, 6 TG %.4f%n", broke, rich);
        assertThat(rich).isLessThan(broke - 0.03);
    }

    @Test
    void withoutTradeGoodsTheOddsAreUnchanged() {
        flagshipAndCarriersAgainstCruisers();
        hacan.setTg(0);
        double flagOn = hacanAttackWins();
        AiExperiments.disable(hacan, Set.of(Experiment.WRATH_OF_KENARA_ODDS));

        assertThat(hacanAttackWins()).isEqualTo(flagOn);
    }

    @Test
    void withTheFlagOffTradeGoodsDoNotChangeTheOdds() {
        flagshipAndCarriersAgainstCruisers();
        AiExperiments.disable(hacan, Set.of(Experiment.WRATH_OF_KENARA_ODDS));
        hacan.setTg(0);
        double broke = hacanAttackWins();
        hacan.setTg(6);

        assertThat(hacanAttackWins()).isEqualTo(broke);
    }

    // The flagship's ability is for space combat only: a landing under it rolls plain dice.
    @Test
    void groundCombatIsNotBoosted() {
        test.units(tile, SPACE, hacan, UnitType.Flagship, 1);
        test.units(tile, LODOR, test.sol, UnitType.Infantry, 2);
        Map<UnitType, Integer> landing = Map.of(UnitType.Infantry, 3);
        hacan.setTg(0);
        double broke = CombatForecast.landingWin(test.game, hacan, tile.getPosition(), LODOR, landing, false);
        hacan.setTg(6);

        assertThat(CombatForecast.landingWin(test.game, hacan, tile.getPosition(), LODOR, landing, false))
                .isEqualTo(broke);
        assertThat(broke).isBetween(0.01, 0.99);
    }

    @Test
    void theFlagIsReadForTheDecidingSeat() {
        flagshipAndCarriersAgainstCruisers();
        hacan.setTg(6);
        double on = hacanAttackWins();
        AiExperiments.disable(test.sol, Set.of(Experiment.WRATH_OF_KENARA_ODDS));
        double solDeciding = DecidingSeat.of(test.sol, this::hacanAttackWins);
        hacan.setTg(0);
        double broke = hacanAttackWins();

        assertThat(solDeciding).isEqualTo(broke);
        assertThat(on).isGreaterThan(broke);
    }

    @Test
    void theFlagshipMustBeInTheCombat() {
        test.units(tile, SPACE, hacan, UnitType.Carrier, 2);
        test.units(tile, SPACE, hacan, UnitType.Dreadnought, 1);
        test.units(tile, SPACE, test.sol, UnitType.Cruiser, 3);
        hacan.setTg(0);
        double broke = hacanAttackWins();
        hacan.setTg(6);

        assertThat(hacanAttackWins()).isEqualTo(broke);
    }

    @Test
    void onlyTheHacanFlagshipBoosts() {
        Force fleet = kenaraFleet();
        hacan.setTg(6);

        assertThat(WrathOfKenaraOdds.applyTo(hacan, fleet).nearMissBoosts()).isNotEmpty();
        test.sol.setTg(6);
        assertThat(WrathOfKenaraOdds.applyTo(test.sol, fleet)).isEqualTo(fleet);
    }

    // Seed 20261212 (yin-styx-fixes pair 6, round 6): the budget checks spare trade goods against the scoring
    // reserve, the reserve's win race prices a Styx take, and that take runs a space-combat estimate with the Hacan
    // flagship aboard, which asked for the budget again. It looped until thinking aborted for Hacan and Xxcha.
    // A budget asked for while one is being weighed counts no spare trade goods.
    @Test
    void aBudgetAskedForWhileOneIsWeighedCountsNoSpareTradeGoods() {
        int outer = WrathOfKenaraOdds.guarded(() -> 10 + WrathOfKenaraOdds.guarded(() -> 5));

        assertThat(outer).isEqualTo(10);
        assertThat(WrathOfKenaraOdds.guarded(() -> 5)).isEqualTo(5);
    }

    @Test
    void aFailedBudgetReleasesTheGuard() {
        assertThatThrownBy(() -> WrathOfKenaraOdds.guarded(() -> {
                    throw new IllegalStateException("boom");
                }))
                .isInstanceOf(IllegalStateException.class);

        assertThat(WrathOfKenaraOdds.guarded(() -> 4)).isEqualTo(4);
    }
}
