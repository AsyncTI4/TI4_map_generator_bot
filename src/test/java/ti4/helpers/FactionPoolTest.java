package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.model.Source.ComponentSource;
import ti4.testUtils.BaseTi4Test;

class FactionPoolTest extends BaseTi4Test {

    private Game game;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("faction-pool-test");
    }

    @Test
    void officialFactionsAreAlwaysInThePoolAndTwilightsFallNeverIs() {
        assertThat(FactionPool.isInPool(game, ComponentSource.base)).isTrue();
        assertThat(FactionPool.isInPool(game, ComponentSource.thunders_edge)).isTrue();
        assertThat(FactionPool.isInPool(game, ComponentSource.twilights_fall)).isFalse();
    }

    @Test
    void homebrewIsOutOfThePoolUnlessTheGameUsesIt() {
        assertThat(FactionPool.isInPool(game, ComponentSource.theodisi)).isFalse();
        assertThat(FactionPool.isInPool(game, ComponentSource.wftv)).isFalse();
        assertThat(FactionPool.isInPool(game, ComponentSource.beans)).isFalse();
    }

    @Test
    void miltyFactionSourcesPutHomebrewInThePool() {
        game.initializeMiltySettings().getSourceSettings().getLostLegacies().setVal(true);

        assertThat(FactionPool.isInPool(game, ComponentSource.theodisi)).isTrue();
        assertThat(FactionPool.isInPool(game, ComponentSource.wftv)).isFalse();
    }

    @Test
    void aFactionInPlayPutsItsSourceInThePool() {
        Player player = game.addPlayer("userId", "user");
        player.setFaction(game, "zephyrion");
        player.setColor("red");

        assertThat(FactionPool.isInPool(game, ComponentSource.wftv)).isTrue();
    }

    // The mercenary pile only offers commanders from sources in the game's pool.
    @Test
    void unusedCommandersComeOnlyFromThePool() {
        game.initializeMiltySettings().getSourceSettings().getLostLegacies().setVal(true);
        Set<String> drawn = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            drawn.add(UnusedCommanderHelper.getUnusedCommander(game));
        }

        assertThat(drawn)
                .allSatisfy(id -> assertThat(
                                FactionPool.isInPool(game, Mapper.getLeader(id).getSource()))
                        .isTrue());
        assertThat(drawn)
                .anySatisfy(id -> assertThat(Mapper.getLeader(id).getSource()).isEqualTo(ComponentSource.theodisi));
    }
}
