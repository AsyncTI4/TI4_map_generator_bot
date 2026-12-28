package ti4.ai.component;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToDoubleBiFunction;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.eval.BoardView;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.AliasHandler;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class Worth {

    public static final double TOKEN = 2.4;
    public static final double CARD = 1.2;
    public static final double PER_COST = 0.8;
    private static final double RIVAL_SHARE = 0.35;
    private static final double RIVAL_POINT_SHARE = 0.1;
    private static final double RIVAL_FLOOR = 0.15;
    private static final double RIVAL_CEILING = 0.8;
    private static final Set<UnitType> GROUND = Set.of(UnitType.Infantry, UnitType.Mech);

    public static double rival(Game game, Player seat, Player other) {
        if (other == seat || !other.isRealPlayer()) return 0;
        double average = game.getRealPlayers().stream()
                .mapToInt(Player::getTotalVictoryPoints)
                .average()
                .orElse(0);
        double share = RIVAL_SHARE + RIVAL_POINT_SHARE * (other.getTotalVictoryPoints() - average);
        return Math.clamp(share, RIVAL_FLOOR, RIVAL_CEILING);
    }

    public static double unit(Player owner, UnitType type) {
        return BoardView.model(owner, type)
                .map(model -> model.getCost() * PER_COST)
                .orElse(0.0);
    }

    public static double units(Player owner, @Nullable UnitHolder holder, Collection<UnitType> types) {
        if (holder == null) return 0;
        return types.stream()
                .mapToDouble(type -> BoardView.count(holder, owner, type) * unit(owner, type))
                .sum();
    }

    public static double fleet(Player owner, Tile tile) {
        return PER_COST * BoardView.shipCost(BoardView.space(tile), owner);
    }

    public static double everything(Player owner, Tile tile) {
        double ground = tile.getUnitHolders().values().stream()
                .mapToDouble(holder -> units(owner, holder, GROUND))
                .sum();
        return fleet(owner, tile) + ground;
    }

    public static double rivals(Game game, Player seat, ToDoubleBiFunction<Player, Double> value) {
        return game.getRealPlayers().stream()
                .filter(other -> other != seat)
                .mapToDouble(other -> value.applyAsDouble(other, rival(game, seat, other)))
                .sum();
    }

    public static double damage(Game game, Player seat, Tile tile, ToDoubleBiFunction<Player, Tile> value) {
        return rivals(game, seat, (other, weight) -> weight * value.applyAsDouble(other, tile));
    }

    public static Optional<Tile> tile(Game game, String argument) {
        return tokens(argument).stream()
                .map(game::getTileByPosition)
                .filter(tile -> tile != null)
                .findFirst();
    }

    public static Optional<Player> player(Game game, String argument) {
        return tokens(argument).stream()
                .map(game::getPlayerFromColorOrFaction)
                .filter(player -> player != null)
                .findFirst();
    }

    public static Optional<Planet> planet(Game game, String argument) {
        return tokens(argument).stream()
                .map(name -> game.getPlanetsInfo().get(name))
                .filter(planet -> planet != null)
                .findFirst();
    }

    public static Optional<UnitType> unitType(String argument) {
        for (String token : tokens(argument)) {
            String name = AliasHandler.resolveUnit(token.replace("damaged", ""));
            Optional<UnitType> found = Arrays.stream(UnitType.values())
                    .filter(type -> type.value.equals(name) || type.name().equalsIgnoreCase(name))
                    .findFirst();
            if (found.isPresent()) return found;
        }
        return Optional.empty();
    }

    public static int number(String argument, int fallback) {
        return tokens(argument).stream()
                .filter(StringUtils::isNumeric)
                .map(Integer::parseInt)
                .findFirst()
                .orElse(fallback);
    }

    public static List<String> tokens(String argument) {
        return List.of(StringUtils.split(argument, '_'));
    }

    public static List<Tile> ownTiles(Game game, Player seat) {
        return game.getTileMap().values().stream()
                .filter(tile -> BoardView.hasOwnShips(seat, tile)
                        || BoardView.planets(tile).stream()
                                .anyMatch(planet -> BoardView.groundForces(planet, seat) > 0))
                .toList();
    }
}
