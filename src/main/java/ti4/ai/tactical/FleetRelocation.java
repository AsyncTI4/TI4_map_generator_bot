package ti4.ai.tactical;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.FleetLimit;
import ti4.ai.eval.MovementGraph;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class FleetRelocation {

    private static final double MIN_GAIN = 0.5;

    public record Route(String destination, String origin, double gain) {}

    public static List<Route> toOwnTokens(Game game, Player seat) {
        DefenseOutlook outlook = new DefenseOutlook(game, seat);
        List<Tile> destinations = game.getTileMap().values().stream()
                .filter(tile -> canArrive(game, seat, tile))
                .toList();
        List<Tile> origins = game.getTileMap().values().stream()
                .filter(tile -> canLeave(game, seat, tile))
                .toList();
        Map<String, Defenders> gathered = new HashMap<>();
        destinations.forEach(tile -> gathered.put(tile.getPosition(), Defenders.of(seat, tile)));
        Set<String> departed = new HashSet<>();
        Set<String> reinforced = new HashSet<>();
        List<Route> routes = new ArrayList<>();
        while (true) {
            Optional<Route> best = destinations.stream()
                    .filter(tile -> !departed.contains(tile.getPosition()))
                    .flatMap(tile -> origins.stream()
                            .filter(origin -> origin != tile)
                            .filter(origin -> !departed.contains(origin.getPosition()))
                            .filter(origin -> !reinforced.contains(origin.getPosition()))
                            .filter(origin -> fits(seat, gathered.get(tile.getPosition()), origin))
                            .map(origin -> route(outlook, seat, tile, gathered.get(tile.getPosition()), origin)))
                    .max(Comparator.comparingDouble(Route::gain))
                    .filter(route -> route.gain() >= MIN_GAIN);
            if (best.isEmpty()) return routes;
            Route chosen = best.get();
            routes.add(chosen);
            departed.add(chosen.origin());
            reinforced.add(chosen.destination());
            List<UnitMove> arriving = fleet(seat, game.getTileByPosition(chosen.origin()));
            gathered.computeIfPresent(chosen.destination(), (position, defenders) -> defenders.arriving(arriving));
        }
    }

    private static Route route(
            DefenseOutlook outlook, Player seat, Tile destination, Defenders defenders, Tile origin) {
        List<UnitMove> moves = fleet(seat, origin);
        double saved = outlook.cost(destination, defenders) - outlook.cost(destination, defenders.arriving(moves));
        return new Route(destination.getPosition(), origin.getPosition(), saved - outlook.leaveCost(origin, moves));
    }

    private static boolean canArrive(Game game, Player seat, Tile tile) {
        return tile.hasPlayerCC(seat)
                && !BoardView.hasEnemyShips(game, seat, tile)
                && !tile.isNebula()
                && MovementGraph.canEnter(game, seat, tile);
    }

    private static boolean canLeave(Game game, Player seat, Tile tile) {
        boolean strandsPassengers = tile.hasPlayerCC(seat) && BoardView.groundForces(BoardView.space(tile), seat) > 0;
        return BoardView.nonFighterShips(BoardView.space(tile), seat) > 0
                && !strandsPassengers
                && !tile.isGravityRift(game, seat);
    }

    private static boolean fits(Player seat, Defenders gathered, Tile origin) {
        int present = gathered.ships().total() - gathered.ships().count(UnitType.Fighter);
        return present + BoardView.nonFighterShips(BoardView.space(origin), seat) <= FleetLimit.ships(seat);
    }

    private static List<UnitMove> fleet(Player seat, Tile origin) {
        List<UnitMove> moves = new ArrayList<>();
        BoardView.ships(BoardView.space(origin), seat).forEach((type, count) -> moves.add(move(origin, type, count)));
        for (UnitType type : BoardView.GROUND_FORCES) {
            int carried = BoardView.count(BoardView.space(origin), seat, type);
            if (carried > 0) moves.add(move(origin, type, carried));
        }
        return moves;
    }

    private static UnitMove move(Tile origin, UnitType type, int count) {
        return new UnitMove(origin.getPosition(), BoardView.SPACE, type, count);
    }
}
