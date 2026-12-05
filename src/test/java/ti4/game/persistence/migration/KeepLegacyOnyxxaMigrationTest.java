package ti4.game.persistence.migration;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;

// The Onyxxa rework keeps the reworked cards on the old ids, so running games are moved onto the _legacy copies
// once, keeping every bit of card state, and new games get the rework.
class KeepLegacyOnyxxaMigrationTest extends BaseTi4Test {

    @Test
    void legacyCopiesExistForEveryMigratedId() {
        assertThat(Mapper.getBreakthrough("onyxxabt_legacy")).isNotNull();
        assertThat(Mapper.getLeader("onyxxacommander_legacy")).isNotNull();
        assertThat(Mapper.getLeader("onyxxahero_legacy")).isNotNull();
        assertThat(Mapper.getUnit("onyxxa_flagship_legacy")).isNotNull();
        assertThat(Mapper.getTech("baconcy_legacy")).isNotNull();
    }

    @Test
    void swapsBreakthroughAndKeepsItsState() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.addBreakthrough("onyxxabt");
        player.setBreakthroughUnlocked("onyxxabt", true);
        player.getBreakthroughExhausted().put("onyxxabt", true);

        assertThat(DataMigrationManager.keepLegacyOnyxxa_051226(game)).isTrue();

        assertThat(player.getBreakthroughIDs()).containsExactly("onyxxabt_legacy");
        assertThat(player.isBreakthroughUnlocked("onyxxabt_legacy")).isTrue();
        assertThat(player.isBreakthroughExhausted("onyxxabt_legacy")).isTrue();
    }

    @Test
    void swapsCommanderAndKeepsItsState() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.addLeader(new Leader("onyxxacommander", "commander", 2, true, false, false));

        assertThat(DataMigrationManager.keepLegacyOnyxxa_051226(game)).isTrue();

        assertThat(player.hasLeader("onyxxacommander")).isFalse();
        Leader legacy = player.getLeaderByID("onyxxacommander_legacy").orElseThrow();
        assertThat(legacy.getType()).isEqualTo("commander");
        assertThat(legacy.getTgCount()).isEqualTo(2);
        assertThat(legacy.isExhausted()).isTrue();
        assertThat(legacy.isLocked()).isFalse();
    }

    // A hero that is still unplayed keeps its old ability, and its locked state carries over.
    @Test
    void swapsHeroAndKeepsItsState() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.addLeader(new Leader("onyxxahero", "hero", 0, false, true, false));

        assertThat(DataMigrationManager.keepLegacyOnyxxa_051226(game)).isTrue();

        assertThat(player.hasLeader("onyxxahero")).isFalse();
        Leader legacy = player.getLeaderByID("onyxxahero_legacy").orElseThrow();
        assertThat(legacy.getType()).isEqualTo("hero");
        assertThat(legacy.isLocked()).isTrue();
    }

    @Test
    void swapsFlagshipAndLeavesOtherUnits() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.setUnitsOwned(new LinkedHashSet<>(List.of("carrier", "onyxxa_flagship")));

        assertThat(DataMigrationManager.keepLegacyOnyxxa_051226(game)).isTrue();

        assertThat(player.getUnitsOwned()).containsExactlyInAnyOrder("carrier", "onyxxa_flagship_legacy");
    }

    // Researched, exhausted and not-yet-researched copies of the tech all move, so the player can still research it.
    @Test
    void swapsSacrificialCommandInEveryTechList() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.getTechs().add("baconcy");
        player.getExhaustedTechs().add("baconcy");
        player.getFactionTechs().addAll(List.of("baconcg", "baconcy"));
        player.getPurgedTechs().add("baconcy");

        assertThat(DataMigrationManager.keepLegacyOnyxxa_051226(game)).isTrue();

        assertThat(player.getTechs()).containsExactly("baconcy_legacy");
        assertThat(player.getExhaustedTechs()).containsExactly("baconcy_legacy");
        assertThat(player.getFactionTechs()).containsExactly("baconcg", "baconcy_legacy");
        assertThat(player.getPurgedTechs()).containsExactly("baconcy_legacy");
    }

    // Returning false keeps the migration from saving games it did not touch.
    @Test
    void gameWithoutOnyxxaComponentsIsLeftAlone() {
        Game game = new Game();
        Player player = game.addPlayer("user", "user");
        player.setUnitsOwned(new LinkedHashSet<>(List.of("carrier", "flagship")));
        player.getTechs().add("pi");

        assertThat(DataMigrationManager.keepLegacyOnyxxa_051226(game)).isFalse();

        assertThat(player.getUnitsOwned()).containsExactlyInAnyOrder("carrier", "flagship");
        assertThat(player.getTechs()).containsExactly("pi");
    }
}
