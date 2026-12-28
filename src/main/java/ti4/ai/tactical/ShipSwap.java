package ti4.ai.tactical;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class ShipSwap {

    private static final double MIN_GAIN = 1;

    public record Swap(String first, UnitType fromFirst, String second, UnitType fromSecond, double gain) {}

    public static Optional<Swap> best(Game game, Player seat) {
        DefenseOutlook outlook = new DefenseOutlook(game, seat);
        List<Tile> fleets = game.getTileMap().values().stream()
                .filter(tile -> BoardView.nonFighterShips(BoardView.space(tile), seat) > 0)
                .filter(tile -> carriesNobody(seat, tile))
                .sorted(Comparator.comparing(Tile::getPosition))
                .toList();
        return fleets.stream()
                .flatMap(first -> fleets.stream()
                        .filter(second -> first.getPosition().compareTo(second.getPosition()) < 0)
                        .flatMap(second -> swaps(outlook, seat, first, second)))
                .max(Comparator.comparingDouble(Swap::gain))
                .filter(swap -> swap.gain() >= MIN_GAIN);
    }

    private static Stream<Swap> swaps(DefenseOutlook outlook, Player seat, Tile first, Tile second) {
        return shipTypes(seat, first).stream()
                .flatMap(leaving -> shipTypes(seat, second).stream()
                        .filter(returning -> returning != leaving)
                        .map(returning -> new Swap(
                                first.getPosition(),
                                leaving,
                                second.getPosition(),
                                returning,
                                saved(outlook, seat, first, leaving, returning)
                                        + saved(outlook, seat, second, returning, leaving))));
    }

    private static double saved(DefenseOutlook outlook, Player seat, Tile tile, UnitType leaving, UnitType arriving) {
        Defenders now = Defenders.of(seat, tile);
        Defenders after = now.minus(List.of(one(tile, leaving))).arriving(List.of(one(tile, arriving)));
        return outlook.cost(tile, now) - outlook.cost(tile, after);
    }

    private static List<UnitType> shipTypes(Player seat, Tile tile) {
        return BoardView.ships(BoardView.space(tile), seat).keySet().stream()
                .filter(type -> type != UnitType.Fighter)
                .toList();
    }

    private static boolean carriesNobody(Player seat, Tile tile) {
        return BoardView.groundForces(BoardView.space(tile), seat) == 0
                && BoardView.count(BoardView.space(tile), seat, UnitType.Fighter) <= BoardView.dockCapacity(seat, tile);
    }

    private static UnitMove one(Tile tile, UnitType type) {
        return new UnitMove(tile.getPosition(), BoardView.SPACE, type, 1);
    }
}
