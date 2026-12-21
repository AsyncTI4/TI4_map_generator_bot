package ti4.service.button;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class RussianReactionsTest extends BaseTi4Test {

    @Test
    void revealKeepsStagePositionAndPeekStatus() {
        Game game = new Game();
        game.setLanguage("ru");
        assertThat(ReactionCheckService.revealLabel(game, 2, 3, true))
                .isEqualTo("Открыть цель этапа 2, позиция 3 (уже смотрели)");
        assertThat(ReactionCheckService.revealLabel(game, 1, 2, false)).isEqualTo("Открыть цель этапа 1, позиция 2");
        game.setLanguage("en");
        assertThat(ReactionCheckService.revealLabel(game, 2, 3, true))
                .isEqualTo("Reveal Stage 2, Position 3 (peeked at)");
    }
}
