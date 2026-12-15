package ti4.service.transaction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.TransactionHelper;

@UtilityClass
public class BrokerRoutes {

    static final int MAX_ROUTES = 20;
    private static final String ROUTE_SEPARATOR = " → ";

    public static List<List<Player>> find(Game game, Player sender, Player receiver) {
        return find(
                game.getRealPlayers(),
                sender,
                receiver,
                (first, second) -> TransactionHelper.canTheseTwoTransact(game, first, second));
    }

    public static List<List<Player>> shortest(Game game, Player sender, Player receiver) {
        List<List<Player>> routes = find(game, sender, receiver);
        if (routes.isEmpty()) return routes;
        int fewestBrokers = routes.getFirst().size();
        return routes.stream().filter(route -> route.size() == fewestBrokers).toList();
    }

    static List<List<Player>> find(
            List<Player> players, Player sender, Player receiver, BiPredicate<Player, Player> canTransact) {
        BiPredicate<Player, Player> linked = remembered(canTransact);
        List<Player> candidates = players.stream()
                .filter(player -> player != sender && player != receiver)
                .toList();
        int fewestBrokers = fewestBrokers(candidates, sender, receiver, linked);
        List<List<Player>> routes = new ArrayList<>();
        if (fewestBrokers == 0) return routes;
        for (int brokers = fewestBrokers; brokers <= fewestBrokers + 1; brokers++) {
            extend(new ArrayList<>(List.of(sender)), brokers + 1, receiver, candidates, linked, routes);
        }
        return routes;
    }

    public static String describe(List<Player> route) {
        return route.stream()
                .map(broker -> broker.getRepresentation(false, false))
                .collect(Collectors.joining(ROUTE_SEPARATOR));
    }

    public static String describeRoutes(List<List<Player>> routes) {
        return routes.stream().map(BrokerRoutes::describe).collect(Collectors.joining("; "));
    }

    static String label(List<Player> route) {
        return route.stream()
                .map(broker -> broker.getFactionModel().getShortName())
                .collect(Collectors.joining(ROUTE_SEPARATOR));
    }

    private static int fewestBrokers(
            List<Player> candidates, Player sender, Player receiver, BiPredicate<Player, Player> linked) {
        List<Player> reached = new ArrayList<>(List.of(sender));
        List<Player> frontier = List.of(sender);
        for (int brokers = 1; !frontier.isEmpty(); brokers++) {
            List<Player> next = reachableFrom(frontier, candidates, reached, linked);
            if (next.stream().anyMatch(broker -> linked.test(broker, receiver))) return brokers;
            reached.addAll(next);
            frontier = next;
        }
        return 0;
    }

    private static List<Player> reachableFrom(
            List<Player> frontier, List<Player> candidates, List<Player> reached, BiPredicate<Player, Player> linked) {
        return candidates.stream()
                .filter(candidate -> !reached.contains(candidate))
                .filter(candidate -> frontier.stream().anyMatch(known -> linked.test(known, candidate)))
                .toList();
    }

    private static void extend(
            List<Player> path,
            int pathSize,
            Player receiver,
            List<Player> candidates,
            BiPredicate<Player, Player> linked,
            List<List<Player>> routes) {
        if (routes.size() >= MAX_ROUTES) return;
        if (path.size() == pathSize) {
            if (linked.test(path.getLast(), receiver)) {
                routes.add(List.copyOf(path.subList(1, path.size())));
            }
            return;
        }
        for (Player candidate : candidates) {
            if (path.contains(candidate) || !linked.test(path.getLast(), candidate)) continue;
            if (skipsAhead(path, candidate, linked)) continue;
            if (path.size() + 1 < pathSize && linked.test(candidate, receiver)) continue;
            path.add(candidate);
            extend(path, pathSize, receiver, candidates, linked, routes);
            path.removeLast();
        }
    }

    private static boolean skipsAhead(List<Player> path, Player candidate, BiPredicate<Player, Player> linked) {
        return path.subList(0, path.size() - 1).stream().anyMatch(earlier -> linked.test(earlier, candidate));
    }

    private static BiPredicate<Player, Player> remembered(BiPredicate<Player, Player> canTransact) {
        Map<String, Boolean> known = new HashMap<>();
        return (first, second) -> {
            String pair = first.getFaction().compareTo(second.getFaction()) < 0
                    ? first.getFaction() + "|" + second.getFaction()
                    : second.getFaction() + "|" + first.getFaction();
            return known.computeIfAbsent(pair, _ -> canTransact.test(first, second));
        };
    }
}
