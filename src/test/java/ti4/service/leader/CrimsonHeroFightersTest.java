package ti4.service.leader;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.testUtils.BaseTi4Test;

class CrimsonHeroFightersTest extends BaseTi4Test {

    private Player player;

    @BeforeEach
    void setUp() {
        player = new Player("1", "tester", new Game());
    }

    @Test
    void countsEveryCapturedFighter() {
        recordFighters(3);
        assertThat(CrimsonHeroFighters.count(player)).isEqualTo(3);
    }

    @Test
    void releasesOnlyFightersOnTheHeroWhenVortexerCapturedOthers() {
        player.addOwnedUnitByID("tf-vortexer");
        recordFighters(2);
        assertThat(CrimsonHeroFighters.amountToRelease(player, 5)).isEqualTo(2);
    }

    @Test
    void releasesAllFightersWithoutAnotherWayToCapture() {
        recordFighters(2);
        assertThat(CrimsonHeroFighters.amountToRelease(player, 5)).isEqualTo(5);
    }

    @Test
    void clearForgetsTheCountAndIsSafeWhenEmpty() {
        CrimsonHeroFighters.clear(player);
        recordFighters(2);
        CrimsonHeroFighters.clear(player);
        assertThat(CrimsonHeroFighters.count(player)).isZero();
    }

    private void recordFighters(int amount) {
        for (int i = 0; i < amount; i++) {
            CrimsonHeroFighters.recordCapturedFighter(player);
        }
    }
}
