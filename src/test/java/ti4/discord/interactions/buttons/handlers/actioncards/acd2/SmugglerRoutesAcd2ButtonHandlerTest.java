package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class SmugglerRoutesAcd2ButtonHandlerTest extends BaseTi4Test {

    private static final String ORIGIN = "000";
    private static final String ASTEROID_FIELD = "101";
    private static final String SUPERNOVA = "102";
    private static final String WELLON = "103";
    private static final String EMPTY_SPACE = "104";

    private Game game;
    private Player sol;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("smuggler-routes-destinations");
        sol = addPlayer("200000000000000001", "sol", "blue");
        addPlayer("200000000000000002", "hacan", "yellow");
        game.setTile(new Tile("46", ORIGIN));
        game.setTile(new Tile("44", ASTEROID_FIELD));
        game.setTile(new Tile("43", SUPERNOVA));
        game.setTile(new Tile("19", WELLON));
        game.setTile(new Tile("48", EMPTY_SPACE));
        place(ORIGIN, "space", UnitType.Cruiser, "blue");
    }

    private Player addPlayer(String id, String faction, String color) {
        Player player = game.addPlayer(id, faction);
        player.setFaction(faction);
        player.setColor(color);
        return player;
    }

    private void place(String position, String holder, UnitType unit, String color) {
        game.getTileByPosition(position).getUnitHolders().get(holder).addUnit(Units.getUnitKey(unit, color), 1);
    }

    private List<String> destinations() {
        return SmugglerRoutesAcd2ButtonHandler.destinations(game, sol, ORIGIN).stream()
                .map(Tile::getPosition)
                .toList();
    }

    // "Ignore the effects of anomalies": no Antimass Deflectors or Magmus Reactor needed.
    @Test
    void offersAnomaliesAndSkipsTheOrigin() {
        assertThat(destinations()).containsExactlyInAnyOrder(ASTEROID_FIELD, SUPERNOVA, WELLON, EMPTY_SPACE);
    }

    // The card says units, not ships, so ground forces on a planet block the system too.
    @Test
    void refusesSystemsWithAnyUnitOfAnotherPlayer() {
        place(WELLON, "wellon", UnitType.Infantry, "yellow");
        place(EMPTY_SPACE, "space", UnitType.Fighter, "yellow");

        assertThat(destinations()).containsExactlyInAnyOrder(ASTEROID_FIELD, SUPERNOVA);
    }

    @Test
    void allowsSystemsWithOnlyYourOwnUnits() {
        place(WELLON, "wellon", UnitType.Infantry, "blue");

        assertThat(destinations()).contains(WELLON);
    }
}
