package ti4.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

class LanguageChangePolicyTest extends BaseTi4Test {

    @Test
    void newGameCanChange() {
        Game game = new Game();
        game.addPlayer("1", "One");
        game.addPlayer("2", "Two");

        assertThat(LanguageChangePolicy.canChange(game)).isTrue();
    }

    @Test
    void nullGameCannotChange() {
        assertThat(LanguageChangePolicy.canChange(null)).isFalse();
    }

    @Test
    void pickedStrategyCardLocksTheLanguage() {
        Game game = new Game();
        game.addPlayer("1", "One");
        Player picker = game.addPlayer("2", "Two");
        picker.addSC(3);

        assertThat(LanguageChangePolicy.canChange(game)).isFalse();
    }

    @Test
    void laterRoundsLockTheLanguage() {
        Game game = new Game();
        game.addPlayer("1", "One");
        game.setRound(2);

        assertThat(LanguageChangePolicy.canChange(game)).isFalse();
    }
}
