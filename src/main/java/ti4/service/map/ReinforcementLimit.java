package ti4.service.map;

import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;

@UtilityClass
public class ReinforcementLimit {

    public static int placeable(Game game, Player player, String asyncId, int amount) {
        int unitCap = player.getUnitCap(asyncId);
        if (!game.isCcNPlasticLimit() || "ff".equals(asyncId) || unitCap < 0) return amount;
        int left = unitCap - ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, asyncId);
        return Math.clamp(left, 0, amount);
    }
}
