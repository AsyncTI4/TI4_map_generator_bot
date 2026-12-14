package ti4.service.breakthrough;

import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class ParticleSynthesisService {

    private static final String BREAKTHROUGH_ID = "ghostbt";

    public static void applyProductionDiscount(Game game, Player player, Tile tile) {
        int discount = productionDiscount(game, player, tile);
        if (discount > 0) {
            player.addSpentThing(BREAKTHROUGH_ID + discount);
        }
    }

    public static int productionDiscount(Game game, Player player, Tile tile) {
        int discount = discountBeforeProducing(game, player, tile);
        if (producedWormholeFlagship(game, player)) {
            discount--;
        }
        return Math.max(0, discount);
    }

    public static int discountBeforeProducing(Game game, Player player, Tile tile) {
        if (tile == null || !player.hasUnlockedBreakthrough(BREAKTHROUGH_ID)) {
            return 0;
        }
        return tile.getWormholes(game).size();
    }

    private static boolean producedWormholeFlagship(Game game, Player player) {
        return Tile.creussFlagshipColors(game).contains(player.getColor())
                && player.getCurrentProducedUnits().keySet().stream()
                        .map(producedUnit -> producedUnit.split("_")[0])
                        .anyMatch(unit -> Units.findUnitType(unit) == UnitType.Flagship);
    }
}
