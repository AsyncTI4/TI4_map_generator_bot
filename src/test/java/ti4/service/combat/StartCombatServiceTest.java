package ti4.service.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;
import ti4.testUtils.BaseTi4Test;

class StartCombatServiceTest extends BaseTi4Test {

    @Test
    void sustainCheckIgnoresMissingOwnersAndModelsWhileCountingKnownShips() {
        Game game = new Game();
        Player player = game.addPlayer("1", "Player");
        player.setFaction(game, "sol");
        player.setColor("blue");
        player.setUnitsOwned(Set.of("dreadnought"));
        UnitHolder space = new Tile("18", "000").getSpaceUnitHolder();

        space.addUnit(Units.getUnitKey(UnitType.Flagship, player.getColorID()), 1);
        assertFalse(StartCombatService.hasShipWithSustainDamage(game, space));

        space.addUnit(Units.getUnitKey(UnitType.Dreadnought, "red"), 1);
        assertFalse(StartCombatService.hasShipWithSustainDamage(game, space));

        space.addUnit(Units.getUnitKey(UnitType.Dreadnought, player.getColorID()), 1);
        assertTrue(StartCombatService.hasShipWithSustainDamage(game, space));
    }
}
