package ti4.image.playerarea;

import ti4.ResourceHelper;
import ti4.game.Game;
import ti4.game.Player;
import ti4.image.io.ImageHelper;
import ti4.service.map.PlayerAreaSupplies;

final class HallowedTokens {

    private HallowedTokens() {}

    static int draw(PlayerAreaContext ctx, AreaSlot slot, Player player, int xDeltaFromRight, int y) {
        if (!player.hasAbility("einherjar_descent")) {
            return xDeltaFromRight;
        }
        Game game = ctx.game();
        String tokenFile = ResourceHelper.getResourceFromFolder("extra/", "marker_hallowed.png");
        int hallowed = PlayerAreaSupplies.hallowedCount(game, player);
        return TokenSupply.drawRemaining(
                ctx,
                slot,
                TokenSupply.zigzag(PlayerAreaSupplies.HALLOWED_TOKENS, 20, 20),
                ImageHelper.read(tokenFile),
                PlayerAreaSupplies.HALLOWED_TOKENS - hallowed,
                xDeltaFromRight,
                y);
    }
}
