package ti4.ai.tactical;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// While The Helmsman (L1Z1X hero) resolves, the bot flags the pseudo tactical action with Game.isL1Hero and ships move
// "directly to their destination system" (docs/rules/factions/l1z1x.md, Helmsman III), so the executor must not trim
// the hero's moves to printed range.
class HelmsmanRangeTest extends BaseTi4Test {

    private AiTestGame test;
    private TacticalPlan plan;

    @BeforeEach
    void setUp() {
        test = new AiTestGame();
        Tile home = test.nekroHome();
        test.place("18", "000");
        test.units(home, "space", test.nekro, UnitType.Dreadnought, 2);
        plan = new TacticalPlan(
                Kind.POSITION,
                "000",
                List.of(new UnitMove(AiTestGame.HOME, "space", UnitType.Dreadnought, 2)),
                Map.of(),
                5);
    }

    @Test
    void aDreadnoughtThreeSystemsAwayIsOutOfRangeNormally() {
        assertThat(TacticalRules.inRange(test.game, test.nekro, plan)).isFalse();
    }

    @Test
    void theHelmsmanIgnoresRange() {
        test.game.setL1Hero(true);

        assertThat(TacticalRules.inRange(test.game, test.nekro, plan)).isTrue();
    }
}
