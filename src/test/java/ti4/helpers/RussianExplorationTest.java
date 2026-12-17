package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.testUtils.BaseTi4Test;

class RussianExplorationTest extends BaseTi4Test {
    @Test
    void localizedButtonsPreservePlanetAndTrait() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("exploration");
        var player = game.addPlayer("1", "Alice");
        player.setFaction(game, "sol");
        player.setColor("blue");
        Tile tile = new Tile("19", "301");
        game.setTile(tile);
        var planet = tile.getPlanetUnitHolders().getFirst();
        game.setLanguage("ru");
        var russian = ButtonHelper.getPlanetExplorationButtons(game, planet, player);
        assertThat(russian).isNotEmpty();
        assertThat(russian.getFirst().getLabel()).startsWith("Разведать ").hasSizeLessThanOrEqualTo(80);
        assertThat(ButtonHelper.explorationLabel(game, "A", "industrial", true))
                .isEqualTo("Разведать A как промышленную");
        assertThat(ButtonHelper.explorationLabel(game, "A", "cultural", true)).isEqualTo("Разведать A как культурную");
        assertThat(ButtonHelper.explorationLabel(game, "A", "hazardous", true)).isEqualTo("Разведать A как опасную");
        game.setLanguage("en");
        var english = ButtonHelper.getPlanetExplorationButtons(game, planet, player);
        assertThat(english.getFirst().getLabel()).startsWith("Explore ");
        assertThat(russian.getFirst().getCustomId())
                .isEqualTo(english.getFirst().getCustomId())
                .contains(planet.getName());
        assertThat(russian.getFirst().getEmoji()).isEqualTo(english.getFirst().getEmoji());
    }
}
