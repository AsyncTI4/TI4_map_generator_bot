package ti4.ai.tactical;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import ti4.ai.AiExperiments;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.eval.FracturePrize;
import ti4.ai.eval.MoveBudget;
import ti4.ai.eval.MoveEnablers;
import ti4.ai.eval.MovementGraph;
import ti4.ai.eval.ShipPassage;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitType;

public final class StyxBreach {

    static final int FIRST_FIGHT = 1;
    static final int SECOND_FIGHT = 2;
    private static final double BEATEN_WALL_WIN = 0.7;
    private static final int WALL_FIGHT_SYSTEMS = 1;
    private static final Set<UnitType> WEAK_BLOCKERS =
            EnumSet.of(UnitType.Destroyer, UnitType.Cruiser, UnitType.Carrier);

    private StyxBreach() {}

    public static Optional<Tile> styx(Game game) {
        return FracturePrize.tiles(game).stream()
                .filter(TacticalPlanner::isStyxSystem)
                .findFirst();
    }

    public static boolean cutsRoute(Game game, Player seat, Tile blocked) {
        Optional<Tile> styx = styx(game);
        if (styx.isEmpty()) return false;
        if (blocked == styx.get()) return true;
        if (ShipPassage.passesEveryShip(game, seat)) return false;
        String goal = styx.get().getPosition();
        boolean reachedBefore = false;
        for (Tile start : starts(game, seat)) {
            Map<String, Integer> plain = reach(game, seat, start, Set.of());
            boolean passing = passesToStyx(game, seat, start, styx.get());
            if (!plain.containsKey(goal) && !passing) continue;
            reachedBefore = true;
            if (passing && passesToStyx(game, seat, start, styx.get(), blocked)) return false;
            if (!plain.containsKey(goal)) continue;
            if (start == blocked || !plain.containsKey(blocked.getPosition())) return false;
            if (reach(game, seat, start, Set.of(blocked.getPosition())).containsKey(goal)) return false;
        }
        return reachedBefore || isBreach(new TacticalPlanner.Context(game, seat), blocked);
    }

    public static String describe(Game game, Player seat) {
        TacticalPlanner.Context context = new TacticalPlanner.Context(game, seat);
        if (!active(context)) return "off";
        Optional<Tile> styx = styx(game);
        if (styx.isEmpty()) return "none";
        boolean open = starts(game, seat).stream()
                .anyMatch(start -> context.laterReach(start, TacticalPlanner.STYX_MARCH_HORIZON)
                                .containsKey(styx.get().getPosition())
                        || passesToStyx(game, seat, start, styx.get()));
        Map<String, Integer> breaches = context.breaches();
        if (breaches.isEmpty()) return open ? "open" : "walled";
        List<String> listed = new ArrayList<>();
        breaches.forEach((position, level) -> listed.add(position + ":" + level));
        return (open ? "open+" : "") + String.join(",", listed);
    }

    static boolean active(TacticalPlanner.Context context) {
        return (fightsThrough(context.seat) || breaksWeakWalls(context.seat))
                && FractureCampaign.takesStyx(context.seat)
                && FractureCampaign.styxToTake(context.game, context.seat);
    }

    private static boolean fightsThrough(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.STYX_FIGHT_THROUGH);
    }

    private static boolean breaksWeakWalls(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.STYX_WEAK_WALL);
    }

    static boolean plansWallBreaks(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.STYX_WALL_BREAK_PLAN);
    }

    static boolean isBreach(TacticalPlanner.Context context, Tile tile) {
        return context.breaches().containsKey(tile.getPosition());
    }

    static Map<String, Integer> find(TacticalPlanner.Context context) {
        Map<String, Integer> found = walled(context);
        if (found.isEmpty() || fightsThrough(context.seat)) return found;
        Map<String, Integer> weak = new LinkedHashMap<>();
        found.forEach((position, level) -> {
            if (level == FIRST_FIGHT && isWeakWall(context, context.game.getTileByPosition(position))) {
                weak.put(position, level);
            }
        });
        return weak;
    }

    static List<Tile> weakWalls(TacticalPlanner.Context context) {
        if (!breaksWeakWalls(context.seat)) return List.of();
        List<Tile> weak = new ArrayList<>();
        context.breaches().forEach((position, level) -> {
            Tile wall = context.game.getTileByPosition(position);
            if (level == FIRST_FIGHT && isWeakWall(context, wall)) weak.add(wall);
        });
        return weak;
    }

    private static boolean isWeakWall(TacticalPlanner.Context context, @Nullable Tile wall) {
        if (wall == null) return false;
        Player holder = TacticalPlanner.singleOpponent(context.game, context.seat, wall);
        if (holder == null) return false;
        Map<UnitType, Integer> ships = BoardView.ships(BoardView.space(wall), holder);
        int count = ships.values().stream().mapToInt(Integer::intValue).sum();
        boolean lone = count == 1
                && ships.entrySet().stream()
                        .anyMatch(entry -> entry.getValue() > 0 && WEAK_BLOCKERS.contains(entry.getKey()));
        boolean noPds = wall.getPlanetUnitHolders().stream()
                .noneMatch(planet -> BoardView.count(planet, holder, UnitType.Pds) > 0);
        return noPds && (lone || plansWallBreaks(context.seat) && beatenByAStack(context, wall));
    }

    private static boolean beatenByAStack(TacticalPlanner.Context context, Tile wall) {
        for (Tile start : starts(context.game, context.seat)) {
            if (start == wall || !BoardView.hasOwnShips(context.seat, start)) continue;
            if (!context.laterReach(start, TacticalPlanner.STYX_MARCH_HORIZON).containsKey(wall.getPosition()))
                continue;
            if (wallOdds(context, wall, start, List.of()) >= BEATEN_WALL_WIN) return true;
        }
        return false;
    }

    static int systemsPastWeakWall(TacticalPlanner.Context context, Tile from, Tile styx) {
        int best = Integer.MAX_VALUE;
        for (Tile wall : weakWalls(context)) {
            if (wall == from) continue;
            Integer systems = context.clearedReach(from, wall).get(styx.getPosition());
            if (systems != null) best = Math.min(best, systems + WALL_FIGHT_SYSTEMS);
        }
        return best;
    }

    static double pastWeakWall(
            TacticalPlanner.Context context, Tile from, Tile styx, List<UnitMove> ships, boolean movesNow) {
        double best = 0;
        for (Tile wall : weakWalls(context)) {
            if (wall == from) continue;
            Integer systems = context.clearedReach(from, wall).get(styx.getPosition());
            if (systems == null) continue;
            double odds = wallOdds(context, wall, from, ships);
            if (odds <= 0) continue;
            double share = TacticalPlanner.reachedStyxShare(context, from, styx, ships, movesNow, systems);
            best = Math.max(best, odds * TacticalPlanner.FRACTURE_STEP_SHARE * share);
        }
        return best;
    }

    static double weakWallCost(TacticalPlanner.Context context, Tile wall) {
        Player holder = TacticalPlanner.singleOpponent(context.game, context.seat, wall);
        if (holder == null) return 0;
        return BoardView.ships(BoardView.space(wall), holder).entrySet().stream()
                .mapToDouble(entry -> entry.getValue() * TacticalPlanner.cost(holder, entry.getKey()))
                .sum();
    }

    private static double wallOdds(TacticalPlanner.Context context, Tile wall, Tile from, List<UnitMove> ships) {
        Player holder = TacticalPlanner.singleOpponent(context.game, context.seat, wall);
        if (holder == null) return 0;
        List<UnitMove> group = new ArrayList<>();
        ships.stream()
                .filter(move -> !BoardView.GROUND_FORCES.contains(move.type()))
                .forEach(move ->
                        group.add(new UnitMove(from.getPosition(), BoardView.SPACE, move.type(), move.count())));
        if (group.isEmpty()) {
            BoardView.ships(BoardView.space(from), context.seat).forEach((type, count) -> {
                if (count > 0) group.add(new UnitMove(from.getPosition(), BoardView.SPACE, type, count));
            });
        }
        if (group.isEmpty()) return 0;
        String key = wall.getPosition() + "#" + group;
        return context.weakWallOdds.computeIfAbsent(key, ignored -> {
            Strike strike = Strike.of(
                    context.seat, wall, holder, List.of(), group, TacticalPlanner.rules(context, wall, holder, false));
            return StrikeEvaluator.estimate(context.game, context.seat, strike).spaceWin();
        });
    }

    private static Map<String, Integer> walled(TacticalPlanner.Context context) {
        Optional<Tile> styx = styx(context.game);
        if (styx.isEmpty() || !active(context)) return Map.of();
        String goal = styx.get().getPosition();
        Set<String> reached = new LinkedHashSet<>();
        for (Tile start : starts(context.game, context.seat)) {
            Map<String, Integer> reach = context.laterReach(start, TacticalPlanner.STYX_MARCH_HORIZON);
            if (!reach.containsKey(goal) && !passesToStyx(context.game, context.seat, start, styx.get())) {
                reached.addAll(reach.keySet());
            }
        }
        List<Tile> nearWalls = walls(context, reached);
        Set<String> behind = new LinkedHashSet<>(reached);
        nearWalls.forEach(wall -> behind.addAll(onward(context, wall).keySet()));
        Map<String, Integer> found = new LinkedHashMap<>();
        for (Tile wall : walls(context, behind)) {
            if (onward(context, wall).containsKey(goal)) found.put(wall.getPosition(), FIRST_FIGHT);
        }
        for (Tile wall : nearWalls) {
            if (found.containsKey(wall.getPosition())) continue;
            boolean nextToFirst = onward(context, wall).keySet().stream()
                    .anyMatch(position -> !reached.contains(position)
                            && Integer.valueOf(FIRST_FIGHT).equals(found.get(position)));
            if (nextToFirst) found.put(wall.getPosition(), SECOND_FIGHT);
        }
        return found;
    }

    // TODO: no tactic-token scarcity charge: progress assumes the onward step comes in a later round, and only
    // futureScore's noLaterAction gate covers a seat without a follow-up activation in the likely last round.
    static double value(
            TacticalPlanner.Context context,
            Tile target,
            Collection<Tile> origins,
            StrikeEstimate estimate,
            List<UnitMove> cargo,
            List<UnitMove> departed) {
        if (estimate.spaceWin() <= 0 || !isBreach(context, target)) return 0;
        Optional<Tile> styx = styx(context.game);
        if (styx.isEmpty()) return 0;
        boolean anyOpen = origins.stream()
                .anyMatch(origin -> TacticalPlanner.systemsTo(context, origin, styx.get()) != Integer.MAX_VALUE
                        || passesToStyx(context.game, context.seat, origin, styx.get()));
        if (anyOpen) return 0;
        Map<UnitType, Integer> walled = walledSurvivors(context, origins, styx.get(), estimate.survivors());
        if (walled.isEmpty()) return 0;
        return estimate.spaceWin() * progress(context, target, walled, cargo, departed);
    }

    static boolean reachesStyxUnbroken(TacticalPlanner.Context context, Tile origin, Tile styx) {
        return context.laterReach(origin, TacticalPlanner.STYX_MARCH_HORIZON).containsKey(styx.getPosition())
                || passesToStyx(context.game, context.seat, origin, styx);
    }

    static Set<String> cleared(TacticalPlanner.Context context, Tile staging) {
        return isBreach(context, staging) ? Set.of(staging.getPosition()) : Set.of();
    }

    static double stagePrize(TacticalPlanner.Context context, Tile tile) {
        if (!isBreach(context, tile)) return 0;
        return progress(context, tile, marchFleet(context), List.of(), List.of());
    }

    private static double progress(
            TacticalPlanner.Context context,
            Tile wall,
            Map<UnitType, Integer> survivors,
            List<UnitMove> cargo,
            List<UnitMove> departed) {
        Map<UnitType, Integer> ships = new EnumMap<>(UnitType.class);
        survivors.forEach((type, count) -> {
            if (count > 0) ships.put(type, count);
        });
        Map<UnitType, Integer> ground = new EnumMap<>(UnitType.class);
        cargo.forEach(move -> ground.merge(move.type(), move.count(), Integer::sum));
        String key = wall.getPosition() + "#" + ships + "#" + ground + "#" + departed;
        Double known = context.breachProgress.get(key);
        if (known != null) return known;
        double progress = computeProgress(context, wall, ships, cargo, departed);
        context.breachProgress.put(key, progress);
        return progress;
    }

    private static double computeProgress(
            TacticalPlanner.Context context,
            Tile wall,
            Map<UnitType, Integer> ships,
            List<UnitMove> cargo,
            List<UnitMove> departed) {
        Game game = context.game;
        Optional<Tile> styx = styx(game);
        if (styx.isEmpty()) return 0;
        Player keeper = TacticalPlanner.singleOpponent(game, context.seat, styx.get());
        if (keeper == null) return 0;
        List<UnitMove> group = new ArrayList<>();
        ships.forEach((type, count) -> group.add(new UnitMove(wall.getPosition(), BoardView.SPACE, type, count)));
        double progress = Integer.valueOf(FIRST_FIGHT).equals(context.breaches().get(wall.getPosition()))
                ? Math.max(
                        firstFightProgress(context, wall, styx.get(), keeper, group, cargo, departed),
                        marchProgress(context, wall, styx.get(), keeper, ships, departed))
                : secondFightProgress(context, wall, group, cargo, departed);
        return Math.min(
                progress * mayMoveOn(game, context.seat, wall),
                TacticalPlanner.stagePrize(context, styx.get(), keeper));
    }

    private static double marchProgress(
            TacticalPlanner.Context context,
            Tile wall,
            Tile styx,
            Player keeper,
            Map<UnitType, Integer> survivors,
            List<UnitMove> departed) {
        double share = TacticalPlanner.marchShare(context, styx, wall, survivors, departed);
        if (share <= 0) return 0;
        List<UnitMove> fleet = new ArrayList<>();
        marchFleet(context).forEach((type, count) -> {
            if (count > 0) fleet.add(new UnitMove(wall.getPosition(), BoardView.SPACE, type, count));
        });
        return share * firstFightProgress(context, wall, styx, keeper, fleet, List.of(), List.of());
    }

    private static Map<UnitType, Integer> marchFleet(TacticalPlanner.Context context) {
        Map<UnitType, Integer> fleet = new EnumMap<>(UnitType.class);
        fleet.put(UnitType.Dreadnought, FractureCampaign.dreadnoughts(context.game, context.seat));
        fleet.put(UnitType.Carrier, FractureCampaign.CARRIERS);
        return fleet;
    }

    private static double mayMoveOn(Game game, Player seat, Tile wall) {
        Player holder = TacticalPlanner.singleOpponent(game, seat, wall);
        return holder == null || holder.isNeutral() ? 1 : TacticalPlanner.FRACTURE_STEP_SHARE;
    }

    private static double firstFightProgress(
            TacticalPlanner.Context context,
            Tile wall,
            Tile styx,
            Player keeper,
            List<UnitMove> group,
            List<UnitMove> cargo,
            List<UnitMove> departed) {
        List<UnitMove> nonFighters =
                group.stream().filter(move -> move.type() != UnitType.Fighter).toList();
        double share = TacticalPlanner.styxShare(context, wall, styx, nonFighters, false);
        if (share <= 0) return 0;
        return share * Math.max(0, TacticalPlanner.futureScore(context, styx, keeper, wall, group, cargo, departed));
    }

    private static double secondFightProgress(
            TacticalPlanner.Context context,
            Tile wall,
            List<UnitMove> group,
            List<UnitMove> cargo,
            List<UnitMove> departed) {
        Map<String, Integer> onward = onward(context, wall);
        double best = 0;
        for (Map.Entry<String, Integer> breach : context.breaches().entrySet()) {
            if (breach.getValue() != FIRST_FIGHT || !onward.containsKey(breach.getKey())) continue;
            Tile next = context.game.getTileByPosition(breach.getKey());
            Player holder = TacticalPlanner.singleOpponent(context.game, context.seat, next);
            if (holder == null) continue;
            Strike strike = Strike.of(
                    context.seat,
                    next,
                    holder,
                    List.of(wall),
                    group,
                    TacticalPlanner.rules(context, next, holder, false));
            StrikeEstimate estimate = StrikeEvaluator.estimate(context.game, context.seat, strike);
            if (estimate.spaceWin() <= 0) continue;
            best = Math.max(best, estimate.spaceWin() * progress(context, next, estimate.survivors(), cargo, departed));
        }
        return TacticalPlanner.FRACTURE_STEP_SHARE * best;
    }

    private static List<Tile> walls(TacticalPlanner.Context context, Set<String> positions) {
        return positions.stream()
                .map(context.game::getTileByPosition)
                .filter(tile -> tile != null && beatable(context, tile))
                .toList();
    }

    private static boolean beatable(TacticalPlanner.Context context, Tile tile) {
        Game game = context.game;
        Player seat = context.seat;
        return !TacticalPlanner.isStyxSystem(tile)
                && !tile.isHomeSystem(game)
                && FoWHelper.otherPlayersHaveShipsInSystem(seat, tile, game)
                && TacticalPlanner.singleOpponent(game, seat, tile) != null
                && MovementGraph.canEnter(game, seat, tile);
    }

    private static Map<String, Integer> onward(TacticalPlanner.Context context, Tile wall) {
        return context.laterReach(wall, TacticalPlanner.STYX_MARCH_HORIZON);
    }

    private static Map<UnitType, Integer> walledSurvivors(
            TacticalPlanner.Context context, Collection<Tile> origins, Tile styx, Map<UnitType, Integer> survivors) {
        if (!ShipPassage.on(context.game, context.seat)) return survivors;
        Map<UnitType, Integer> walled = new EnumMap<>(UnitType.class);
        survivors.forEach((type, count) -> {
            if (count <= 0) return;
            boolean passes =
                    origins.stream().anyMatch(origin -> passes(context.game, context.seat, origin, styx, type, null));
            if (!passes) walled.put(type, count);
        });
        return walled.keySet().stream().anyMatch(type -> type != UnitType.Fighter) ? walled : Map.of();
    }

    // TODO: In The Silence Of Space is valued only as a movement card; Myru Vos (firmamentagent) passage for unloaded
    // ships is not valued here, since no AI rule exhausts an agent during movement.
    static boolean passesToStyx(Game game, Player seat, Tile start, Tile styx) {
        return passesToStyx(game, seat, start, styx, null);
    }

    private static boolean passesToStyx(Game game, Player seat, Tile start, Tile styx, @Nullable Tile pirate) {
        if (!ShipPassage.on(game, seat)) return false;
        Set<UnitType> fleet = takeShips(seat, start);
        return !fleet.isEmpty() && fleet.stream().allMatch(type -> passes(game, seat, start, styx, type, pirate));
    }

    private static Set<UnitType> takeShips(Player seat, Tile start) {
        Set<UnitType> fleet = EnumSet.noneOf(UnitType.class);
        BoardView.ships(BoardView.space(start), seat).forEach((type, count) -> {
            if (count > 0 && BoardView.MOVING_SHIPS.contains(type)) fleet.add(type);
        });
        return fleet;
    }

    private static boolean passes(Game game, Player seat, Tile from, Tile styx, UnitType type, @Nullable Tile pirate) {
        MovementGraph.Passage passage = ShipPassage.of(game, seat, type, styx);
        if (passage == MovementGraph.Passage.NONE) return false;
        int budget = ShipPassage.onlyIntoOccupiedSystems(type)
                ? MoveBudget.laterRoundCeiling(game, seat, type, from, 1)
                : TacticalPlanner.STYX_MARCH_HORIZON;
        Set<String> screened = pirate == null
                        || passage == MovementGraph.Passage.THROUGH_SHIPS
                        || MovementGraph.passesOwnUnits(seat, pirate, passage)
                ? Set.of()
                : Set.of(pirate.getPosition());
        return MoveEnablers.laterActivation(
                        () -> MovementGraph.distances(game, seat, from.getPosition(), budget, screened, passage))
                .containsKey(styx.getPosition());
    }

    private static List<Tile> starts(Game game, Player seat) {
        Set<Tile> starts = new LinkedHashSet<>();
        game.getTileMap().values().stream()
                .filter(tile -> BoardView.hasOwnShips(seat, tile))
                .forEach(starts::add);
        Tile home = seat.getHomeSystemTile();
        if (home != null) starts.add(home);
        return List.copyOf(starts);
    }

    private static Map<String, Integer> reach(Game game, Player seat, Tile from, Set<String> screened) {
        return MoveEnablers.laterActivation(() ->
                MovementGraph.distances(game, seat, from.getPosition(), TacticalPlanner.STYX_MARCH_HORIZON, screened));
    }
}
