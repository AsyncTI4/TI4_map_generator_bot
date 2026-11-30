package ti4.image.playerarea;

import java.io.Serializable;
import ti4.game.Player;

@FunctionalInterface
interface RightBlock extends Serializable {
    int draw(PlayerAreaContext ctx, AreaSlot slot, Player player, int xDeltaFromRight, int y);
}
