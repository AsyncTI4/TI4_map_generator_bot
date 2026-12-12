package ti4.ai.eval;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class RiftRisk {

    public static final double SURVIVAL = 0.7;

    public static double worth(int rolls) {
        return rolls == 0 ? 1 : 2 * SURVIVAL - 1;
    }

    public static double allArrive(int rollingShips) {
        return Math.pow(SURVIVAL, rollingShips);
    }

    public static double expectedLoss(
            Game game, Player seat, Tile target, List<Departure> moves, ToDoubleFunction<UnitType> cost) {
        return expectedLoss(seat, target, moves, MoveBudget.riftExits(game, seat, target, moves), cost);
    }

    public static double expectedLoss(
            Player seat, Tile target, List<Departure> moves, List<Departure> exits, ToDoubleFunction<UnitType> cost) {
        if (exits.isEmpty()) return 0;
        double lost = 0;
        Map<String, Map<UnitType, Integer>> rolling = new LinkedHashMap<>();
        for (Departure exit : exits) {
            lost += exit.count() * (1 - SURVIVAL) * cost.applyAsDouble(exit.type());
            rolling.computeIfAbsent(exit.origin(), ignored -> new EnumMap<>(UnitType.class))
                    .merge(exit.type(), exit.count(), Integer::sum);
        }
        for (Map.Entry<String, Map<UnitType, Integer>> origin : rolling.entrySet()) {
            lost += (1 - SURVIVAL) * cargoAtRisk(seat, target, origin.getKey(), origin.getValue(), moves, cost);
        }
        return lost;
    }

    public static double arrivingShare(double loss, List<Departure> moves, ToDoubleFunction<UnitType> cost) {
        double fleet = costOf(moves, cost);
        return fleet <= 0 ? 1 : Math.clamp(1 - loss / fleet, 0, 1);
    }

    public static double parkingLoss(
            Game game, Player seat, Tile destination, List<Departure> arriving, ToDoubleFunction<UnitType> cost) {
        if (!AnomalyRules.rollsLeaving(game, seat, destination)) return 0;
        List<Departure> parked = arriving.stream()
                .filter(move -> !move.origin().equals(destination.getPosition()))
                .toList();
        return (1 - SURVIVAL) * costOf(parked, cost);
    }

    public record Survivors(Map<UnitType, Integer> ships, Map<UnitType, Integer> ground, double share) {

        public Survivors(Map<UnitType, Integer> ships, Map<UnitType, Integer> ground) {
            this(ships, ground, 1);
        }
    }

    public static Survivors expectedSurvivors(
            Player seat, Map<UnitType, Integer> ships, Map<UnitType, Integer> ground, ToDoubleFunction<UnitType> cost) {
        boolean fightersFly = FighterWings.flies(seat);
        Map<UnitType, Integer> rolling = new EnumMap<>(UnitType.class);
        ships.forEach((type, count) -> {
            if (count > 0 && (BoardView.MOVING_SHIPS.contains(type) || fightersFly && type == UnitType.Fighter)) {
                rolling.put(type, count);
            }
        });
        Map<UnitType, Integer> lost = expectedLosses(rolling, cost);
        double share = lost.isEmpty() && !rolling.isEmpty() ? SURVIVAL : 1;
        Map<UnitType, Integer> survivors = minus(ships, lost);
        int carriedFighters = fightersFly ? 0 : ships.getOrDefault(UnitType.Fighter, 0);
        int cargo = carriedFighters
                + ground.values().stream().mapToInt(Integer::intValue).sum();
        int stranded = Math.max(0, cargo - capacityOf(seat, survivors)) - Math.max(0, cargo - capacityOf(seat, ships));
        Map<UnitType, Integer> keptGround = new EnumMap<>(UnitType.class);
        keptGround.putAll(ground);
        List<UnitType> dearestFirst = new ArrayList<>(BoardView.GROUND_FORCES);
        if (!fightersFly) dearestFirst.add(UnitType.Fighter);
        dearestFirst.sort(Comparator.comparingDouble(cost::applyAsDouble).reversed());
        for (UnitType type : dearestFirst) {
            Map<UnitType, Integer> holder = type == UnitType.Fighter ? survivors : keptGround;
            int cut = Math.min(stranded, holder.getOrDefault(type, 0));
            if (cut <= 0) continue;
            holder.merge(type, -cut, Integer::sum);
            stranded -= cut;
        }
        survivors.values().removeIf(count -> count <= 0);
        keptGround.values().removeIf(count -> count <= 0);
        return new Survivors(survivors, keptGround, share);
    }

    private static Map<UnitType, Integer> expectedLosses(
            Map<UnitType, Integer> rolling, ToDoubleFunction<UnitType> cost) {
        int total = rolling.values().stream().mapToInt(Integer::intValue).sum();
        int toRemove = (int) Math.round((1 - SURVIVAL) * total);
        Map<UnitType, Integer> lost = new EnumMap<>(UnitType.class);
        for (int each = 0; each < toRemove; each++) {
            UnitType next = rolling.keySet().stream()
                    .filter(type -> lost.getOrDefault(type, 0) < rolling.get(type))
                    .max(Comparator.comparingDouble(
                                    (UnitType type) -> (1 - SURVIVAL) * rolling.get(type) - lost.getOrDefault(type, 0))
                            .thenComparingDouble(cost::applyAsDouble))
                    .orElseThrow();
            lost.merge(next, 1, Integer::sum);
        }
        return lost;
    }

    private static Map<UnitType, Integer> minus(Map<UnitType, Integer> ships, Map<UnitType, Integer> lost) {
        Map<UnitType, Integer> left = new EnumMap<>(UnitType.class);
        ships.forEach((type, count) -> left.put(type, count - lost.getOrDefault(type, 0)));
        return left;
    }

    private static int capacityOf(Player seat, Map<UnitType, Integer> ships) {
        return ships.entrySet().stream()
                .filter(entry -> entry.getKey() != UnitType.Fighter)
                .mapToInt(entry -> Math.max(0, entry.getValue()) * BoardView.capacity(seat, entry.getKey()))
                .sum();
    }

    private static double costOf(List<Departure> moves, ToDoubleFunction<UnitType> cost) {
        return moves.stream()
                .mapToDouble(move -> move.count() * cost.applyAsDouble(move.type()))
                .sum();
    }

    public static int rollingShips(Game game, Player seat, Tile target, List<Departure> moves) {
        return count(MoveBudget.riftExits(game, seat, target, moves));
    }

    public static int count(List<Departure> exits) {
        return exits.stream().mapToInt(Departure::count).sum();
    }

    private static double cargoAtRisk(
            Player seat,
            Tile target,
            String origin,
            Map<UnitType, Integer> rolling,
            List<Departure> moves,
            ToDoubleFunction<UnitType> cost) {
        if (origin.equals(target.getPosition())) return 0;
        int calmCapacity = 0;
        List<Double> cargo = new ArrayList<>();
        List<Departure> fromOrigin = moves.stream()
                .filter(move -> move.origin().equals(origin) && move.count() > 0)
                .toList();
        int fighters = 0;
        for (Departure move : fromOrigin) {
            if (BoardView.MOVING_SHIPS.contains(move.type())) {
                int calm = Math.max(0, move.count() - rolling.getOrDefault(move.type(), 0));
                calmCapacity += calm * BoardView.capacity(seat, move.type());
            } else if (move.type() == UnitType.Fighter) {
                fighters += move.count();
            } else if (BoardView.GROUND_FORCES.contains(move.type())) {
                for (int each = 0; each < move.count(); each++) cargo.add(cost.applyAsDouble(move.type()));
            }
        }
        int carriedFighters =
                FighterWings.flies(seat) ? MoveBudget.wing(seat, fromOrigin).carried() : fighters;
        for (int each = 0; each < carriedFighters; each++) cargo.add(cost.applyAsDouble(UnitType.Fighter));
        cargo.sort(Comparator.reverseOrder());
        double atRisk = 0;
        for (int index = calmCapacity; index < cargo.size(); index++) atRisk += cargo.get(index);
        return atRisk;
    }
}
