package ti4.game.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.service.leader.AhkSieverIncome;
import ti4.testUtils.BaseTi4Test;

class AhkSieverIncomeSaveLoadTest extends BaseTi4Test {

    @Test
    void totalsSurviveSaveAndLoad() {
        try (var harness = TestGameHarness.forDefaultMap()) {
            Game game = harness.load();
            Player player = game.getRealPlayers().getFirst();
            AhkSieverIncome.recordGained(player, 4);
            AhkSieverIncome.recordConverted(player, 3);
            GameSaveService.save(game, "test");

            Player reloaded = harness.load().getPlayer(player.getUserID());

            assertThat(reloaded.getAhkSieverCommoditiesGained()).isEqualTo(4);
            assertThat(reloaded.getAhkSieverCommoditiesConverted()).isEqualTo(3);
        }
    }
}
