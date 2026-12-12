package ti4.ai.strategy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.strategy.CardPlan.Benefit;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;
import ti4.testUtils.BaseTi4Test;

// PrimaryValues.now values a primary resolved right now by a seat that does not hold the card (Mathis Mathinus, the
// Winnu hero, played just before passing). The planner's Warfare value assumes the holder sequences the primary
// around later tactical actions this round (build at home twice, build then move out, more planets this round); none
// of that happens when the primary is resolved now, so only the command token and what removing a token or a double
// move reaches count.
class PrimaryValuesTest extends BaseTi4Test {

    private static final int WARFARE = 6;
    private static final Set<CardUse> HOLDER_SEQUENCING =
            Set.of(CardUse.WARFARE_DOUBLE_BUILD, CardUse.WARFARE_BUILD_THEN_MOVE, CardUse.OPENING_EXPANSION);

    private AiTestGame test;

    // The opening board where Warfare's extra action carries spare infantry past the only system in reach (as in
    // OpeningOutlookTest), so the holder's plan values OPENING_EXPANSION.
    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        test.game.setRound(1);
        test.game.setVp(10);
        test.game.setStrategyCardSet("pok");
        Tile home = test.nekroHome();
        test.nekro.setTacticalCC(3);
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 5);
        String neighbour = AiTestGame.neighbourOf(AiTestGame.HOME);
        test.place("26", neighbour);
        test.place("27", beyond(neighbour));
        test.game.setLastModifiedDate(1);
    }

    @Test
    void warfareResolvedNowLeavesOutHolderSequencing() {
        CardPlan held = StrategyCardPlanner.plan(PlanInputs.of(test.game, test.nekro, PlanMoment.ACTION), WARFARE);
        assertThat(held.benefits())
                .as(held.describe())
                .anyMatch(benefit -> HOLDER_SEQUENCING.contains(benefit.use()) && benefit.value() > 0);

        double now = PrimaryValues.now(test.game, test.nekro, List.of(WARFARE)).get(WARFARE);

        assertThat(now).isLessThan(held.value());
        assertThat(now)
                .isGreaterThanOrEqualTo(
                        held.benefit(CardUse.WARFARE_TOKEN).map(Benefit::value).orElse(0.0));
    }

    private static String beyond(String position) {
        List<String> nearHome = MapPositionMapper.getAdjacentTilePositions(AiTestGame.HOME);
        return MapPositionMapper.getAdjacentTilePositions(position).stream()
                .filter(candidate ->
                        !"x".equals(candidate) && !AiTestGame.HOME.equals(candidate) && !nearHome.contains(candidate))
                .findFirst()
                .orElseThrow();
    }
}
