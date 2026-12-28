package ti4.ai.ghost;

import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.adjacency.Adjacency;

public final class CreussKit implements FactionKit {

    private static final double WORMHOLE_BASE = 0.3;
    private static final double NEARBY_SHARE = 0.25;
    private static final double SWAP_SHARE = 0.5;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("place a fighter with Sai Seravus", "placeGhostCommanderFF_")
                        .when(Common.unlocked("ghostcommander"))
                        .scoredBy((context, position) -> Worth.tile(context.game(), position)
                                .map(tile -> (double) Common.freeCapacity(context.seat(), tile))
                                .orElse(0.0))
                        .repeated(),
                ButtonChoice.of("choose the Creuss wormhole to move", "creussIFFStart_")
                        .scoredBy(CreussKit::tokenToMove),
                ButtonChoice.of("place the Creuss wormhole", "creussIFFResolve_")
                        .scoredBy(CreussKit::wormholeSite),
                ButtonChoice.of("bring the rich system closer with Riftwalker Meian", "creussHeroStep1_")
                        .scoredBy(CreussKit::swapFrom),
                ButtonChoice.of("swap the systems with Riftwalker Meian", "creussHeroStep2_")
                        .scoredBy(CreussKit::swapWith));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.technology(
                        "Wormhole Generator",
                        "wg",
                        context -> Net.free(Common.tiles(context.game())
                                .filter(tile -> !tile.isHomeSystem(context.game()))
                                .mapToDouble(tile -> wormholeValue(context.game(), context.seat(), tile))
                                .max()
                                .orElse(0))),
                ComponentAbility.hero("Riftwalker Meian", "ghosthero", CreussKit::swapGain));
    }

    private static double tokenToMove(AiTurnContext context, String type) {
        return Common.tiles(context.game())
                .filter(tile -> BoardView.space(tile) != null
                        && BoardView.space(tile).getTokenList().stream()
                                .anyMatch(token -> token.contains("creuss" + type)))
                .findFirst()
                .map(tile -> Math.max(0.1, 3 - wormholeValue(context.game(), context.seat(), tile)))
                .orElse(4.0);
    }

    private static double wormholeSite(AiTurnContext context, String argument) {
        return Worth.tile(context.game(), argument)
                .map(tile -> 0.01 + wormholeValue(context.game(), context.seat(), tile))
                .orElse(0.0);
    }

    static double wormholeValue(Game game, Player seat, Tile tile) {
        if (!tile.getWormholes(game).isEmpty() || BoardView.hasEnemyShips(game, seat, tile)) return 0;
        double around = Adjacency.of(game, seat).forMovement().from(tile.getPosition()).stream()
                .map(game::getTileByPosition)
                .filter(neighbour -> neighbour != null && neighbour != tile)
                .mapToDouble(neighbour -> Common.takeablePlanets(game, seat, neighbour))
                .sum();
        return WORMHOLE_BASE + NEARBY_SHARE * (Common.takeablePlanets(game, seat, tile) + NEARBY_SHARE * around);
    }

    private static double swapGain(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        double from = Common.tiles(game)
                .filter(tile -> swappable(game, seat, tile))
                .mapToDouble(tile -> remoteValue(game, seat, tile))
                .max()
                .orElse(0);
        double nearest = Common.tiles(game)
                .filter(tile -> swappable(game, seat, tile) && nearHome(game, seat, tile))
                .mapToDouble(tile -> stayingValue(game, seat, tile))
                .min()
                .orElse(Double.MAX_VALUE);
        return Math.max(0, SWAP_SHARE * (from - nearest));
    }

    private static boolean swappable(Game game, Player seat, Tile tile) {
        return !tile.isHomeSystem(game)
                && !tile.isFracture()
                && tile.getPosition().chars().allMatch(Character::isDigit)
                && (!tile.getWormholes(game).isEmpty()
                        || BoardView.hasOwnShips(seat, tile)
                        || BoardView.planets(tile).stream()
                                .anyMatch(planet -> BoardView.groundForces(planet, seat) > 0));
    }

    private static boolean nearHome(Game game, Player seat, Tile tile) {
        Tile gate = game.getTileFromPlanet("creuss");
        return Adjacency.of(game, seat).forMovement().into(tile.getPosition()).stream()
                .map(game::getTileByPosition)
                .anyMatch(near -> near != null && (near == gate || BoardView.hasOwnShips(seat, near)));
    }

    private static double remoteValue(Game game, Player seat, Tile tile) {
        if (nearHome(game, seat, tile)) return 0;
        return Common.takeablePlanets(game, seat, tile) - Worth.damage(game, seat, tile, Worth::fleet);
    }

    private static double stayingValue(Game game, Player seat, Tile tile) {
        return Common.takeablePlanets(game, seat, tile) + 2 * Worth.everything(seat, tile);
    }

    private static double swapFrom(AiTurnContext context, String position) {
        return Worth.tile(context.game(), position)
                .map(tile -> Math.max(0.01, remoteValue(context.game(), context.seat(), tile)))
                .orElse(0.0);
    }

    private static double swapWith(AiTurnContext context, String argument) {
        Game game = context.game();
        Player seat = context.seat();
        Tile target = game.getTileByPosition(Worth.tokens(argument).getLast());
        if (target == null || target.isHomeSystem(game)) return 0.001;
        double near = nearHome(game, seat, target) ? 50 : 1;
        return Math.max(0.01, near - stayingValue(game, seat, target));
    }
}
