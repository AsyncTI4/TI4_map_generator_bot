package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class ToldarHeroObjectiveTest extends BaseTi4Test {

    // The attach button stores the objective's display name, while scoring looks it up by objective id.
    @Test
    void matchesTheStoredNameAgainstTheScoredObjectiveId() {
        Game game = new Game();
        game.setStoredValue("toldarHeroObj", "Expand Borders");

        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "expand_borders"))
                .isTrue();
        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "erect_monument"))
                .isFalse();
    }

    @Test
    void matchesAStoredObjectiveId() {
        Game game = new Game();
        game.setStoredValue("toldarHeroObj", "expand_borders");

        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "expand_borders"))
                .isTrue();
    }

    @Test
    void matchesNothingWhenNoHeroIsAttached() {
        Game game = new Game();

        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "expand_borders"))
                .isFalse();
        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, null)).isFalse();
    }
}
