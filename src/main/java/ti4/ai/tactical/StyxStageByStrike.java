package ti4.ai.tactical;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.FleetLimit;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.eval.FracturePrize;
import ti4.ai.eval.Journey;
import ti4.ai.eval.MoveBudget;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class StyxStageByStrike {

    static final double SPACE_GATE = ReadyStyxStrike.MIN_SPACE_WIN;
    static final int MAX_EXTRA_FLEET_TOKENS = 2;

    record Odds(double spaceWin, double groundWin) {}

    public static boolean enabled(Player seat) {
        return AiExperiments.enabled(seat, Experiment.STYX_STAGE_BY_STRIKE);
    }

    static double cap(double prize, double spaceWinAfterGrowth, double groundWin) {
        return Math.max(0, prize) * Math.min(1, Math.max(0, spaceWinAfterGrowth) / SPACE_GATE) * groundWin;
    }

    static double reinforcement(double prize, Odds before, Odds after) {
        return Math.max(0, prize) * (after.spaceWin() - before.spaceWin()) * after.groundWin();
    }

    static double groundWin(StrikeEstimate estimate, int ground, double laterLanding) {
        if (ground <= 0) return laterLanding;
        double now = estimate.groundWins().values().stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0);
        return Math.max(now, laterLanding);
    }

    static boolean besideStyx(Tile tile, Tile styx) {
        return tile != styx && tile.isFracture() && tile.getPlanetUnitHolders().isEmpty();
    }

    public static int fleetTokensWanted(Game game, Player seat) {
        int limit = fleetLimitWanted(game, seat);
        return limit <= 0 ? 0 : Math.max(0, limit - FleetLimit.ships(seat));
    }

    public static int fleetLimitWanted(Game game, Player seat) {
        if (!enabled(seat) || !FractureCampaign.takesStyx(seat) || FleetLimit.heroLiftsLimit(seat)) return 0;
        Optional<Tile> styx = untakenStyx(game, seat);
        if (styx.isEmpty()) return 0;
        Player opponent = TacticalPlanner.singleOpponent(game, seat, styx.get());
        if (opponent == null || !opponent.isNeutral()) return 0;
        int wanted = 0;
        for (Tile stack : game.getTileMap().values()) {
            if (!besideStyx(stack, styx.get())) continue;
            wanted = Math.max(wanted, limitNeededAt(game, seat, styx.get(), opponent, stack));
        }
        return wanted;
    }

    private static int limitNeededAt(Game game, Player seat, Tile styx, Player opponent, Tile stack) {
        UnitHolder space = BoardView.space(stack);
        Map<UnitType, Integer> ships = BoardView.ships(space, seat);
        int stationed = BoardView.nonFighterShips(space, seat);
        if (stationed <= 0) return 0;
        if (reaches(game, seat, styx, opponent, stack, ships, 0)) return 0;
        int room = Math.max(0, FleetLimit.ships(seat) - stationed);
        if (reaches(game, seat, styx, opponent, stack, ships, room)) {
            for (int slots = room - 1; slots >= room - MAX_EXTRA_FLEET_TOKENS; slots--) {
                if (slots <= 0 || !reaches(game, seat, styx, opponent, stack, ships, slots)) {
                    return stationed + slots + 1;
                }
            }
            return 0;
        }
        for (int slots = room + 1; slots <= room + MAX_EXTRA_FLEET_TOKENS; slots++) {
            if (reaches(game, seat, styx, opponent, stack, ships, slots)) return stationed + slots;
        }
        return 0;
    }

    private static boolean reaches(
            Game game, Player seat, Tile styx, Player opponent, Tile stack, Map<UnitType, Integer> ships, int slots) {
        return spaceWin(game, seat, styx, opponent, stack, grown(game, seat, styx, stack, ships, slots)) >= SPACE_GATE;
    }

    private static Map<UnitType, Integer> grown(
            Game game, Player seat, Tile styx, Tile stack, Map<UnitType, Integer> ships, int slots) {
        Map<UnitType, Integer> grown = new EnumMap<>(UnitType.class);
        grown.putAll(ships);
        if (slots <= 0) return grown;
        MoveBudget.shipsWithin(
                        game,
                        seat,
                        stack,
                        Journey.nextRound(),
                        origin -> origin != stack
                                && origin != styx
                                && BoardView.nonFighterShips(BoardView.space(origin), seat) > 0,
                        type -> TacticalPlanner.cost(seat, type),
                        slots)
                .values()
                .forEach(found -> found.forEach((type, count) -> {
                    if (type != UnitType.Fighter) grown.merge(type, count, Integer::sum);
                }));
        return grown;
    }

    private static double spaceWin(
            Game game, Player seat, Tile styx, Player opponent, Tile stack, Map<UnitType, Integer> ships) {
        Map<UnitType, Integer> cargo = new EnumMap<>(UnitType.class);
        UnitHolder space = BoardView.space(stack);
        for (UnitType type : BoardView.GROUND_FORCES) {
            int count = BoardView.count(space, seat, type);
            if (count > 0) cargo.put(type, count);
        }
        Strike strike = new Strike(
                styx,
                opponent,
                List.of(stack),
                List.of(),
                ships,
                Map.of(),
                cargo,
                Map.of(),
                Map.of(),
                PlanetTake.RULES,
                Map.of());
        return StrikeEvaluator.estimate(game, seat, strike).spaceWin();
    }

    private static Optional<Tile> untakenStyx(Game game, Player seat) {
        return FracturePrize.tiles(game).stream()
                .filter(tile -> tile.getPlanetUnitHolders().stream()
                        .anyMatch(planet -> FracturePrize.isStyx(planet)
                                && !seat.getPlanets().contains(planet.getName())))
                .findFirst();
    }
}
