package ti4.website.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class CompactMapStateTest extends BaseTi4Test {

    @Test
    void serializesUnknownTokenWithNullEntityId() {
        Game game = new Game();
        Tile tile = new Tile("18", "000");
        tile.getSpaceUnitHolder().addToken("unknown-token.png");
        game.setTile(tile);

        String serialized = CompactMapState.serialize(game);

        assertThat(serialized).contains("[\"t\",null,1]");
    }

    @Test
    void serializesUnitsSavedWithEightStateCounts() {
        // Saves written after the hallowed state was added carry eight counts per unit (pbd31995 crash).
        Game game = new Game();
        UnitKey dreadnought = seatPlayerWithTile(game);
        game.getTileByPosition("000")
                .getSpaceUnitHolder()
                .getUnitsByState()
                .put(dreadnought, new ArrayList<>(List.of(1, 0, 0, 0, 0, 0, 0, 0)));

        String serialized = CompactMapState.serialize(game);

        assertThat(serialized).contains("[\"u\",\"dn\",1,0,0,0]");
    }

    @Test
    void foldsHallowedUnitsIntoTheirDamageAndGalvanizeSlot() {
        Game game = new Game();
        UnitKey dreadnought = seatPlayerWithTile(game);
        List<Integer> states = UnitState.emptyList();
        states.set(UnitState.none.ordinal(), 1);
        states.set(UnitState.hll.ordinal(), 2);
        states.set(UnitState.dmg_glv_hll.ordinal(), 1);
        game.getTileByPosition("000").getSpaceUnitHolder().addUnitsWithStates(dreadnought, states);

        String serialized = CompactMapState.serialize(game);

        assertThat(serialized).contains("[\"u\",\"dn\",3,0,0,1]");
    }

    @Test
    void padsUnitsSavedWithFourStateCounts() {
        Game game = new Game();
        UnitKey dreadnought = seatPlayerWithTile(game);
        game.getTileByPosition("000")
                .getSpaceUnitHolder()
                .getUnitsByState()
                .put(dreadnought, new ArrayList<>(List.of(0, 1, 0, 0)));

        String serialized = CompactMapState.serialize(game);

        assertThat(serialized).contains("[\"u\",\"dn\",0,1,0,0]");
    }

    private static UnitKey seatPlayerWithTile(Game game) {
        Player player = game.addPlayer("p1", "p1");
        player.setFaction(game, "letnev");
        player.setColor("red");
        game.setTile(new Tile("18", "000"));
        return Units.getUnitKey(UnitType.Dreadnought, player.getColor());
    }
}
