package ti4.game.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.service.fow.TacticalFogService;
import ti4.testUtils.BaseTi4Test;

class TacticalFogSaveLoadTest extends BaseTi4Test {

    @Test
    void theScenarioAndItsSettingsSurviveSaveAndLoad() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            game.setFowMode(true);
            TacticalFogService.setActive(game, true);
            TacticalFogService.setChartsHomeSystems(game, true);
            TacticalFogService.setRemapsChangedTiles(game, true);
            GameSaveService.save(game, "test");

            Game reloaded = harness.load();

            assertThat(reloaded.isTacticalFogMode()).isTrue();
            assertThat(TacticalFogService.chartsHomeSystems(reloaded)).isTrue();
            assertThat(TacticalFogService.remapsChangedTiles(reloaded)).isTrue();
        }
    }
}
