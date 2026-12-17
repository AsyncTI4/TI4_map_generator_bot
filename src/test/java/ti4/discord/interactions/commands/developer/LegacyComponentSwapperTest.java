package ti4.discord.interactions.commands.developer;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// Each rework keeps the new cards on the old ids. After deploying, a developer runs /developer switch_to_legacy so
// running games move onto the legacy copies with their card state intact; new games get the rework.
class LegacyComponentSwapperTest extends BaseTi4Test {

    // A typo in the registry would swap a live card for an id the bot cannot load.
    @Test
    void everyRegisteredLegacyIdExists() {
        for (LegacyRework rework : LegacyReworks.ALL) {
            rework.breakthroughs()
                    .values()
                    .forEach(id -> assertThat(Mapper.getBreakthrough(id)).as(id).isNotNull());
            rework.leaders()
                    .values()
                    .forEach(id -> assertThat(Mapper.getLeader(id)).as(id).isNotNull());
            rework.techs()
                    .values()
                    .forEach(id -> assertThat(Mapper.getTech(id)).as(id).isNotNull());
            rework.units()
                    .values()
                    .forEach(id -> assertThat(Mapper.getUnit(id)).as(id).isNotNull());
        }
    }

    // The rework choices are slash-command option choices, which Discord caps at 25.
    @Test
    void reworkChoicesFitInOneOption() {
        assertThat(LegacyReworks.ALL).hasSizeLessThanOrEqualTo(25);
        assertThat(LegacyReworks.ALL.stream().map(LegacyRework::id)).doesNotHaveDuplicates();
    }

    @Test
    void zephyrionBreakthroughAndAgentMoveToLegacyWithTheirState() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.addBreakthrough("zephyrionbt");
        player.setBreakthroughUnlocked("zephyrionbt", true);
        player.addLeader(new Leader("zephyrionagent", "agent", 0, true, false, false));

        assertThat(LegacyComponentSwapper.hasReworkedComponents(game, LegacyReworks.ZEPHYRION))
                .isTrue();
        assertThat(LegacyComponentSwapper.switchToLegacy(game, LegacyReworks.ZEPHYRION))
                .isTrue();

        assertThat(player.getBreakthroughIDs()).containsExactly("zephyrionbt_legacy");
        assertThat(player.isBreakthroughUnlocked("zephyrionbt_legacy")).isTrue();
        assertThat(player.hasLeader("zephyrionagent")).isFalse();
        assertThat(player.getLeaderByID("zephyrionagentlegacy").orElseThrow().isExhausted())
                .isTrue();
        assertThat(LegacyComponentSwapper.hasReworkedComponents(game, LegacyReworks.ZEPHYRION))
                .isFalse();
    }

    // Returning false keeps the command from saving games it did not touch.
    @Test
    void gameWithoutTheReworkedComponentsIsLeftAlone() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.addBreakthrough("onyxxabt");

        assertThat(LegacyComponentSwapper.switchToLegacy(game, LegacyReworks.ZEPHYRION))
                .isFalse();
        assertThat(player.getBreakthroughIDs()).containsExactly("onyxxabt");
    }
}
