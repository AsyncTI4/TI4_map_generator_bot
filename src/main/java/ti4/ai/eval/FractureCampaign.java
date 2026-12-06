package ti4.ai.eval;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.tactical.StyxFleetOdds;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class FractureCampaign {

    public static final int DOCK_RANGE = 2;
    public static final int DREADNOUGHTS = 3;
    public static final int CARRIERS = 1;
    public static final int TAKING_SHIPS = DREADNOUGHTS + CARRIERS;
    public static final int INFANTRY = 6;
    public static final double FOREIGN_ROUTE_SHARE = 0.5;
    public static final int GATHER_ACTIONS = 2;
    public static final int GATHER_FLEET_MAX = 6;
    private static final List<UnitType> HEAVY_SHIPS = List.of(UnitType.Warsun, UnitType.Flagship);

    public static Optional<Tile> dock(Game game, Player seat) {
        if (!styxToTake(game, seat)) return Optional.empty();
        Tile best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Tile tile : game.getTileMap().values()) {
            if (!hasDock(seat, tile)) continue;
            int distance = distanceToIngress(game, seat, tile);
            if (distance < bestDistance) {
                best = tile;
                bestDistance = distance;
            }
        }
        return Optional.ofNullable(best);
    }

    public static boolean takesStyx(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.STYX_TAKE);
    }

    public static int fleetShips(Game game, Player seat) {
        boolean countsHeavyShips = takesStyx(seat) && sizesByOdds(game, seat);
        return fleetShips(game, seat, countsHeavyShips ? heavyShips(game, seat) : Map.of());
    }

    private static int fleetShips(Game game, Player seat, Map<UnitType, Integer> heavyShips) {
        if (!takesStyx(seat)) return TAKING_SHIPS;
        if (sizesByOdds(game, seat)) {
            int byOdds = StyxFleetOdds.dreadnoughts(game, seat) + CARRIERS + shipCount(heavyShips);
            return Math.max(byOdds, strongestRivalFleet(game, seat));
        }
        return Math.max(TAKING_SHIPS, strongestRivalFleet(game, seat));
    }

    public static boolean sizesByOdds(Game game, Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.STYX_FLEET_BY_ODDS)
                && styxTile(game).isPresent();
    }

    public static int gatheringFleet(Game game, Player seat) {
        Optional<Tile> styx = styxTile(game);
        if (!takesStyx(seat) || styx.isEmpty() || !styxToTake(game, seat)) return 0;
        Map<String, Map<UnitType, Integer>> gathered = MoveBudget.shipsWithin(
                game,
                seat,
                styx.get(),
                Journey.rounds(GATHER_ACTIONS),
                tile -> true,
                FractureCampaign::countsTowardFleet,
                GATHER_FLEET_MAX);
        int ships = gathered.values().stream()
                .flatMap(stack -> stack.entrySet().stream())
                .filter(entry -> entry.getKey() != UnitType.Fighter)
                .mapToInt(Map.Entry::getValue)
                .sum();
        return Math.min(GATHER_FLEET_MAX, ships);
    }

    private static double countsTowardFleet(UnitType type) {
        return BoardView.MOVING_SHIPS.contains(type) ? 1 : 0;
    }

    public static Optional<Tile> styxTile(Game game) {
        return FracturePrize.tiles(game).stream()
                .filter(tile -> tile.getPlanetUnitHolders().stream().anyMatch(FracturePrize::isStyx))
                .findFirst();
    }

    public static int dreadnoughts(Game game, Player seat) {
        return dreadnoughts(game, seat, heavyShips(game, seat));
    }

    private static int dreadnoughts(Game game, Player seat, Map<UnitType, Integer> heavyShips) {
        int dreadnoughts = fleetShips(game, seat, heavyShips) - CARRIERS;
        if (heavyShips.isEmpty()) return dreadnoughts;
        return Math.max(0, dreadnoughts - shipCount(heavyShips));
    }

    public static int carriers(Game game, Player seat) {
        Map<UnitType, Integer> heavyShips = heavyShips(game, seat);
        return carriersFor(seat, dreadnoughts(game, seat, heavyShips), heavyShips);
    }

    public static Map<UnitType, Integer> fleet(Game game, Player seat) {
        Map<UnitType, Integer> heavyShips = heavyShips(game, seat);
        int dreadnoughts = dreadnoughts(game, seat, heavyShips);
        Map<UnitType, Integer> fleet = new EnumMap<>(UnitType.class);
        fleet.putAll(heavyShips);
        fleet.put(UnitType.Dreadnought, dreadnoughts);
        fleet.put(UnitType.Carrier, carriersFor(seat, dreadnoughts, heavyShips));
        return fleet;
    }

    public static int carriersFor(Player seat, int dreadnoughts, Map<UnitType, Integer> heavyShips) {
        if (!countsHeavyShips(seat) || heavyShips.isEmpty()) return CARRIERS;
        int room = dreadnoughts * BoardView.capacity(seat, UnitType.Dreadnought) + room(seat, heavyShips);
        return room >= INFANTRY ? 0 : CARRIERS;
    }

    public static int infantry(Game game, Player seat) {
        if (!takesStyx(seat)) return INFANTRY;
        Map<UnitType, Integer> heavyShips = heavyShips(game, seat);
        int dreadnoughts = dreadnoughts(game, seat, heavyShips);
        int room = dreadnoughts * BoardView.capacity(seat, UnitType.Dreadnought)
                + carriersFor(seat, dreadnoughts, heavyShips) * BoardView.capacity(seat, UnitType.Carrier)
                + room(seat, heavyShips);
        if (sizesByOdds(game, seat)) return room;
        return Math.max(INFANTRY, room);
    }

    public static Map<UnitType, Integer> heavyShips(Game game, Player seat) {
        if (!countsHeavyShips(seat)) return Map.of();
        Optional<Tile> dock = dock(game, seat);
        if (dock.isEmpty()) return Map.of();
        UnitHolder space = BoardView.space(dock.get());
        Map<UnitType, Integer> heavy = new EnumMap<>(UnitType.class);
        for (UnitType type : HEAVY_SHIPS) {
            int count = BoardView.count(space, seat, type);
            if (count > 0) heavy.put(type, count);
        }
        return heavy;
    }

    public static int room(Player seat, Map<UnitType, Integer> ships) {
        return ships.entrySet().stream()
                .mapToInt(entry -> entry.getValue() * BoardView.capacity(seat, entry.getKey()))
                .sum();
    }

    private static int shipCount(Map<UnitType, Integer> ships) {
        return ships.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static boolean countsHeavyShips(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.CAPACITY_PRODUCTION);
    }

    private static int strongestRivalFleet(Game game, Player seat) {
        int strongest = 0;
        for (Player rival : game.getRealPlayers()) {
            if (rival == seat) continue;
            for (Tile tile : game.getTileMap().values()) {
                strongest = Math.max(strongest, BoardView.nonFighterShips(BoardView.space(tile), rival));
            }
        }
        return strongest;
    }

    public static double routeShare(Game game, Player seat) {
        return routeShare(game, seat, Territory.of(game, seat));
    }

    public static double routeShare(Game game, Player seat, Territory territory) {
        if (ownsAnIngress(game, territory)) return 1;
        boolean reachable = AiExperiments.enabled(seat, AiExperiments.Experiment.STYX_MARCH_PROGRESS)
                && reachesAnOpenIngress(game, seat);
        return reachable ? 1 : FOREIGN_ROUTE_SHARE;
    }

    private static boolean ownsAnIngress(Game game, Territory territory) {
        return game.getTileMap().values().stream()
                .filter(FracturePrize::hasIngress)
                .map(territory::zone)
                .anyMatch(zone ->
                        zone == Territory.Zone.HOME || zone == Territory.Zone.LANE || zone == Territory.Zone.SLICE);
    }

    private static boolean reachesAnOpenIngress(Game game, Player seat) {
        List<Tile> open = game.getTileMap().values().stream()
                .filter(FracturePrize::hasIngress)
                .filter(tile -> MovementGraph.canEnter(game, seat, tile) && !BoardView.hasEnemyShips(game, seat, tile))
                .toList();
        if (open.isEmpty()) return false;
        for (Tile tile : game.getTileMap().values()) {
            if (BoardView.nonFighterShips(BoardView.space(tile), seat) <= 0) continue;
            if (open.contains(tile)) return true;
            int budget = MoveBudget.searchBudget(game, seat, tile);
            if (budget <= 0) continue;
            Map<String, Integer> reach = MovementGraph.distances(game, seat, tile.getPosition(), budget);
            if (open.stream().anyMatch(ingress -> reach.containsKey(ingress.getPosition()))) return true;
        }
        return false;
    }

    public static boolean isDock(Game game, Player seat, Tile tile) {
        return dock(game, seat).filter(found -> found == tile).isPresent();
    }

    public static boolean styxToTake(Game game, Player seat) {
        return FracturePrize.tiles(game).stream()
                .flatMap(tile -> tile.getPlanetUnitHolders().stream())
                .filter(FracturePrize::isStyx)
                .map(Planet::getName)
                .anyMatch(styx -> !seat.getPlanets().contains(styx));
    }

    private static int distanceToIngress(Game game, Player seat, Tile tile) {
        Map<String, Integer> reach = MovementGraph.distances(game, seat, tile.getPosition(), DOCK_RANGE);
        return reach.entrySet().stream()
                .filter(entry -> {
                    Tile reached = game.getTileByPosition(entry.getKey());
                    return reached != null && FracturePrize.hasIngress(reached);
                })
                .mapToInt(Map.Entry::getValue)
                .min()
                .orElse(Integer.MAX_VALUE);
    }

    private static boolean hasDock(Player seat, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> BoardView.count(planet, seat, UnitType.Spacedock) > 0);
    }
}
