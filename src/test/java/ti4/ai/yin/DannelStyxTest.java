package ti4.ai.yin;

import static org.assertj.core.api.Assertions.assertThat;
import static ti4.ai.yin.YinTestBoard.PLANET;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.eval.FracturePrize;
import ti4.ai.scoring.ScoringReserve;
import ti4.ai.scoring.SpendCost;
import ti4.ai.scoring.WinOdds;
import ti4.ai.yin.DannelPlan.Landing;
import ti4.ai.yin.DannelPlan.Plan;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.service.map.FractureService;
import ti4.testUtils.BaseTi4Test;

// Dannel of the Tenth with The Fracture in play. Styx (legendary, 1 victory point while held, guarded by 3 neutral
// infantry under 2 dreadnoughts and a destroyer) is the usual hero target: the hero commits infantry straight onto the
// planet (no space combat, no space cannon) and Indoctrination turns one neutral infantry into a Yin mech at the start
// of that ground combat. While the hero waits, the seat keeps the Indoctrination influence aside, so ordinary spending
// cannot leave the hero landing without it.
class DannelStyxTest extends BaseTi4Test {

    private YinTestBoard board;

    @BeforeEach
    void setUp() {
        board = new YinTestBoard();
        board.yin.unsafeGetLeader(DannelPlan.HERO).setLocked(false);
        FractureService.spawnFracture(null, board.test.game);
        board.yin.setTg(3);
    }

    @Test
    void theHeroLandsOnStyx() {
        Plan plan = DannelPlan.best(board.test.game, board.yin).orElseThrow();

        assertThat(plan.landings()).extracting(Landing::planet).contains(FracturePrize.STYX);
        assertThat(plan.net()).isPositive();
    }

    @Test
    void oneInfantryGoesToStyxAndTheOtherTwoElsewhere() {
        // The table play: one infantry on Styx plus the indoctrinated mech, the other two on other planets.
        Plan plan = DannelPlan.best(board.test.game, board.yin).orElseThrow();

        assertThat(plan.landings())
                .filteredOn(landing -> FracturePrize.STYX.equals(landing.planet()))
                .extracting(Landing::infantry)
                .containsExactly(1);
        assertThat(plan.landings().stream().mapToInt(Landing::infantry).sum()).isEqualTo(DannelPlan.MAX_INFANTRY);
    }

    @Test
    void theStyxLandingIsAPointPlaySoTheHeroIsNeverHeldBackForIt() {
        Plan plan = DannelPlan.best(board.test.game, board.yin).orElseThrow();
        Landing styx = plan.landings().stream()
                .filter(landing -> FracturePrize.STYX.equals(landing.planet()))
                .findFirst()
                .orElseThrow();

        assertThat(styx.value()).isGreaterThanOrEqualTo(DannelPlan.POINT_PLAY * WinOdds.MAJORITY);
    }

    @Test
    void indoctrinatingANeutralInfantryMakesTheStyxLandingWorthMore() {
        Plan with = DannelPlan.best(board.test.game, board.yin).orElseThrow();
        board.yin.removeAbility(IndoctrinationRules.ABILITY);
        Plan without = DannelPlan.best(board.test.game, board.yin).orElseThrow();

        // Without the conversion one or two infantry against three neutral infantry is a poor bet, and Styx drops out.
        assertThat(styxValue(with)).isGreaterThan(styxValue(without));
    }

    private static double styxValue(Plan plan) {
        return plan.landings().stream()
                .filter(landing -> FracturePrize.STYX.equals(landing.planet()))
                .mapToDouble(Landing::value)
                .sum();
    }

    @Test
    void keepsTheMechIndoctrinationPriceAsideForStyx() {
        assertThat(DannelReserve.of(board.test.game, board.yin))
                .isEqualTo(SpendCost.influence(IndoctrinationRules.MECH_INFLUENCE));
    }

    @Test
    void theScoringReserveCarriesTheIndoctrinationInfluence() {
        SpendCost withHero = ScoringReserve.of(board.test.game, board.yin);
        SpendCost withoutHero = ScoringReserve.beforeHeroes(board.test.game, board.yin);

        assertThat(withHero.influence() - withoutHero.influence()).isEqualTo(IndoctrinationRules.MECH_INFLUENCE);
    }

    @Test
    void ordinarySpendingCannotEatTheIndoctrinationInfluenceButTheHeroCan() {
        // Darien (4 influence) and 3 trade goods: 7 in all. Holding 3 aside leaves 4, so a 5-influence spend is
        // refused,
        // while the hero's own plan still counts on the held influence for its conversion.
        SpendCost spend = SpendCost.influence(5);

        assertThat(ScoringReserve.planAfterReserve(board.test.game, board.yin, spend))
                .isEmpty();
        assertThat(ScoringReserve.planForHeroPlay(board.test.game, board.yin, spend))
                .isPresent();
        assertThat(IndoctrinationBudget.conversions(board.test.game, board.yin)).isPositive();
    }

    @Test
    void nothingIsHeldOnceTheHeroIsGone() {
        board.yin.unsafeGetLeader(DannelPlan.HERO).setLocked(true);

        assertThat(DannelReserve.of(board.test.game, board.yin)).isEqualTo(SpendCost.NONE);
    }

    @Test
    void nothingIsHeldOnceYinHoldsStyx() {
        board.yin.addPlanet(FracturePrize.STYX);

        assertThat(DannelReserve.of(board.test.game, board.yin)).isEqualTo(SpendCost.NONE);
    }

    @Test
    void nothingIsHeldWhenStyxHasNoInfantryLeftToConvert() {
        Player neutral = board.test.game.getNeutral();
        var styx = board.test.game.getUnitHolderFromPlanet(FracturePrize.STYX);
        styx.removeAllUnits(neutral.getColor());

        assertThat(DannelReserve.of(board.test.game, board.yin)).isEqualTo(SpendCost.NONE);
    }

    @Test
    void mecatolWithImperialInHandIsHeldForToo() {
        // Imperial unplayed: Mecatol Rex is worth a point, so a second conversion is kept for its defenders.
        board.test.place("18", "000");
        board.sol.addPlanet("mr");
        board.test.units(board.test.game.getTileByPosition("000"), "mr", board.sol, UnitType.Infantry, 2);
        board.yin.addSC(8);

        assertThat(DannelReserve.of(board.test.game, board.yin))
                .isEqualTo(SpendCost.influence(2 * IndoctrinationRules.MECH_INFLUENCE));
    }

    @Test
    void usesTheHeroOnceTheEndIsInSightEvenWithoutAPoint() {
        // Before the end is in sight the hero is worth keeping for a better target (a quarter point); from round 5, or
        // once someone has 6 points, it goes out on its best target before the game can end with it unused.
        assertThat(DannelPlan.holdValue(board.test.game, false)).isEqualTo(DannelPlan.HERO_VALUE);

        board.test.game.setRound(5);

        assertThat(DannelPlan.holdValue(board.test.game, false)).isZero();
    }

    @Test
    void infantryTokensMeanOnlyOccupiedPlacesUseUpPlasticInfantry() {
        // LRR 46: infantry tokens are not component limited; only a plastic piece is needed per planet or space area.
        int before = DannelPlan.landingSlots(board.test.game, board.yin);
        board.units(PLANET, board.yin, UnitType.Infantry, 12);

        assertThat(DannelPlan.landingSlots(board.test.game, board.yin)).isEqualTo(before - 1);
        assertThat(DannelPlan.best(board.test.game, board.yin)).isPresent();
    }

    @Test
    void withOnePlasticInfantryLeftTheHeroLandsOnOnePlanetOnly() {
        board.units(PLANET, board.yin, UnitType.Infantry, 1);
        board.yin.setUnitCap(UnitType.Infantry.getValue(), 2);

        Plan plan = DannelPlan.best(board.test.game, board.yin).orElseThrow();

        assertThat(plan.landings()).hasSize(1);
    }

    @Test
    void withNoPlasticInfantryLeftTheHeroCannotLand() {
        board.units(PLANET, board.yin, UnitType.Infantry, 1);
        board.yin.setUnitCap(UnitType.Infantry.getValue(), 1);

        assertThat(DannelPlan.best(board.test.game, board.yin)).isEmpty();
    }
}
