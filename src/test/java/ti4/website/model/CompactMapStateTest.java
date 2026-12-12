package ti4.website.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.helpers.Units;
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
    void canonicalizesEightSlotUnitStatesToTheFourSlotWebsiteFormat() {
        assertThat(CompactMapState.compactUnitStates(List.of(1, 0, 0, 0, 0, 0, 0, 0)))
                .isEqualTo(List.of(1, 0, 0, 0));
        assertThat(CompactMapState.compactUnitStates(List.of(0, 0, 0, 0, 0, 0, 1, 0)))
                .isEqualTo(List.of(0, 0, 1, 0));

        assertThat(serializeUnitState(List.of(1, 0, 0, 0, 0, 0, 0, 0))).contains("[\"u\",\"cv\",1,0,0,0]");
    }

    private static String serializeUnitState(List<Integer> unitState) {
        Game game = new Game();
        var player = game.addPlayer("user", "user");
        player.setFaction(game, "sol");
        player.setColor("red");
        Tile tile = new Tile("18", "000");
        tile.getUnitHolders()
                .get(Constants.SPACE)
                .addUnitsWithStates(Units.getUnitKey(UnitType.Carrier, player.getColorID()), unitState);
        game.setTile(tile);

        return CompactMapState.serialize(game);
    }
}
