package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class RussianStrategyControlsTest extends BaseTi4Test {
    @Test
    void peekPositionsResetForEachStageAndKeepObjectiveIds() {
        Game game = new Game();
        game.getPublicObjectives1Peekable().add("corner");
        game.getPublicObjectives1Peekable().add("push_boundaries");
        game.getPublicObjectives2Peekable().add("second");
        game.setLanguage("ru");
        var buttons = ButtonHelperSCs.peekButtons(game);
        assertThat(buttons)
                .extracting(Button::getLabel)
                .containsExactly("Этап 1, позиция 1", "Этап 1, позиция 2", "Этап 2, позиция 1");
        assertThat(buttons)
                .extracting(Button::getCustomId)
                .containsExactly("anarchy10PeekAt_corner", "anarchy10PeekAt_push_boundaries", "anarchy10PeekAt_second");
        game.setLanguage("en");
        assertThat(ButtonHelperSCs.peekButtons(game))
                .extracting(Button::getLabel)
                .containsExactly("Stage 1 Position 1", "Stage 1 Position 2", "Stage 2 Position 1");
    }
}
