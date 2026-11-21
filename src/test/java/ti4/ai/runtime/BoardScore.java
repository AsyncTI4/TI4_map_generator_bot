package ti4.ai.runtime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.ValueScale;
import ti4.ai.strategy.CardValueScale;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;

// How good a seat's board is at the end of a status-horizon playout, ranked in the order the user set: points scored
// first, then the seat's economy, then how poor the other seats' boards are (the best rival's points, then the best
// rival's economy).
//
// Economy is in trade goods on the AI's value scale: a command token (tactic, fleet or strategy pool) is worth a held
// token (CardValueScale.HELD_TOKEN, 2.4), a trade good 1, a unit on the board its cost in resources at
// ValueScale.RESOURCE (half for a damaged unit; a PDS 2 and a space dock 4 resources, since structures have no cost),
// a technology what the Technology secondary charges (4 resources and a strategy token, LRR 91.3), and a controlled
// planet the better of its resources and influence, since a planet is spent one way each round. Planets are not in
// the list the user gave; they are counted so that a tactical action that takes planets is not ranked below keeping
// its token.
record BoardScore(double points, double economy, double rivalPoints, double rivalEconomy) {

    static final double TECHNOLOGY = 4 * ValueScale.RESOURCE + CardValueScale.HELD_TOKEN;
    static final double PDS_RESOURCES = 2;
    static final double SPACE_DOCK_RESOURCES = 4;
    private static final double DAMAGED_SHARE = 0.5;

    // Differences smaller than these count as ties, so the next key decides. Means over a few hidden worlds move in
    // steps of 1/K points, so a tie band keeps one lucky world from outranking a better economy.
    record Tolerance(double points, double economy) {
        static final Tolerance DEFAULT = new Tolerance(
                Double.parseDouble(System.getProperty("ai.selfplay.horizon.tie.points", "0.25")),
                Double.parseDouble(System.getProperty("ai.selfplay.horizon.tie.economy", "1.0")));
    }

    // One seat's board at the end of one playout: points gained since the branch, the economy at the end, and the
    // same for the best-placed rival (most points gained; most economy).
    static BoardScore of(Game end, String faction, Map<String, Integer> gains) {
        Player seat = end.getPlayerFromColorOrFaction(faction);
        List<Player> rivals = end.getRealPlayers().stream()
                .filter(player -> !player.getFaction().equals(faction))
                .toList();
        double rivalPoints = rivals.stream()
                .mapToInt(rival -> gains.getOrDefault(rival.getFaction(), 0))
                .max()
                .orElse(0);
        double rivalEconomy =
                rivals.stream().mapToDouble(rival -> economy(end, rival)).max().orElse(0);
        return new BoardScore(gains.getOrDefault(faction, 0), economy(end, seat), rivalPoints, rivalEconomy);
    }

    static double economy(Game game, Player player) {
        int tokens = player.getTacticalCC() + player.getFleetCC() + player.getStrategicCC();
        return tokens * CardValueScale.HELD_TOKEN
                + player.getTg() * ValueScale.TRADE_GOOD
                + unitValue(game, player)
                + player.getTechs().size() * TECHNOLOGY
                + planetValue(game, player);
    }

    private static double planetValue(Game game, Player player) {
        double value = 0;
        for (String name : player.getPlanets()) {
            ti4.game.Planet planet = game.getUnitHolderFromPlanet(name);
            if (planet == null) continue;
            value +=
                    Math.max(planet.getResources() * ValueScale.RESOURCE, planet.getInfluence() * ValueScale.INFLUENCE);
        }
        return value;
    }

    private static double unitValue(Game game, Player player) {
        double resources = 0;
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder holder : tile.getUnitHolders().values()) {
                for (UnitType type : UnitType.values()) {
                    int count = BoardView.count(holder, player, type);
                    if (count == 0) continue;
                    int damaged = BoardView.damaged(holder, player, type);
                    resources += (count - damaged * (1 - DAMAGED_SHARE)) * cost(player, type);
                }
            }
        }
        return resources * ValueScale.RESOURCE;
    }

    private static double cost(Player player, UnitType type) {
        if (type == UnitType.Pds) return PDS_RESOURCES;
        if (type == UnitType.Spacedock) return SPACE_DOCK_RESOURCES;
        return BoardView.model(player, type)
                .map(model -> (double) model.getCost())
                .orElse(0.0);
    }

    // The mean board over several playouts of one option.
    static BoardScore mean(List<BoardScore> scores) {
        return new BoardScore(
                scores.stream().mapToDouble(BoardScore::points).average().orElse(0),
                scores.stream().mapToDouble(BoardScore::economy).average().orElse(0),
                scores.stream().mapToDouble(BoardScore::rivalPoints).average().orElse(0),
                scores.stream().mapToDouble(BoardScore::rivalEconomy).average().orElse(0));
    }

    // Options best first. The best is found key by key: keep the options within the tie band of the most own points,
    // then of those the ones within the band of the most own economy, then of the fewest best-rival points, then the
    // one
    // with the least rival economy. The rest are ranked the same way after it. (A comparator with tie bands would not
    // be transitive, so this picks instead of sorting.)
    static <T> List<T> rank(List<T> options, Function<T, BoardScore> score, Tolerance tolerance) {
        List<T> left = new ArrayList<>(options);
        List<T> ranked = new ArrayList<>();
        while (!left.isEmpty()) {
            T best = best(left, score, tolerance);
            ranked.add(best);
            left.remove(best);
        }
        return ranked;
    }

    private static <T> T best(List<T> options, Function<T, BoardScore> score, Tolerance tolerance) {
        List<T> near = within(options, option -> score.apply(option).points, tolerance.points());
        near = within(near, option -> score.apply(option).economy, tolerance.economy());
        near = within(near, option -> -score.apply(option).rivalPoints, tolerance.points());
        return near.stream()
                .min(Comparator.comparingDouble(option -> score.apply(option).rivalEconomy))
                .orElseThrow();
    }

    private static <T> List<T> within(List<T> options, java.util.function.ToDoubleFunction<T> key, double tie) {
        double top = options.stream().mapToDouble(key).max().orElse(0);
        return options.stream()
                .filter(option -> key.applyAsDouble(option) >= top - tie)
                .toList();
    }

    @Override
    public String toString() {
        return String.format(
                "points %+.2f, economy %.1f, rivals %+.2f points / %.1f economy",
                points, economy, rivalPoints, rivalEconomy);
    }
}
