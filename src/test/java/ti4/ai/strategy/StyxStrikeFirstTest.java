package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.AiTestGame;
import ti4.ai.brain.StrategyCard;
import ti4.ai.strategy.CardPlan.Benefit;
import ti4.ai.tactical.ReadyStyxStrike;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlanner;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.service.map.FractureService;
import ti4.testUtils.BaseTi4Test;

// In aiab9920a (r7) Xxcha played Leadership through the funded-follows branch while a Styx strike at 0.99 space win was
// its top plan, and in aiab9917a/b (r4) Letnev played Thunder's Edge Warfare over a 0.94 Styx strike. Both strikes were
// gone a turn later. STYX_STRIKE_FIRST holds every strategy card (bar Imperial scoring now) while such a strike leads
// the ranking and a tactic token pays for it, and lets a Warfare action take the strike over its remembered target.
class StyxStrikeFirstTest extends BaseTi4Test {

    private static final String STYX = "frac4";
    private static final String BESIDE_STYX = "frac3";
    private static final String COCYTUS = "frac1";
    private static final int CONSTRUCTION = 4;
    private static final int WARFARE = 6;
    private static final int IMPERIAL = 8;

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

    private void strikeFirstOff() {
        AiExperiments.disable(test.nekro, Set.of(Experiment.STYX_STRIKE_FIRST));
        changed();
    }

    private PlanInputs inputs() {
        return PlanInputs.of(test.game, test.nekro, PlanMoment.ACTION);
    }

    // A production worth more than any move would normally be played at once.
    private static CardPlan bigProduction() {
        return new CardPlan(
                StrategyCard.CONSTRUCTION, CONSTRUCTION, List.of(new Benefit(CardUse.CONSTRUCTION_PRODUCE, 1000, "")));
    }

    @Test
    void theStrikeBesideStyxLeadsTheRanking() {
        List<TacticalPlan> ranked = inputs().ranked();

        assertThat(ranked).isNotEmpty();
        assertThat(ranked.getFirst().kind()).isEqualTo(Kind.ATTACK);
        assertThat(ranked.getFirst().target()).isEqualTo(STYX);
        assertThat(ReadyStyxStrike.isReady(test.game, test.nekro, ranked.getFirst()))
                .isTrue();
    }

    @Test
    void aStrategyCardWaitsWhileTheStyxStrikeLeads() {
        assertThat(CardTiming.of(inputs(), bigProduction())).isEqualTo(CardTiming.Timing.FALLBACK);
    }

    @Test
    void theSameCardIsPlayedAtOnceWithTheFlagOff() {
        strikeFirstOff();

        assertThat(CardTiming.of(inputs(), bigProduction())).isEqualTo(CardTiming.Timing.NOW);
    }

    // Without a tactic token the strike cannot be taken this turn, so the card is not held for it.
    @Test
    void aCardIsNotHeldWithoutATacticToken() {
        test.nekro.setTacticalCC(0);
        changed();

        assertThat(CardTiming.of(inputs(), bigProduction())).isEqualTo(CardTiming.Timing.NOW);
    }

    // A weak fleet's attack on Styx is not a ready strike, so nothing waits for it.
    @Test
    void aStrikeBelowTheSpaceWinGateHoldsNothing() {
        Tile beside = test.game.getTileByPosition(BESIDE_STYX);
        beside.getSpaceUnitHolder().removeAllUnits(test.nekro.getColor());
        test.units(beside, "space", test.nekro, UnitType.Dreadnought, 2);
        test.units(beside, "space", test.nekro, UnitType.Carrier, 1);
        test.units(beside, "space", test.nekro, UnitType.Infantry, 4);
        changed();

        List<TacticalPlan> ranked = inputs().ranked();
        boolean ready = !ranked.isEmpty() && ReadyStyxStrike.isReady(test.game, test.nekro, ranked.getFirst());

        assertThat(ready).isFalse();
        assertThat(CardTiming.of(inputs(), bigProduction())).isEqualTo(CardTiming.Timing.NOW);
    }

    // Warfare remembered an attack on Cocytus from the strategy phase, made by a second fleet on the other egress. A
    // smaller fleet beside Styx (three dreadnoughts, a carrier, two infantry) still wins Styx's space fight nine times
    // in ten and scores within a point of Cocytus, so with the flag off Warfare follows its remembered target and
    // Styx waits. With the flag on it takes the ready strike.
    @Test
    void warfareTakesTheStyxStrikeOverItsRememberedTarget() {
        Tile beside = test.game.getTileByPosition(BESIDE_STYX);
        beside.getSpaceUnitHolder().removeAllUnits(test.nekro.getColor());
        test.units(beside, "space", test.nekro, UnitType.Dreadnought, 3);
        test.units(beside, "space", test.nekro, UnitType.Carrier, 1);
        test.units(beside, "space", test.nekro, UnitType.Infantry, 2);
        Tile egress = test.game.getTileByPosition("frac2");
        test.units(egress, "space", test.nekro, UnitType.Dreadnought, 5);
        test.units(egress, "space", test.nekro, UnitType.Carrier, 2);
        test.units(egress, "space", test.nekro, UnitType.Infantry, 8);
        changed();
        Optional<TacticalPlan> best = TacticalPlanner.bestForWarfare(test.game, test.nekro);
        assertThat(best.map(TacticalPlan::target)).contains(STYX);
        assertThat(ReadyStyxStrike.isReady(test.game, test.nekro, best.orElseThrow()))
                .isTrue();

        assertThat(warfareTargetRemembering(COCYTUS, false).map(TacticalPlan::target))
                .contains(COCYTUS);
        assertThat(warfareTargetRemembering(COCYTUS, true).map(TacticalPlan::target))
                .contains(STYX);
    }

    // Imperial that wins the game at once is never held for the strike: at 9 VP on a safe Mecatol Rex the Imperial
    // point is the win.
    @Test
    void aWinningImperialIsPlayedEvenWhileTheStrikeLeads() {
        test.game.setVp(10);
        test.place("18", "000");
        test.nekro.addPlanet("mr");
        test.points(test.nekro, 9);
        changed();
        PlanInputs in = inputs();
        assertThat(ReadyStyxStrike.heldFor(test.game, test.nekro, in.ranked())).isTrue();

        assertThat(CardTiming.of(in, StrategyCardPlanner.plan(in, IMPERIAL))).isEqualTo(CardTiming.Timing.NOW);
        assertThat(CardTiming.of(in, bigProduction())).isEqualTo(CardTiming.Timing.FALLBACK);
    }

    private Optional<TacticalPlan> warfareTargetRemembering(String target, boolean flagOn) {
        if (flagOn) {
            test.nekro.setStoredValue(AiExperiments.DISABLED_KEY, "");
        } else {
            AiExperiments.disable(test.nekro, Set.of(Experiment.STYX_STRIKE_FIRST));
        }
        changed();
        var context = test.context();
        CardPlanMemory.write(
                context,
                new CardPlan(
                        StrategyCard.WARFARE, WARFARE, List.of(new Benefit(CardUse.WARFARE_EXTRA_ACTION, 30, target))));
        return PlannedPrimaries.warfareTarget(context, WARFARE);
    }
}
