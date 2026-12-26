package ti4.ai.trace;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.ai.AiTestGame;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.turn.TurnShadow;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

// In shadow mode the cascade's first action is compared with the ranked one; the seat still plays the cascade's.
class TurnShadowTest extends BaseTi4Test {

    private AiTestGame test;

    @BeforeEach
    void setUp() {
        ShadowCheck.enable(true);
        ShadowCheck.reset();
        TurnShadow.reset();
        test = new AiTestGame();
        test.game.setRound(3);
        Tile home = test.nekroHome();
        test.aiIsActive("action");
        test.nekro.setTacticalCC(3);
        test.units(home, "space", test.nekro, UnitType.Carrier, 1);
        test.units(home, "mordaiii", test.nekro, UnitType.Infantry, 2);
        test.place("26", AiTestGame.neighbourOf(AiTestGame.HOME));
    }

    @AfterEach
    void tearDown() {
        ShadowCheck.enable(false);
        ShadowCheck.reset();
        TurnShadow.reset();
    }

    // The cascade found no first action (it would fall through to passing) while the ranking would expand: the
    // disagreement is counted once per turn, with a sample line, and the seat's memory is left as it was.
    @Test
    void countsADisagreementOncePerTurnAndLeavesMemoryAlone() {
        AiTurnContext context = test.context();
        Map<String, String> before = context.memory().snapshot();

        // The ranking is read before the cascade decides, so the cascade's own memory writes cannot hide an option.
        TurnShadow.rankBefore(context, List.of())
                .ifPresent(ranked -> TurnShadow.record(context, ranked, Optional.empty()));
        assertThat(TurnShadow.rankBefore(context, List.of()))
                .as("once per turn")
                .isEmpty();

        assertThat(context.memory().snapshot()).isEqualTo(before);
        List<String> lines = TurnShadow.lines();
        assertThat(lines).anyMatch(line -> line.contains("TAIL->TACTICAL") && line.contains("1 (100.0%)"));
        assertThat(lines)
                .filteredOn(line -> line.startsWith("TURNSHADOW ai-test-game"))
                .hasSize(1);
    }
}
