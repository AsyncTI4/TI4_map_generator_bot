package ti4.image.playerarea;

import java.util.List;
import ti4.game.Player;

final class CardStrip {

    private static final List<StripBlock> BLOCKS =
            ClassicBlocks.STRIP.stream().map(ClassicBlocks.Strip::block).toList();

    private CardStrip() {}

    static int draw(PlayerAreaContext ctx, Player player, int x, int y) {
        for (StripBlock block : BLOCKS) {
            x = block.draw(ctx, player, x, y);
        }
        return x;
    }
}
