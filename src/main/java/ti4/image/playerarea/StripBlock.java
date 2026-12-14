package ti4.image.playerarea;

import java.io.Serializable;
import ti4.game.Player;

@FunctionalInterface
interface StripBlock extends Serializable {
    int draw(PlayerAreaContext ctx, Player player, int x, int y);
}
