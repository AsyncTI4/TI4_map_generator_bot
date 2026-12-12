package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.testUtils.BaseTi4Test;

class ToldarHeroObjectiveTest extends BaseTi4Test {

    // The attach button now stores the objective id.
    @Test
    void matchesTheObjectiveIdTheHeroWasAttachedTo() {
        Game game = new Game();
        game.setStoredValue("toldarHeroObj", "expand_borders");

        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "expand_borders"))
                .isTrue();
        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "erect_monument"))
                .isFalse();
    }

    // Saves and buttons from before the change hold the objective's English name,
    // while scoring looks it up by objective id.
    @Test
    void stillMatchesALegacyStoredName() {
        Game game = new Game();
        game.setStoredValue("toldarHeroObj", "Expand Borders");

        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "expand_borders"))
                .isTrue();
        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "erect_monument"))
                .isFalse();
    }

    @Test
    void matchesNothingWhenNoHeroIsAttached() {
        Game game = new Game();

        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "expand_borders"))
                .isFalse();
        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, "")).isFalse();
        assertThat(ButtonHelperHeroes.isToldarHeroObjective(game, null)).isFalse();
    }
}
