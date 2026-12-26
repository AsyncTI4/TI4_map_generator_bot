package ti4.ai.l1z1x;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.DecisionMemo;
import ti4.ai.brain.SearchMemo;
import ti4.ai.eval.Adjacency;
import ti4.ai.eval.AnomalyRules;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.eval.FracturePrize;
import ti4.ai.eval.MovementGraph;
import ti4.ai.eval.Threats;
import ti4.ai.scoring.Footprint;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.ai.tactical.TacticalPlanner;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.game.persistence.GameSnapshots;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;

@UtilityClass
public class HelmsmanPlan {

    public static final String HERO = "l1z1xhero";
    static final int MAX_CANDIDATES = 6;
    static final int NEIGHBOURS_PER_GOAL = 2;
    static final int SCORING_GOALS = 2;
    static final int MIN_FLEET = 2;
    static final int NEXT_ROUND_TACTIC_TOKENS = 3;
    private static final List<UnitType> CARGO_ORDER = List.of(UnitType.Mech, UnitType.Infantry);

    public record Choice(TacticalPlan move, double before, double after) {

        public double gain() {
            return after - Math.max(0, before);
        }
    }

    public static Optional<Choice> best(Game game, Player seat, boolean nextRound) {
        List<Tile> candidates = candidates(game, seat);
        List<TacticalPlan> moves = new ArrayList<>();
        for (Tile destination : candidates) {
            List<UnitMove> fleet = fleetMoves(game, seat, destination);
            if (shipsMoved(fleet) >= MIN_FLEET) {
                moves.add(new TacticalPlan(Kind.POSITION, destination.getPosition(), fleet, Map.of(), 0));
            }
        }
        if (moves.isEmpty()) return Optional.empty();
        double before = TacticalPlanner.bestScore(imaginedRanking(game, seat, Optional.empty(), nextRound));
        Choice best = null;
        for (TacticalPlan move : moves) {
            double after = imaginedRanking(game, seat, Optional.of(move), nextRound).stream()
                    .filter(plan -> usesFleetAt(plan, move.target()))
                    .mapToDouble(TacticalPlan::score)
                    .max()
                    .orElse(0);
            Choice choice = new Choice(move, before, after);
            if (best == null || choice.gain() > best.gain()) best = choice;
        }
        Choice chosen = best;
        return Optional.of(new Choice(chosen.move().withScore(chosen.gain()), chosen.before(), chosen.after()));
    }

    static boolean usesFleetAt(TacticalPlan plan, String position) {
        return plan.target().equals(position)
                || plan.moves().stream().anyMatch(move -> move.origin().equals(position));
    }

    static List<Tile> candidates(Game game, Player seat) {
        Set<Tile> picked = new LinkedHashSet<>();
        for (Tile goal : goals(game, seat)) {
            Adjacency.forMovement(game, seat, goal.getPosition()).stream()
                    .map(game::getTileByPosition)
                    .filter(tile -> tile != null && tile != goal && receives(game, seat, tile))
                    .sorted(Comparator.comparingInt((Tile tile) -> foreignPlanets(game, seat, tile))
                            .thenComparing(Tile::getPosition))
                    .limit(NEIGHBOURS_PER_GOAL)
                    .forEach(picked::add);
        }
        return picked.stream().limit(MAX_CANDIDATES).toList();
    }

    static List<Tile> goals(Game game, Player seat) {
        Set<Tile> goals = new LinkedHashSet<>();
        if (FractureCampaign.styxToTake(game, seat)) {
            FracturePrize.tiles(game).stream()
                    .filter(tile -> tile.getPlanetUnitHolders().stream().anyMatch(FracturePrize::isStyx))
                    .forEach(goals::add);
        }
        Tile mecatol = game.getMecatolTile();
        if (mecatol != null && !seat.controlsMecatol(true)) goals.add(mecatol);
        goals.addAll(scoringSystems(game, seat));
        for (Player rival : game.getRealPlayers()) {
            if (rival == seat) continue;
            Tile home = rival.getHomeSystemTile();
            if (home != null) goals.add(home);
        }
        return List.copyOf(goals);
    }

    private static List<Tile> scoringSystems(Game game, Player seat) {
        ObjectiveValue objectives = new ObjectiveValue(game, seat);
        Footprint before = objectives.before();
        return game.getTileMap().values().stream()
                .filter(tile -> scoringGain(seat, objectives, before, tile) > 0)
                .sorted(Comparator.comparingDouble((Tile tile) -> -scoringGain(seat, objectives, before, tile))
                        .thenComparing(Tile::getPosition))
                .limit(SCORING_GOALS)
                .toList();
    }

    private static double scoringGain(Player seat, ObjectiveValue objectives, Footprint before, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> !seat.getPlanets().contains(planet.getName()))
                .mapToDouble(planet -> objectives.gain(before.withPlanet(planet.getName())))
                .max()
                .orElse(0);
    }

    static boolean receives(Game game, Player seat, Tile tile) {
        if (tile.getTileModel() == null || tile.getTileModel().isHyperlane()) return false;
        if (tile.isSupernova() || AnomalyRules.isNebula(game, tile) || !MovementGraph.canEnter(game, seat, tile)) {
            return false;
        }
        if (tile.hasPlayerCC(seat) || ownDock(seat, tile)) return false;
        return game.getRealPlayersNNeutral().stream()
                .filter(other -> other != seat)
                .noneMatch(other -> FoWHelper.playerHasActualShipsInSystem(other, tile));
    }

    private static boolean ownDock(Player seat, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> BoardView.count(planet, seat, UnitType.Spacedock) > 0);
    }

    private static int foreignPlanets(Game game, Player seat, Tile tile) {
        return (int) tile.getPlanetUnitHolders().stream()
                .map(planet -> BoardView.controller(game, planet.getName()))
                .filter(controller -> controller != null && controller != seat)
                .count();
    }

    static List<UnitMove> fleetMoves(Game game, Player seat, Tile destination) {
        List<UnitMove> moves = new ArrayList<>();
        for (Tile origin : game.getTileMap().values()) {
            if (origin == destination || AnomalyRules.rollsLeaving(game, seat, origin)) continue;
            moves.addAll(originMoves(game, seat, origin));
        }
        return moves;
    }

    private static List<UnitMove> originMoves(Game game, Player seat, Tile origin) {
        UnitHolder space = BoardView.space(origin);
        int flagships = BoardView.count(space, seat, UnitType.Flagship);
        int dreadnoughts = BoardView.count(space, seat, UnitType.Dreadnought);
        if (flagships + dreadnoughts == 0) return List.of();
        if (leavesHomeBare(game, seat, origin, flagships + dreadnoughts) && dreadnoughts > 0) dreadnoughts--;
        List<UnitMove> moves = new ArrayList<>();
        String position = origin.getPosition();
        if (flagships > 0) moves.add(new UnitMove(position, BoardView.SPACE, UnitType.Flagship, flagships));
        if (dreadnoughts > 0) moves.add(new UnitMove(position, BoardView.SPACE, UnitType.Dreadnought, dreadnoughts));
        if (origin.hasPlayerCC(seat)) return moves;
        int room = flagships * BoardView.capacity(seat, UnitType.Flagship)
                + dreadnoughts * BoardView.capacity(seat, UnitType.Dreadnought);
        room = loadGroundForces(seat, origin, room, moves);
        int fighters = Math.min(room, BoardView.count(space, seat, UnitType.Fighter));
        if (fighters > 0) moves.add(new UnitMove(position, BoardView.SPACE, UnitType.Fighter, fighters));
        return moves;
    }

    private static int loadGroundForces(Player seat, Tile origin, int room, List<UnitMove> moves) {
        String position = origin.getPosition();
        UnitHolder space = BoardView.space(origin);
        for (UnitType type : CARGO_ORDER) {
            int taken = Math.min(room, BoardView.count(space, seat, type));
            if (taken > 0) moves.add(new UnitMove(position, BoardView.SPACE, type, taken));
            room -= taken;
        }
        for (Planet planet : origin.getPlanetUnitHolders().stream()
                .sorted(Comparator.comparing(Planet::getName))
                .toList()) {
            int spare = Math.max(0, BoardView.groundForces(planet, seat) - 1);
            for (UnitType type : CARGO_ORDER) {
                int taken = Math.min(room, Math.min(spare, BoardView.count(planet, seat, type)));
                if (taken > 0) moves.add(new UnitMove(position, planet.getName(), type, taken));
                room -= taken;
                spare -= taken;
            }
        }
        return room;
    }

    private static boolean leavesHomeBare(Game game, Player seat, Tile origin, int leaving) {
        if (origin != seat.getHomeSystemTile()) return false;
        if (BoardView.nonFighterShips(BoardView.space(origin), seat) > leaving) return false;
        return Threats.anyEnemyCanReach(game, seat, origin);
    }

    static int shipsMoved(List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> move.type() == UnitType.Flagship || move.type() == UnitType.Dreadnought)
                .mapToInt(UnitMove::count)
                .sum();
    }

    private static List<TacticalPlan> imaginedRanking(
            Game game, Player seat, Optional<TacticalPlan> move, boolean nextRound) {
        Game copy = GameSnapshots.copy(game);
        Player imagined = copy.getPlayer(seat.getUserID());
        if (imagined == null) return List.of();
        if (nextRound) startNextRound(copy, imagined);
        move.ifPresent(found -> apply(copy, imagined, found));
        try (DecisionMemo.Open decision = DecisionMemo.openIsolated();
                SearchMemo.Open search = SearchMemo.open()) {
            return TacticalPlanner.ranked(copy, imagined);
        }
    }

    private static void startNextRound(Game copy, Player imagined) {
        imagined.setTacticalCC(Math.max(imagined.getTacticalCC(), NEXT_ROUND_TACTIC_TOKENS));
        String token = Mapper.getCCID(imagined.getColor());
        copy.getTileMap().values().stream()
                .filter(tile -> tile.hasPlayerCC(imagined))
                .forEach(tile -> tile.removeCC(token));
    }

    private static void apply(Game copy, Player imagined, TacticalPlan plan) {
        Tile destination = copy.getTileByPosition(plan.target());
        if (destination == null) return;
        UnitHolder arrival = BoardView.space(destination);
        for (UnitMove move : plan.moves()) {
            Tile origin = copy.getTileByPosition(move.origin());
            if (origin == null) continue;
            UnitKey key = Units.getUnitKey(move.type(), imagined.getColor());
            List<Integer> states = origin.removeUnit(move.holder(), key, move.count());
            arrival.addUnitsWithStates(key, states);
        }
    }
}
