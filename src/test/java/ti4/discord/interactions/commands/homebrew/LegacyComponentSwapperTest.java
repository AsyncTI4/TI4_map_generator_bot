package ti4.discord.interactions.commands.homebrew;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.persistence.ManagedGame;
import ti4.testUtils.BaseTi4Test;

// A rework keeps the new cards on the old ids and adds _legacy copies of the old ones. After deploying, someone
// runs /homebrew switch_to_legacy for that faction so running games keep the cards they started with.
class LegacyComponentSwapperTest extends BaseTi4Test {

    @Test
    void zephyrionBreakthroughAndAgentMoveToTheirLegacyCopiesWithTheirState() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.addBreakthrough("zephyrionbt");
        player.setBreakthroughUnlocked("zephyrionbt", true);
        player.addLeader(new Leader("zephyrionagent", "agent", 0, true, false, false));

        assertThat(LegacyComponentSwapper.hasReworkedComponents(game, "zephyrion"))
                .isTrue();
        assertThat(LegacyComponentSwapper.switchToLegacy(game, "zephyrion")).isTrue();

        assertThat(player.getBreakthroughIDs()).containsExactly("zephyrionbt_legacy");
        assertThat(player.isBreakthroughUnlocked("zephyrionbt_legacy")).isTrue();
        assertThat(player.hasLeader("zephyrionagent")).isFalse();
        // The agent's legacy copy has no underscore, since exhaustAgent_ buttons cut the id at the first one.
        assertThat(player.getLeaderByID("zephyrionagentlegacy").orElseThrow().isExhausted())
                .isTrue();
        assertThat(LegacyComponentSwapper.hasReworkedComponents(game, "zephyrion"))
                .isFalse();
    }

    // Player info lists the faction's starting leaders so purged heroes still show; after the switch that list still
    // names the new agent, which made switched games show both the new and the legacy Rhino.
    @Test
    void switchedPlayerListsOnlyTheLegacyAgent() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.setFaction("zephyrion");
        player.initLeaders();

        LegacyComponentSwapper.switchToLegacy(game, "zephyrion");

        assertThat(player.getLeadersIncludingPurged().stream().map(Leader::getId))
                .contains("zephyrionagentlegacy", "zephyrionhero")
                .doesNotContain("zephyrionagent");
    }

    // Each run names one faction, so a later rework cannot switch an earlier rework's cards a second time.
    @Test
    void onlyTheNamedFactionsComponentsAreSwitched() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.addBreakthrough("onyxxabt");
        player.setUnitsOwned(new LinkedHashSet<>(List.of("carrier", "onyxxa_flagship")));
        player.getFactionTechs().add("baconcy");

        assertThat(LegacyComponentSwapper.switchToLegacy(game, "zephyrion")).isFalse();
        assertThat(player.getBreakthroughIDs()).containsExactly("onyxxabt");

        assertThat(LegacyComponentSwapper.switchToLegacy(game, "onyxxa")).isTrue();
        assertThat(player.getBreakthroughIDs()).containsExactly("onyxxabt_legacy");
        assertThat(player.getUnitsOwned()).containsExactlyInAnyOrder("carrier", "onyxxa_flagship_legacy");
        assertThat(player.getFactionTechs()).containsExactly("baconcy_legacy");
    }

    // Components with no legacy copy in the data are left as they are.
    @Test
    void componentsWithoutALegacyCopyAreLeftAlone() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.addLeader(new Leader("zephyrionhero", "hero", 0, false, true, false));

        assertThat(LegacyComponentSwapper.switchToLegacy(game, "zephyrion")).isFalse();
        assertThat(player.hasLeader("zephyrionhero")).isTrue();
    }

    @Test
    void onlyUnfinishedGamesCreatedBeforeTheDateAreConsidered() {
        LocalDate deployDay = LocalDate.of(2026, 12, 17);
        List<ManagedGame> games = List.of(
                managedGame("older", false, deployDay.minusDays(1)),
                managedGame("ended", true, deployDay.minusDays(1)),
                managedGame("sameDay", false, deployDay),
                managedGame("newer", false, deployDay.plusDays(1)));

        assertThat(LegacyComponentSwapper.runningGamesCreatedBefore(deployDay, games))
                .containsExactly("older");
    }

    private static ManagedGame managedGame(String name, boolean ended, LocalDate created) {
        ManagedGame game = mock(ManagedGame.class);
        when(game.getName()).thenReturn(name);
        when(game.isHasEnded()).thenReturn(ended);
        when(game.getCreationDateTime())
                .thenReturn(
                        created.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        return game;
    }
}
