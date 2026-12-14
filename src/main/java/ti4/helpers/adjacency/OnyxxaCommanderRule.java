package ti4.helpers.adjacency;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Constants;

final class OnyxxaCommanderRule implements SymmetricAdjacencyRule {

    private static final String KREEL = "onyxxacommander";
    private static final ThreadLocal<Boolean> RESOLVING = ThreadLocal.withInitial(() -> false);

    @Override
    public void from(AdjacencyContext context, String position, Set<String> adjacent) {
        if (!context.isMovement() || RESOLVING.get()) return;
        Player player = context.getPlayer();
        Game game = context.getGame();
        if (player == null || !game.playerHasLeaderUnlockedOrAlliance(player, KREEL)) return;

        Links links = context.memo("onyxxaCommander", () -> links(game, player));
        if (links.nearIngress().contains(position)) adjacent.addAll(links.egress());
        if (links.egress().contains(position)) adjacent.addAll(links.nearIngress());
    }

    private static Links links(Game game, Player player) {
        Set<String> egress = positionsWhere(game, tile -> tile.hasEgress() || hasToken(tile, Constants.TOKEN_EGRESS));
        Set<String> ingress =
                positionsWhere(game, tile -> tile.hasIngress() || hasToken(tile, Constants.TOKEN_INGRESS));
        if (egress.isEmpty() || ingress.isEmpty()) return new Links(Set.of(), Set.of());

        RESOLVING.set(true);
        try {
            Adjacency movement = Adjacency.of(game, player).forMovement();
            Set<String> nearIngress = new HashSet<>();
            ingress.forEach(position -> nearIngress.addAll(movement.into(position)));
            return new Links(nearIngress, egress);
        } finally {
            RESOLVING.remove();
        }
    }

    private static Set<String> positionsWhere(Game game, Predicate<Tile> condition) {
        return game.getTileMap().values().stream()
                .filter(condition)
                .map(Tile::getPosition)
                .collect(Collectors.toSet());
    }

    private static boolean hasToken(Tile tile, String token) {
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            if (unitHolder.getTokenList().contains(token)) return true;
        }
        return false;
    }

    private record Links(Set<String> nearIngress, Set<String> egress) {}
}
