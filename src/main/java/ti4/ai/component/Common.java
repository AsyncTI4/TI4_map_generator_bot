package ti4.ai.component;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Predicate;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.FleetLimit;
import ti4.ai.scoring.ScoringReserve;
import ti4.ai.scoring.SpendCost;
import ti4.ai.sol.OrbitalDropRules;
import ti4.ai.tactical.GroundDrops;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;
import ti4.model.MapPositionMapper;

@UtilityClass
public class Common {

    public static Predicate<AiTurnContext> ability(String id) {
        return context -> context.seat().hasAbility(id);
    }

    public static Predicate<AiTurnContext> leader(String id) {
        return context -> context.seat().hasUnexhaustedLeader(id);
    }

    public static Predicate<AiTurnContext> unlocked(String id) {
        return context -> context.seat().hasLeaderUnlocked(id);
    }

    public static Predicate<AiTurnContext> agentHolder(String id) {
        return context -> context.seat().hasLeader(id) || context.seat().hasLeader("yssarilagent");
    }

    public static Predicate<AiTurnContext> resolving(String menuButton) {
        return context -> ComponentAbilityRules.isResolving(context, menuButton);
    }

    public static Predicate<AiTurnContext> breakthrough(String id) {
        return context -> context.seat().hasUnlockedBreakthrough(id);
    }

    public static double priciestUnit(AiTurnContext context, String argument) {
        Player owner = Worth.player(context.game(), argument).orElse(context.seat());
        return Worth.unitType(argument)
                .map(type -> 0.1 + Worth.unit(owner, type))
                .orElse(0.1);
    }

    public static Stream<Tile> neighbours(Game game, Tile tile) {
        return MapPositionMapper.getAdjacentTilePositions(tile.getPosition()).stream()
                .map(game::getTileByPosition)
                .filter(Objects::nonNull);
    }

    public static double onSelf(AiTurnContext context, String argument) {
        return context.faction().equals(argument) ? 1 : 0;
    }

    public static double weakestRival(AiTurnContext context, String argument) {
        return Worth.player(context.game(), argument)
                .filter(player -> player != context.seat())
                .map(player -> 1 / Worth.rival(context.game(), context.seat(), player))
                .orElse(0.0);
    }

    public static double strongestRival(AiTurnContext context, String argument) {
        return Worth.player(context.game(), argument)
                .filter(player -> player != context.seat())
                .map(player ->
                        Worth.rival(context.game(), context.seat(), player) + player.getTotalVictoryPoints() * 0.01)
                .orElse(0.0);
    }

    public static OptionalDouble strategyTokenCost(AiTurnContext context) {
        return OrbitalDropRules.tokenCost(context.game(), context.seat());
    }

    public static double groundDrop(AiTurnContext context, String argument) {
        Game game = context.game();
        Player seat = context.seat();
        List<String> tokens = Worth.tokens(argument);
        String planet = tokens.getLast();
        boolean mech = tokens.contains("mech") || tokens.contains("mf");
        return GroundDrops.drops(game, seat, Optional.empty()).stream()
                .filter(drop -> drop.planet().equals(planet))
                .mapToDouble(drop -> 0.1 + (mech ? drop.mech() : drop.infantry()))
                .findFirst()
                .orElse(seat.getPlanets().contains(planet) ? 0.05 : 0);
    }

    public static double structureSite(AiTurnContext context, String argument) {
        Game game = context.game();
        Player seat = context.seat();
        String name = Worth.tokens(argument).getLast();
        Tile tile = game.getTileFromPlanet(name);
        if (tile == null) return 0;
        UnitHolder planet = game.getUnitHolderFromPlanet(name);
        double home = tile == seat.getHomeSystemTile() ? 2 : 0;
        double value = planet instanceof Planet held ? BoardView.planetValue(held) : 0;
        double crowded = planet == null ? 0 : BoardView.count(planet, seat, UnitType.Pds);
        return Math.max(0.1, 1 + home + 0.25 * value - 0.5 * crowded);
    }

    public static double freeFleetRoom(Player seat, Tile tile) {
        return FleetLimit.ships(seat) - BoardView.nonFighterShips(BoardView.space(tile), seat);
    }

    public static int freeCapacity(Player seat, Tile tile) {
        UnitHolder space = BoardView.space(tile);
        int capacity = BoardView.ships(space, seat).entrySet().stream()
                .mapToInt(ship -> ship.getValue() * BoardView.capacity(seat, ship.getKey()))
                .sum();
        int used = BoardView.count(space, seat, UnitType.Fighter) + BoardView.groundForces(space, seat);
        return Math.max(0, capacity + BoardView.dockCapacity(seat, tile) - used);
    }

    public static boolean canSpend(AiTurnContext context, int resources) {
        return ScoringReserve.planAfterReserve(context.game(), context.seat(), SpendCost.resources(resources))
                .isPresent();
    }

    public static Stream<Tile> tiles(Game game) {
        return game.getTileMap().values().stream();
    }

    public static double takeablePlanets(Game game, Player seat, Tile tile) {
        return BoardView.planets(tile).stream()
                .filter(planet -> BoardView.controller(game, planet.getName()) != seat)
                .filter(planet -> !BoardView.enemyGroundForcesOn(game, seat, planet))
                .mapToDouble(BoardView::planetValue)
                .sum();
    }

    public static int ownUnits(Game game, Player seat, UnitType type) {
        return tiles(game)
                .mapToInt(tile -> BoardView.countInTile(tile, seat, type))
                .sum();
    }

    public static Comparator<Tile> byFleet(Player seat) {
        return Comparator.comparingDouble(tile -> Worth.fleet(seat, tile));
    }
}
