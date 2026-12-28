package ti4.ai.tactical;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.brain.DecisionMemo;
import ti4.ai.brain.Reentry;
import ti4.ai.brain.SaveMemo;
import ti4.ai.eval.AnomalyRules;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.CannonDice;
import ti4.ai.eval.CombatModifiers.Side;
import ti4.ai.eval.CommanderGoals;
import ti4.ai.eval.CustodiansRace;
import ti4.ai.eval.DecidingSeat;
import ti4.ai.eval.FighterWings;
import ti4.ai.eval.FlagshipRelease;
import ti4.ai.eval.FleetLimit;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.eval.FracturePrize;
import ti4.ai.eval.GameHorizon;
import ti4.ai.eval.IconStake;
import ti4.ai.eval.ImaginedTurn;
import ti4.ai.eval.Journey;
import ti4.ai.eval.MecatolStake;
import ti4.ai.eval.MoveBoost;
import ti4.ai.eval.MoveBudget;
import ti4.ai.eval.MoveEnablers;
import ti4.ai.eval.MovementAssumptions;
import ti4.ai.eval.MovementCard;
import ti4.ai.eval.MovementGraph;
import ti4.ai.eval.RiftRisk;
import ti4.ai.eval.ShipSpeed;
import ti4.ai.eval.TaivraLink;
import ti4.ai.eval.Territory;
import ti4.ai.explore.ExploreDeck;
import ti4.ai.explore.ExploreOutlook;
import ti4.ai.explore.ExploreSite;
import ti4.ai.explore.ExploreValues;
import ti4.ai.promise.PromiseBook;
import ti4.ai.promissory.PlayAreaNotes;
import ti4.ai.sardakk.CommanderReach;
import ti4.ai.scoring.Desperation;
import ti4.ai.scoring.Footprint;
import ti4.ai.scoring.ObjectivePolicy;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.scoring.ScoringReserve;
import ti4.ai.scoring.ScoringStakes;
import ti4.ai.scoring.SpendCost;
import ti4.ai.scoring.Wallet;
import ti4.ai.scoring.WinOdds;
import ti4.ai.secrets.ActionSecretTiming;
import ti4.ai.strategy.CardValueScale;
import ti4.ai.strategy.MecatolCash;
import ti4.ai.strategy.OpeningHold;
import ti4.ai.strategy.TechPath;
import ti4.ai.strategy.TokenPurchase;
import ti4.ai.tactical.DefenseOutlook.Blend;
import ti4.ai.tactical.IncomingForces.Exclusion;
import ti4.ai.tactical.TacticalPlan.Kind;
import ti4.ai.tactical.TacticalPlan.UnitMove;
import ti4.ai.trace.Thinking;
import ti4.ai.winnu.Reclamation;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CheckDistanceHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitType;
import ti4.model.Mapper;
import ti4.model.UnitModel;

@UtilityClass
public class TacticalPlanner {

    public static final double MIN_SCORE = 1.0;
    static final double SCORING_PLAN_SHARE = 0.5;
    private static final double STALL_MIN_SCORE = 0.3;
    private static final int NEIGHBOUR_SEARCH_RANGE = 6;
    private static final double ADVANCE_SHARE = 0.5;
    private static final double MIN_WIN = 0.5;
    private static final double DESPERATE_MIN_WIN = 0.3;
    private static final double DESPERATE_THREAT = 0.5;
    private static final double HOME_LANDING_THREAT = 0.25;
    private static final double HOME_LANDING_SHARE = 0.5;
    private static final int FINALISTS = 2;
    private static final int MAX_ORIGINS = 3;
    private static final boolean STAGE_ENABLED = true;
    private static final double STAGE_SHARE = 0.35;
    private static final double STAGED_RIFT_LEAVE_SHARE = 1.0;
    private static final double PARKED_RIFT_LEAVE_SHARE = 0.5;
    private static final double HELD_RIFT_LEAVE_SHARE = 0.25;
    private static final double STAGE_MIN_DENIAL = 0.5;
    private static final double STAGE_MIN_FEASIBILITY = 0.5;
    private static final double DIPLOMACY_DISCOUNT = 0.5;
    private static final double STAGE_SHIP_STAKE = 0.5;
    private static final int STAGE_TARGETS = 3;
    private static final int FRACTURE_STAGE_LEAD = 3;
    private static final double TRANSPORT_SLOT_VALUE = 1.0;
    static final double FRACTURE_STEP_SHARE = 0.85;
    static final int STYX_MARCH_HORIZON = 10;
    private static final double ACTIVATION_SLACK = 1e-9;
    private static final double MARCH_RELEASE_SHARE = 0.5;
    private static final int STAGING_CANDIDATES = 4;
    private static final int STAGING_TILES_PER_TARGET = 2;
    private static final int STYX_GATHERINGS_RANKED = 8;
    private static final int MAX_TRANSPORT_PARTS = 3;
    static final double ATTACK_MIN_SCORE = 4.0;
    static final double NEUTRAL_ATTACK_MIN_SCORE = ExploreValues.COMMAND_TOKEN;
    private static final double DISTANCE_COST = 0.2;
    private static final double PLANET_TEMPO_VALUE = 0.8;
    private static final double APPROACH_SHARE = 0.5;
    private static final double ICON_MARCH_SHARE = 0.6;
    private static final int ICON_MARCH_RANGE = 8;
    private static final int APPROACH_GROUND_FORCES = 2;
    private static final double LANE_PLANET_BONUS = 1.5;
    private static final double SLICE_PLANET_BONUS = 1.0;
    private static final double BORDER_PLANET_BONUS = 0.3;
    private static final double FOREIGN_PLANET_PENALTY = 1.0;
    private static final double FRONTIER_POSITION_VALUE = 1.0;
    private static final String DARK_ENERGY_TAP = "det";
    private static final String SHARED_ATTACKS = "tactical.attack.shared";
    private static final String HAZARDOUS = "hazardous";
    private static final int INFANTRY = 0;
    private static final int MECH = 1;
    private static final int LAST_EARLY_ROUND = 4;
    private static final double EARLY_GAME_FADE_PER_ROUND = 0.25;
    private static final double CUSTODIANS_VALUE = ObjectiveValue.VICTORY_POINT_VALUE;
    private static final int CUSTODIANS_POINTS = 1;
    private static final double MECATOL_CASH_SHARE = 0.75;
    private static final String DARKEN_THE_SKIES = "dts";
    private static final String BRAVE_THE_VOID = "btv";
    private static final String BECOME_A_MARTYR = "bam";
    private static final String DESTROY_THEIR_GREATEST_SHIP = "dtgs";
    private static final Set<String> WHOLE_POINT_SECRETS =
            Set.of(DARKEN_THE_SKIES, DESTROY_THEIR_GREATEST_SHIP, BRAVE_THE_VOID);
    private static final Set<String> NEUTRAL_TARGET_SECRETS = Set.of(BRAVE_THE_VOID, "uf", "dyp", "fwp");
    private static final String CONQUER_THE_WEAK = "conquer";
    private static final String MECHANIZE_THE_MILITARY = "mtm";
    private static final String ADAPT_NEW_STRATEGIES = "ans";
    private static final double SCAR_SHARE = 0.6;
    private static final String MAKE_AN_EXAMPLE = "mew";
    private static final int DEMONSTRATION_SHIPS = 3;
    private static final double PATIENT_SHARE = 0.25;
    private static final double GROUP_MOVE_COST = 0.3;
    private static final double FORWARD_GROUND_FORCE_VALUE = 0.5;
    private static final double FIGHTER_ESCORT_VALUE = 0.15;
    private static final double SHIP_COST_WEIGHT = 0.05;
    private static final double HOME_DEFENCE_VALUE = 6.0;
    private static final int REINFORCEMENT_BUNDLE = 3;
    private static final double CHEAPEST_UNIT_COST = 0.5;
    private static final int MECATOL_GARRISON = 1;
    private static final List<UnitType> TRANSPORT_PREFERENCE =
            List.of(UnitType.Carrier, UnitType.Flagship, UnitType.Dreadnought, UnitType.Warsun);
    private static final List<UnitType> TRANSPORT_PREFERENCE_WITH_LIGHT_HULLS = List.of(
            UnitType.Carrier,
            UnitType.Flagship,
            UnitType.Dreadnought,
            UnitType.Warsun,
            UnitType.Cruiser,
            UnitType.Destroyer);
    private static final double FOLLOWER_SHARE = 0.25;
    private static final double FORWARD_POSITION_SHARE = 0.15;
    private static final double LOCKED_FORWARD_SHARE = 0.5;
    private static final List<UnitType> SCREEN_SHIPS = List.of(UnitType.Destroyer, UnitType.Cruiser);
    private static final List<UnitType> GROUND_FORCE_ORDER = List.of(UnitType.Infantry, UnitType.Mech);
    private static final List<UnitType> ESCORTS = List.of(UnitType.Destroyer, UnitType.Cruiser);
    private static final int MAX_ESCORTS = 3;
    private static final double EXPAND_EXPOSURE_SHARE = 0.5;
    private static final List<UnitType> POSITION_SHIPS = List.of(
            UnitType.Destroyer,
            UnitType.Cruiser,
            UnitType.Carrier,
            UnitType.Dreadnought,
            UnitType.Flagship,
            UnitType.Warsun);

    public static Optional<TacticalPlan> best(Game game, Player seat) {
        return best(game, seat, List.of());
    }

    public static boolean hasTokensForAnAction(Game game, Player seat) {
        return seat.getTacticalCC() > 0
                && coversReserve(seat, ScoringReserve.of(game, seat).tokens());
    }

    private static boolean coversReserve(Player seat, int reservedTokens) {
        return seat.getTacticalCC() + seat.getStrategicCC() - 1 >= reservedTokens;
    }

    public static Optional<TacticalPlan> best(Game game, Player seat, List<SetupHint> hints) {
        try (Thinking.Span ignored = Thinking.enter("tactical.best")) {
            return bestAffordable(game, seat, hints);
        }
    }

    public static List<TacticalPlan> affordable(Game game, Player seat, List<SetupHint> hints) {
        if (seat.getTacticalCC() <= 0) return List.of();
        return Affordable.of(new Context(game, seat, Set.of(), hints)).withinBudget();
    }

    private record Affordable(List<TacticalPlan> all, List<TacticalPlan> withinBudget, int reservedTokens) {

        static Affordable of(Context context) {
            Game game = context.game;
            Player seat = context.seat;
            int reservedTokens = ScoringReserve.of(game, seat).tokens();
            List<TacticalPlan> ranked = candidates(context, tile -> activatable(game, seat, tile), STALL_MIN_SCORE);
            boolean keepsReserve = coversReserve(seat, reservedTokens);
            if (!keepsReserve) reservedTokens = 0;
            List<TacticalPlan> all = keepsReserve ? ranked : outweighingTheReserve(game, seat, ranked);
            return new Affordable(all, withinTokenBudget(all, seat.getTacticalCC() - reservedTokens), reservedTokens);
        }
    }

    private static Optional<TacticalPlan> bestAffordable(Game game, Player seat, List<SetupHint> hints) {
        if (seat.getTacticalCC() <= 0) return Optional.empty();
        Context context = new Context(game, seat, Set.of(), hints);
        Affordable affordable = Affordable.of(context);
        int reservedTokens = affordable.reservedTokens();
        List<TacticalPlan> all = affordable.all();
        Optional<TacticalPlan> hold = holdForWarfareBuild(context, all).or(() -> holdForGravityDrive(context, all));
        if (hold.isPresent()) return hold;
        if (stallsWithAStrategyCard(context, all)) return Optional.empty();
        List<TacticalPlan> plans = affordable.withinBudget();
        if (plans.isEmpty()) return Optional.empty();
        TacticalPlan top = plans.getFirst();
        boolean anotherActionAfter =
                seat.getTacticalCC() >= 2 && seat.getTacticalCC() + seat.getStrategicCC() - 2 >= reservedTokens;
        if (top.kind() != Kind.PRODUCE || !anotherActionAfter) return Optional.of(top);
        Optional<TacticalPlan> pointFirst = immediatePointBeforeProduction(context, plans, top);
        if (pointFirst.isPresent()) return pointFirst;
        return plans.stream()
                .filter(plan -> plan.kind() != Kind.PRODUCE)
                .filter(plan ->
                        plan.moves().stream().anyMatch(move -> move.origin().equals(top.target())))
                .findFirst()
                .or(() -> Optional.of(top));
    }

    static Optional<TacticalPlan> immediatePointBeforeProduction(
            Context context, List<TacticalPlan> plans, TacticalPlan production) {
        if (!GameHorizon.lastRoundScoring(context.game, context.seat)) return Optional.empty();
        return plans.stream()
                .filter(plan -> plan.kind() != Kind.PRODUCE)
                .findFirst()
                .filter(plan -> scoresStyxNow(context, plan))
                .filter(plan -> productionSurvives(production, plan));
    }

    private static boolean scoresStyxNow(Context context, TacticalPlan plan) {
        if (!ReadyStyxStrike.isReady(context.game, context.seat, plan)) return false;
        Tile tile = context.game.getTileByPosition(plan.target());
        Player opponent = singleOpponent(context.game, context.seat, tile);
        return opponent != null && plan.score() >= attackMinScore(opponent);
    }

    private static boolean productionSurvives(TacticalPlan production, TacticalPlan strike) {
        if (strike.target().equals(production.target())) return false;
        Set<String> productionOrigins = production.moves().stream()
                .map(UnitMove::origin)
                .filter(origin -> !origin.equals(production.target()))
                .collect(Collectors.toSet());
        return strike.moves().stream().noneMatch(move -> productionOrigins.contains(move.origin()));
    }

    private static List<TacticalPlan> outweighingTheReserve(Game game, Player seat, List<TacticalPlan> plans) {
        double worth = ScoringReserve.reservedWorth(game, seat);
        return plans.stream().filter(plan -> plan.score() > worth).toList();
    }

    static List<TacticalPlan> withinTokenBudget(List<TacticalPlan> plans, int spareTokens) {
        long worthwhile = plans.stream()
                .filter(plan -> plan.score() >= MIN_SCORE)
                .map(TacticalPlan::target)
                .distinct()
                .count();
        boolean tokensToSpare = spareTokens > worthwhile;
        return plans.stream()
                .filter(plan -> plan.score() >= MIN_SCORE || (tokensToSpare && plan.kind() != Kind.PRODUCE))
                .toList();
    }

    private static Optional<TacticalPlan> holdForWarfareBuild(Context context, List<TacticalPlan> plans) {
        Tile home = context.seat.getHomeSystemTile();
        if (home == null || plans.isEmpty() || !leavesWithTransports(context.seat, plans.getFirst(), home)) {
            return Optional.empty();
        }
        if (!OpeningHold.awaitsWarfareBuild(context.game, context.seat)) return Optional.empty();
        Set<String> goals = new HashSet<>();
        context.goals().goals().stream()
                .filter(RoundGoals.Goal::needsTransport)
                .forEach(goal -> goals.add(goal.position()));
        return plans.stream()
                .filter(plan -> !leavesWithTransports(context.seat, plan, home) && !goals.contains(plan.target()))
                .findFirst()
                .or(() -> stepTowardNeighbour(context, home, goals));
    }

    private static Optional<TacticalPlan> holdForGravityDrive(Context context, List<TacticalPlan> plans) {
        Tile home = context.seat.getHomeSystemTile();
        if (home == null || plans.isEmpty() || !context.expectsGravityDrive()) return Optional.empty();
        if (keepsATransportHome(context, plans.getFirst(), home)) return Optional.empty();
        Set<String> goals = new HashSet<>();
        context.goals().goals().stream()
                .filter(RoundGoals.Goal::needsTransport)
                .forEach(goal -> goals.add(goal.position()));
        return plans.stream()
                .filter(plan -> plan.score() >= MIN_SCORE && keepsATransportHome(context, plan, home))
                .findFirst()
                .or(() -> stepTowardNeighbour(context, home, goals));
    }

    private static boolean stallsWithAStrategyCard(Context context, List<TacticalPlan> plans) {
        Tile home = context.seat.getHomeSystemTile();
        if (home == null || plans.isEmpty() || !context.expectsGravityDrive()) return false;
        if (keepsATransportHome(context, plans.getFirst(), home)) return false;
        return context.seat.getSCs().stream()
                .anyMatch(initiative -> !context.game.getPlayedSCs().contains(initiative));
    }

    private static boolean keepsATransportHome(Context context, TacticalPlan plan, Tile home) {
        if (plan.target().equals(home.getPosition())) return false;
        UnitHolder space = BoardView.space(home);
        int transports = 0;
        for (UnitType type : transportPreference(context.seat)) {
            if (BoardView.capacity(context.seat, type) <= 0) continue;
            transports += hullsAt(space, context.seat, type) - countOf(movesFrom(home, plan.moves()), type);
        }
        return transports > 0;
    }

    private static List<UnitType> transportPreference(Player seat) {
        return CapacityUse.on(seat) ? TRANSPORT_PREFERENCE_WITH_LIGHT_HULLS : TRANSPORT_PREFERENCE;
    }

    private static int hullsAt(UnitHolder space, Player seat, UnitType type) {
        return CapacityUse.on(seat) ? BoardView.count(space, seat, type) : BoardView.undamaged(space, seat, type);
    }

    private static boolean leavesWithTransports(Player seat, TacticalPlan plan, Tile home) {
        if (plan.target().equals(home.getPosition())) return true;
        return plan.moves().stream()
                .anyMatch(move -> move.origin().equals(home.getPosition())
                        && (opensAsTransport(seat, move.type()) || BoardView.GROUND_FORCES.contains(move.type())));
    }

    static boolean opensAsTransport(Player seat, UnitType type) {
        return CapacityUse.on(seat) ? CapacityUse.canFerry(seat, type) : type == UnitType.Carrier;
    }

    private static Optional<TacticalPlan> stepTowardNeighbour(Context context, Tile home, Set<String> goals) {
        Game game = context.game;
        Player seat = context.seat;
        UnitHolder space = BoardView.space(home);
        List<UnitType> steppers = POSITION_SHIPS.stream()
                .filter(type -> !opensAsTransport(seat, type) && BoardView.undamaged(space, seat, type) > 0)
                .sorted(Comparator.comparingDouble(type -> cost(seat, type)))
                .toList();
        for (UnitType type : steppers) {
            List<UnitMove> step = List.of(new UnitMove(home.getPosition(), BoardView.SPACE, type, 1));
            Optional<TacticalPlan> best = Optional.empty();
            int bestDistance = Integer.MAX_VALUE;
            for (String position :
                    context.reach(home, soloRange(context, home, type)).keySet()) {
                Tile tile = game.getTileByPosition(position);
                if (tile == null || tile == home || goals.contains(position) || !holdsStep(context, tile)) continue;
                Optional<List<UnitMove>> legal = legalMoves(context, home, tile, step);
                if (legal.isEmpty() || groundForcesFromSpace(legal.get()) > 0) continue;
                if (context.defense().leaveCost(home, legal.get()) > 0) continue;
                int distance = distanceToNearestNeighbour(game, seat, tile);
                if (distance >= bestDistance) continue;
                Optional<TacticalPlan> stall = afterCannon(
                                context,
                                tile,
                                new TacticalPlan(Kind.POSITION, position, legal.get(), Map.of(), STALL_MIN_SCORE))
                        .map(plan -> riftPriced(context, plan))
                        .filter(plan -> plan.score() > 0);
                if (stall.isEmpty()) continue;
                bestDistance = distance;
                best = stall;
            }
            if (best.isPresent()) return best;
        }
        return Optional.empty();
    }

    private static boolean holdsStep(Context context, Tile tile) {
        return activatable(context.game, context.seat, tile)
                && MovementGraph.canEnter(context.game, context.seat, tile)
                && !BoardView.hasEnemyUnits(context.game, context.seat, tile);
    }

    private static int soloRange(Context context, Tile origin, UnitType type) {
        int speed = ShipSpeed.of(context.game, context.seat, type, origin, null);
        return speed == 0 ? 0 : speed + MoveBudget.everyActionOneShip(context.seat, null);
    }

    private static int distanceToNearestNeighbour(Game game, Player seat, Tile tile) {
        Map<String, Integer> around = MovementGraph.distances(game, seat, tile.getPosition(), NEIGHBOUR_SEARCH_RANGE);
        return game.getRealPlayers().stream()
                .filter(other -> other != seat && other.getHomeSystemTile() != null)
                .map(other -> around.get(other.getHomeSystemTile().getPosition()))
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .min()
                .orElse(NEIGHBOUR_SEARCH_RANGE + 1);
    }

    public static List<TacticalPlan> ranked(Game game, Player seat) {
        return candidates(new Context(game, seat), tile -> activatable(game, seat, tile));
    }

    public static List<TacticalPlan> rankedFreeing(Game game, Player seat, String freedPosition) {
        Set<String> freed = Set.of(freedPosition);
        return candidates(
                new Context(game, seat, freed),
                tile -> freed.contains(tile.getPosition()) || activatable(game, seat, tile));
    }

    public static List<TacticalPlan> rankedFreeingEveryToken(Game game, Player seat) {
        Set<String> freed = game.getTileMap().values().stream()
                .filter(tile -> tile.hasPlayerCC(seat))
                .map(Tile::getPosition)
                .collect(Collectors.toSet());
        return candidates(
                new Context(game, seat, freed),
                tile -> freed.contains(tile.getPosition()) || activatable(game, seat, tile));
    }

    public static double bestScore(List<TacticalPlan> plans) {
        return plans.isEmpty() ? 0 : plans.getFirst().score();
    }

    static boolean activatable(Game game, Player seat, Tile tile) {
        return !tile.hasPlayerCC(seat) && ButtonHelper.canActivateTile(game, seat, tile);
    }

    static List<TacticalPlan> candidates(Context context, Predicate<Tile> activatable) {
        return candidates(context, activatable, MIN_SCORE);
    }

    private static List<TacticalPlan> candidates(Context context, Predicate<Tile> activatable, double minScore) {
        try (Thinking.Span ignored = Thinking.enter("tactical.candidates", context::rankingKey)) {
            return sharedRanking(context, activatable).stream()
                    .filter(plan -> plan.score() >= minScore)
                    .toList();
        }
    }

    private static List<TacticalPlan> sharedRanking(Context context, Predicate<Tile> activatable) {
        return DecisionMemo.remember(
                        () -> SaveMemo.answer(
                                context.game,
                                unsavedState(context.game),
                                () -> List.copyOf(rankedCandidates(context, activatable)),
                                "tactical.ranking",
                                context.seat.getFaction(),
                                DecidingSeat.currentUserId(),
                                context.freed,
                                context.hints,
                                context.tokenFree,
                                FleetLimit.ships(context.seat),
                                MoveBoost.extra(context.seat),
                                ShipSpeed.flankSpeedPlayed(context.game, context.seat, activeSystem(context.game)),
                                MoveEnablers.key(context.game, context.seat),
                                MovementAssumptions.key(),
                                SkippedSpaceCombat.assumedFaction()),
                        "tactical.ranking",
                        context.seat,
                        context.freed,
                        context.hints,
                        context.tokenFree,
                        FleetLimit.ships(context.seat),
                        MoveBoost.extra(context.seat),
                        ShipSpeed.flankSpeedPlayed(context.game, context.seat, activeSystem(context.game)),
                        MoveEnablers.key(context.game, context.seat),
                        MovementAssumptions.key(),
                        SkippedSpaceCombat.assumedFaction())
                .reported();
    }

    @Nullable
    private static Tile activeSystem(Game game) {
        String position = game.getCurrentActiveSystem();
        return position == null || position.isEmpty() ? null : game.getTileByPosition(position);
    }

    private static List<Object> unsavedState(Game game) {
        return List.of(
                AttackLedger.snapshot(game.getName()),
                SlayIntent.snapshot(game.getName()),
                FractureMarch.snapshot(game.getName()));
    }

    private static List<TacticalPlan> rankedCandidates(Context context, Predicate<Tile> activatable) {
        String kind = !context.freed.isEmpty() ? "freeing" : !context.hints.isEmpty() ? "hinted" : "base";
        try (Thinking.Span ignored = Thinking.enter("tactical.rank." + kind)) {
            return computeRanking(context, activatable);
        }
    }

    private static List<TacticalPlan> computeRanking(Context context, Predicate<Tile> activatable) {
        List<TacticalPlan> plans = new ArrayList<>(context.game.getTileMap().values().stream()
                .filter(activatable)
                .map(tile -> bestFor(context, tile))
                .flatMap(Optional::stream)
                .toList());
        try (Thinking.Span ignored = Thinking.enter("tactical.for.stage")) {
            plans.addAll(stage(context, activatable));
        }
        try (Thinking.Span ignored = Thinking.enter("tactical.for.flank")) {
            plans.addAll(movementCardPlans(context, activatable));
        }
        Optional<TacticalPlan> strike = readyStyxStrike(context, plans);
        List<TacticalPlan> adjusted = plans.stream()
                .filter(plan -> !offLimits(context.game, context.seat, plan))
                .map(plan -> plan.withScore(plan.score() - marchForfeit(context, plan, strike)))
                .map(plan -> plan.withScore(plan.score() + heroRoomBonus(context, plan)))
                .map(plan -> ExtortionPlans.adjust(context.game, context.seat, plan))
                .toList();
        return ExtortionPlans.honourPayments(context.game, context.seat, adjusted).stream()
                .sorted(Comparator.comparingDouble(TacticalPlan::score).reversed())
                .toList();
    }

    public static Optional<TacticalPlan> bestForWarfare(Game game, Player seat) {
        try (Thinking.Span ignored = Thinking.enter("tactical.warfare")) {
            return bestTokenFree(game, seat);
        }
    }

    private static Optional<TacticalPlan> bestTokenFree(Game game, Player seat) {
        Context context = Context.tokenFree(game, seat);
        Predicate<Tile> activatable = tile -> tile.hasPlayerCC(seat) || ButtonHelper.canActivateTile(game, seat, tile);
        Stream<TacticalPlan> marches =
                stage(context, activatable).stream().filter(plan -> isFractureTile(game, plan.target()));
        Stream<TacticalPlan> plans = Stream.concat(
                game.getTileMap().values().stream()
                        .filter(activatable)
                        .map(tile -> bestFor(context, tile))
                        .flatMap(Optional::stream),
                marches);
        return (forfeitsCargo(context) ? withForfeits(context, plans.toList()) : plans)
                .filter(plan -> plan.score() >= 0)
                .filter(plan -> !offLimits(game, seat, plan))
                .max(Comparator.comparingDouble(TacticalPlan::score))
                .or(() -> freeStep(context));
    }

    static Stream<TacticalPlan> withForfeits(Context context, List<TacticalPlan> plans) {
        Optional<TacticalPlan> strike = readyStyxStrike(context, plans);
        return plans.stream().map(plan -> plan.withScore(plan.score() - marchForfeit(context, plan, strike)));
    }

    private static Optional<TacticalPlan> freeStep(Context context) {
        return context.origins().stream()
                .map(origin -> stepTowardNeighbour(context, origin, Set.of()))
                .flatMap(Optional::stream)
                .findFirst();
    }

    public static Optional<TacticalPlan> forWarfareTarget(Game game, Player seat, String target) {
        Tile tile = game.getTileByPosition(target);
        if (tile == null) return Optional.empty();
        return bestFor(Context.tokenFree(game, seat), tile).filter(plan -> !offLimits(game, seat, plan));
    }

    static boolean offLimits(Game game, Player seat, TacticalPlan plan) {
        return ExtortionPlans.honoured(game, seat, plan)
                || PromiseBook.forbidsActivating(game, seat, game.getTileByPosition(plan.target()));
    }

    static double ownAreaBonus(Territory.Zone zone) {
        return switch (zone) {
            case LANE -> LANE_PLANET_BONUS;
            case SLICE -> SLICE_PLANET_BONUS;
            case BORDER -> BORDER_PLANET_BONUS;
            default -> 0;
        };
    }

    static double frontierCardValue(Player seat) {
        return ExploreValues.frontierCard(seat.getGame(), seat);
    }

    private record Follower(Tile origin, UnitType type, int idle, double gain) {}

    private record Followers(List<UnitMove> moves, double value) {}

    private static TacticalPlan withFollowers(Context context, Tile target, TacticalPlan plan) {
        Followers followers;
        try (Thinking.Span ignored = Thinking.enter("tactical.for.followers")) {
            followers = followers(context, target, plan.moves(), plan.landings().keySet());
        }
        if (followers.moves().isEmpty()) return plan;
        List<UnitMove> moves = new ArrayList<>(plan.moves());
        int landed =
                plan.landings().values().stream().mapToInt(Integer::intValue).sum();
        String mainOrigin = shipsIn(plan.moves()).isEmpty()
                ? ""
                : shipsIn(plan.moves()).getFirst().origin();
        for (Tile origin : originsOf(context, followers.moves())) {
            List<UnitMove> fromOrigin = movesFrom(origin, merge(concat(plan.moves(), followers.moves())));
            List<UnitMove> cargo = origin.getPosition().equals(mainOrigin)
                    ? forwardCargo(context, origin, target, fromOrigin, landed)
                    : List.of();
            Optional<List<UnitMove>> legal = legalMoves(context, origin, target, concat(fromOrigin, cargo));
            if (legal.isEmpty()) return plan;
            moves.removeIf(move -> move.origin().equals(origin.getPosition()));
            moves.addAll(legal.get());
        }
        if (exceedsFleetAfter(context, target, moves)) return plan;
        if (!context.withinMoveBoosts(target, moves)) return plan;
        return new TacticalPlan(
                plan.kind(), plan.target(), merge(moves), plan.landings(), plan.score() + followers.value());
    }

    private static Followers followers(Context context, Tile target, List<UnitMove> base, Collection<String> landings) {
        List<Follower> candidates = new ArrayList<>();
        for (Tile origin : context.origins()) {
            if (origin == target) continue;
            candidates.addAll(idleShips(context, origin, target, base));
        }
        candidates.sort(Comparator.comparingDouble(Follower::gain).reversed());
        int room = FleetLimit.ships(context.seat) - fleetSlotsAfter(context, target, base);
        List<UnitMove> moves = new ArrayList<>();
        double value = 0;
        double lossSoFar = 0;
        int joined = 0;
        for (Follower follower : candidates) {
            int taken = 0;
            double unloaded = unloadedHaulerPenalty(context, follower, base);
            while (taken < follower.idle() && room > 0) {
                UnitMove trying =
                        new UnitMove(follower.origin().getPosition(), BoardView.SPACE, follower.type(), taken + 1);
                double loss = context.departureLoss(target, base, concat(moves, List.of(trying)), landings);
                double marginal =
                        FOLLOWER_SHARE * follower.gain() / (joined + 1) - GROUP_MOVE_COST - unloaded + loss - lossSoFar;
                if (marginal <= 0) break;
                lossSoFar = loss;
                value += marginal;
                taken++;
                joined++;
                room--;
            }
            if (taken > 0) {
                moves.add(new UnitMove(follower.origin().getPosition(), BoardView.SPACE, follower.type(), taken));
            }
        }
        return new Followers(moves, value);
    }

    private static double unloadedHaulerPenalty(Context context, Follower follower, List<UnitMove> base) {
        boolean loadsWithMainGroup = shipsIn(base).stream()
                .anyMatch(move -> move.origin().equals(follower.origin().getPosition()));
        if (loadsWithMainGroup || !CapacityUse.dedicatedCarrier(context.seat, follower.type())) return 0;
        return CapacityUse.EMPTY_SLOT_VALUE * BoardView.capacity(context.seat, follower.type());
    }

    private static List<Follower> idleShips(Context context, Tile origin, Tile target, List<UnitMove> base) {
        Player seat = context.seat;
        UnitHolder space = BoardView.space(origin);
        List<UnitMove> idle = new ArrayList<>();
        for (UnitType type : BoardView.MOVING_SHIPS) {
            if (!context.linkedReaches(origin, target, type)) continue;
            int count = BoardView.count(space, seat, type)
                    - countOf(movesFrom(origin, base), type)
                    - reservedShips(context, origin, target, type);
            if (count > 0) idle.add(new UnitMove(origin.getPosition(), BoardView.SPACE, type, count));
        }
        List<UnitMove> staying = context.defense().holdBack(origin, movesFrom(origin, base), idle);
        List<UnitMove> together = new ArrayList<>(movesFrom(origin, base));
        together.addAll(staying);
        if (!context.carriesItsOwnSpeed(origin, target, together)) return List.of();
        List<Follower> followers = new ArrayList<>();
        for (UnitMove move : staying) {
            double gain = context.lockShare()
                    * context.goals()
                            .forwardGain(
                                    origin,
                                    target,
                                    ShipSpeed.printed(context.game, seat, move.type()),
                                    BoardView.capacity(seat, move.type()) > 0);
            if (gain > 0) followers.add(new Follower(origin, move.type(), move.count(), gain));
        }
        return followers;
    }

    private static int reservedShips(Context context, Tile origin, Tile target, UnitType type) {
        int capacity = BoardView.capacity(context.seat, type);
        if (capacity <= 0) return 0;
        int need = context.otherExpansionNeed(origin, target, type);
        return need <= 0 ? 0 : (need + capacity - 1) / capacity;
    }

    private static List<UnitMove> forwardCargo(
            Context context, Tile origin, Tile target, List<UnitMove> group, int landed) {
        List<UnitMove> ships = shipsIn(group);
        if (ships.isEmpty()) return List.of();
        int alreadyForward = Math.max(0, unitCount(groundIn(group)) - landed);
        int spare = Math.min(
                capacityOf(context.seat, ships) - cargoIn(group),
                context.forwardNeed(target, ships.getFirst().type()) - alreadyForward);
        List<UnitMove> taken = new ArrayList<>();
        for (UnitMove available : availableGroundForces(context.game, context.seat, origin, context.defense(), ships)) {
            if (spare <= 0) break;
            if (BoardView.SPACE.equals(available.holder())) continue;
            int alreadyMoving = group.stream()
                    .filter(move -> move.holder().equals(available.holder()) && move.type() == available.type())
                    .mapToInt(UnitMove::count)
                    .sum();
            int count = Math.min(spare, available.count() - alreadyMoving);
            if (count <= 0) continue;
            taken.add(new UnitMove(available.origin(), available.holder(), available.type(), count));
            spare -= count;
        }
        return taken;
    }

    private static List<UnitMove> groundIn(List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> BoardView.GROUND_FORCES.contains(move.type()))
                .toList();
    }

    private static List<Tile> originsOf(Context context, List<UnitMove> moves) {
        return moves.stream()
                .map(UnitMove::origin)
                .distinct()
                .map(context.game::getTileByPosition)
                .filter(Objects::nonNull)
                .toList();
    }

    private static List<UnitMove> movesFrom(Tile origin, List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> move.origin().equals(origin.getPosition()))
                .toList();
    }

    private static double forwardPositionGain(Context context, Tile origin, Tile target, UnitType transport) {
        return FORWARD_POSITION_SHARE
                * context.lockShare()
                * context.goals()
                        .forwardGain(origin, target, ShipSpeed.printed(context.game, context.seat, transport), true);
    }

    private static List<UnitMove> concat(List<UnitMove> first, List<UnitMove> second) {
        List<UnitMove> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    public static boolean worthProducingAt(Game game, Player seat, Tile tile) {
        return produce(new Context(game, seat), tile)
                .filter(plan -> plan.score() >= MIN_SCORE)
                .isPresent();
    }

    public static boolean scores(Game game, Player seat, TacticalPlan plan) {
        return DecisionMemo.remember(
                () -> scoringValue(game, seat, plan) >= SCORING_PLAN_SHARE * ObjectiveValue.VICTORY_POINT_VALUE,
                "tactical.scores",
                seat,
                plan);
    }

    static double scoringValue(Game game, Player seat, TacticalPlan plan) {
        Tile tile = game.getTileByPosition(plan.target());
        if (tile == null) return 0;
        double objectives = Math.max(
                0,
                new Context(game, seat)
                        .objectiveGain(tile, plan.moves(), plan.landings().keySet()));
        double secrets = opponentsAt(game, seat, tile).stream()
                .mapToDouble(opponent -> actionSecretBonus(
                        game,
                        seat,
                        tile,
                        opponent,
                        plan.moves(),
                        FoWHelper.playerHasShipsInSystem(opponent, tile),
                        !plan.landings().isEmpty()))
                .max()
                .orElse(0);
        return objectives + secrets;
    }

    public static List<Player> opponentsAt(Game game, Player seat, Tile tile) {
        Set<String> planets =
                tile.getPlanetUnitHolders().stream().map(Planet::getName).collect(Collectors.toSet());
        return game.getRealPlayers().stream()
                .filter(player -> player != seat)
                .filter(player -> FoWHelper.playerHasUnitsInSystem(player, tile)
                        || player.getPlanets().stream().anyMatch(planets::contains))
                .toList();
    }

    public static Optional<TacticalPlan> forTarget(Game game, Player seat, String target) {
        try (Thinking.Span ignored = Thinking.enter("tactical.target")) {
            Tile tile = game.getTileByPosition(target);
            if (tile == null) return Optional.empty();
            return bestFor(new Context(game, seat), tile).filter(plan -> !offLimits(game, seat, plan));
        }
    }

    private static Optional<TacticalPlan> bestFor(Context context, Tile tile) {
        if (!MovementGraph.canEnter(context.game, context.seat, tile)) return Optional.empty();
        List<TacticalPlan> plans = new ArrayList<>();
        moving(context, tile, "tactical.for.expansion", () -> context.expansionPlan(tile))
                .ifPresent(plans::add);
        moving(context, tile, "tactical.for.attack", () -> attack(context, tile))
                .ifPresent(plans::add);
        timed("tactical.for.cannonRaid", () -> cannonRaid(context, tile)).ifPresent(plans::add);
        timed("tactical.for.produce", () -> produce(context, tile)).ifPresent(plans::add);
        moving(context, tile, "tactical.for.position", () -> position(context, tile))
                .ifPresent(plans::add);
        moving(context, tile, "tactical.for.screen", () -> screen(context, tile))
                .ifPresent(plans::add);
        moving(context, tile, "tactical.for.advance", () -> advance(context, tile))
                .ifPresent(plans::add);
        moving(context, tile, "tactical.for.pickup", () -> pickup(context, tile))
                .ifPresent(plans::add);
        moving(context, tile, "tactical.for.defend", () -> defend(context, tile))
                .ifPresent(plans::add);
        moving(context, tile, "tactical.for.garrison", () -> garrison(context, tile))
                .ifPresent(plans::add);
        return plans.stream()
                .map(plan -> plan.withScore(PlayAreaNotes.adjustedScore(context.game, context.seat, tile, plan)
                        + SetupHint.bonusFor(context.hints, plan)))
                .max(Comparator.comparingDouble(
                        plan -> riftPriced(context, plan).score()))
                .map(plan -> timed("tactical.for.fighters", () -> Optional.of(withFighters(context, tile, plan)))
                        .orElse(plan))
                .map(plan -> massedAtMecatol(context, tile, plan))
                .map(plan -> riftPriced(context, plan));
    }

    public static int shipsReaching(Game game, Player seat, Tile target) {
        Set<String> origins = new Context(game, seat)
                .origins().stream().map(Tile::getPosition).collect(Collectors.toSet());
        int fleet = origins.stream()
                .map(game::getTileByPosition)
                .mapToInt(origin -> BoardView.nonFighterShips(BoardView.space(origin), seat))
                .sum();
        return MoveBudget.shipsWithin(
                        game,
                        seat,
                        target,
                        Journey.thisAction(),
                        origin -> origins.contains(origin.getPosition()),
                        type -> cost(seat, type),
                        fleet)
                .values()
                .stream()
                .mapToInt(TacticalPlanner::nonFighterCount)
                .sum();
    }

    private static TacticalPlan massedAtMecatol(Context context, Tile target, TacticalPlan plan) {
        Player seat = context.seat;
        boolean assault = FleetLimit.heroLiftsLimit(seat)
                && target == context.game.getMecatolTile()
                && !seat.controlsMecatol(true)
                && (plan.kind() == Kind.EXPAND || plan.kind() == Kind.ATTACK);
        if (!assault) return plan;
        List<UnitMove> reserved = reservedForScoring(context, target);
        List<UnitMove> moves = new ArrayList<>(plan.moves());
        for (Tile origin : context.origins()) {
            if (origin == target) continue;
            massFrom(context, origin, target, plan.moves(), reserved).ifPresent(legal -> {
                List<UnitMove> massed = new ArrayList<>(moves);
                massed.removeIf(move -> move.origin().equals(origin.getPosition()));
                massed.addAll(legal);
                if (!context.withinMoveBoosts(target, massed)) return;
                if (riftPricedScore(context, target, massed, plan.score())
                        < riftPricedScore(context, target, moves, plan.score()) - 1e-9) {
                    return;
                }
                moves.clear();
                moves.addAll(massed);
            });
        }
        return new TacticalPlan(plan.kind(), plan.target(), merge(moves), plan.landings(), plan.score());
    }

    private static Optional<List<UnitMove>> massFrom(
            Context context, Tile origin, Tile target, List<UnitMove> planned, List<UnitMove> reserved) {
        Player seat = context.seat;
        UnitHolder space = BoardView.space(origin);
        List<UnitMove> here = new ArrayList<>(movesFrom(origin, planned));
        List<UnitMove> held = movesFrom(origin, reserved);
        for (UnitType type : BoardView.MOVING_SHIPS) {
            int spare = BoardView.count(space, seat, type) - countOf(here, type) - countOf(held, type);
            if (spare > 0 && context.linkedReaches(origin, target, type)) {
                here.add(new UnitMove(origin.getPosition(), BoardView.SPACE, type, spare));
            }
        }
        List<UnitMove> group = merge(here);
        if (!context.carriesItsOwnSpeed(origin, target, group)) return Optional.empty();
        return legalMoves(context, origin, target, group, true);
    }

    private static List<UnitMove> reservedForScoring(Context context, Tile target) {
        return context.game.getTileMap().values().stream()
                .filter(tile -> tile != target && activatable(context.game, context.seat, tile))
                .map(tile -> bestFor(context, tile))
                .flatMap(Optional::stream)
                .filter(plan -> scoringValue(context.game, context.seat, plan) > 0)
                .max(Comparator.comparingDouble(TacticalPlan::score))
                .map(TacticalPlan::moves)
                .orElse(List.of());
    }

    private static Optional<TacticalPlan> moving(
            Context context, Tile tile, String span, Supplier<Optional<TacticalPlan>> plan) {
        if (context.unreachable(tile)) {
            try (Thinking.Span ignored = Thinking.enter("tactical.for.skipped")) {
                return Optional.empty();
            }
        }
        return timed(span, plan).filter(found -> context.withinMoveBoosts(tile, found.moves()));
    }

    private static Optional<TacticalPlan> timed(String span, Supplier<Optional<TacticalPlan>> plan) {
        try (Thinking.Span ignored = Thinking.enter(span)) {
            return plan.get();
        }
    }

    private static Optional<TacticalPlan> garrison(Context context, Tile tile) {
        if (BoardView.hasEnemyUnits(context.game, context.seat, tile)) return Optional.empty();
        List<TacticalPlan> plans = new ArrayList<>();
        occupy(context, tile).ifPresent(plans::add);
        mechanize(context, tile).ifPresent(plans::add);
        return plans.stream().max(Comparator.comparingDouble(TacticalPlan::score));
    }

    private static Optional<TacticalPlan> occupy(Context context, Tile tile) {
        Player seat = context.seat;
        if (!context.campaign().holdsFringe()) return Optional.empty();
        Optional<Planet> fringe = fringeIn(context, tile);
        if (fringe.isEmpty()) return Optional.empty();
        Planet planet = fringe.get();
        return bestGarrison(
                        context,
                        tile,
                        origin -> availableGroundForces(context.game, seat, origin, context.defense(), List.of()),
                        arriving -> Map.of(planet.getName(), BoardView.groundForces(planet, seat) + arriving))
                .map(plan -> withFringePull(context, planet, plan));
    }

    private static Optional<Planet> fringeIn(Context context, Tile tile) {
        Player seat = context.seat;
        Optional<Planet> anchor = context.campaign().anchor();
        if (anchor.isEmpty()) return Optional.empty();
        return ownedPlanets(seat, tile)
                .filter(planet -> planet.getName().equals(anchor.get().getName()))
                .findFirst();
    }

    private static TacticalPlan withFringePull(Context context, Planet planet, TacticalPlan plan) {
        int arriving = plan.landings().getOrDefault(planet.getName(), 0) - BoardView.groundForces(planet, context.seat);
        return new TacticalPlan(
                plan.kind(),
                plan.target(),
                plan.moves(),
                plan.landings(),
                plan.score() + context.campaign().ferryPull(planet, arriving));
    }

    private static Optional<TacticalPlan> mechanize(Context context, Tile tile) {
        Player seat = context.seat;
        if (!context.campaign().holdsMechanize()) return Optional.empty();
        List<Planet> withoutMechs = ownedPlanets(seat, tile)
                .filter(planet -> context.campaign().bareTargets().contains(planet))
                .toList();
        if (withoutMechs.isEmpty()) return Optional.empty();
        return bestGarrison(
                context,
                tile,
                origin -> take(spareMechs(context, origin), withoutMechs.size()),
                arriving -> oneEach(seat, withoutMechs.subList(0, Math.min(arriving, withoutMechs.size()))));
    }

    private static List<UnitMove> spareMechs(Context context, Tile origin) {
        return spareMechs(context.game, context.seat, origin, context.defense());
    }

    static List<UnitMove> spareMechs(Game game, Player seat, Tile origin, DefenseOutlook defense) {
        List<UnitMove> spare = new ArrayList<>();
        for (UnitMove move : ofType(availableGroundForces(game, seat, origin, defense, List.of()), UnitType.Mech)) {
            UnitHolder holder = origin.getUnitHolders().get(move.holder());
            boolean leavesItBare = !BoardView.SPACE.equals(move.holder())
                    && holder != null
                    && BoardView.count(holder, seat, UnitType.Mech) <= move.count();
            addMove(spare, move.origin(), move.holder(), UnitType.Mech, move.count() - (leavesItBare ? 1 : 0));
        }
        return spare;
    }

    private static Map<String, Integer> oneEach(Player seat, List<Planet> planets) {
        Map<String, Integer> landings = new LinkedHashMap<>();
        for (Planet planet : planets) landings.put(planet.getName(), BoardView.groundForces(planet, seat) + 1);
        return landings;
    }

    private static Stream<Planet> ownedPlanets(Player seat, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> seat.getPlanets().contains(planet.getName()));
    }

    private static Optional<TacticalPlan> bestGarrison(
            Context context,
            Tile tile,
            Function<Tile, List<UnitMove>> cargoAt,
            Function<Integer, Map<String, Integer>> landingsFor) {
        TacticalPlan best = null;
        for (Tile origin : context.origins()) {
            if (origin == tile) continue;
            Optional<TacticalPlan> plan = garrisonFrom(context, tile, origin, cargoAt.apply(origin), landingsFor);
            if (plan.isPresent() && (best == null || plan.get().score() > best.score())) best = plan.get();
        }
        return Optional.ofNullable(best);
    }

    private static Optional<TacticalPlan> garrisonFrom(
            Context context,
            Tile tile,
            Tile origin,
            List<UnitMove> groundForces,
            Function<Integer, Map<String, Integer>> landingsFor) {
        Player seat = context.seat;
        int available = unitCount(groundForces);
        if (available == 0) return Optional.empty();
        List<UnitMove> transports = transports(context, origin, tile, available);
        if (transports.isEmpty()) return Optional.empty();
        List<UnitMove> cargo = take(groundForces, Math.min(available, capacityOf(seat, transports)));
        Optional<List<UnitMove>> legal = loadedMoves(context, origin, tile, transports, cargo);
        if (legal.isEmpty()) return Optional.empty();
        Map<String, Integer> landings = landingsFor.apply(unitCount(cargo));
        double gain = context.objectiveGain(tile, legal.get(), landings.keySet());
        if (gain <= 0) return Optional.empty();
        double score = gain
                - DISTANCE_COST
                        * context.distance(origin, tile, transports.getFirst().type())
                - GROUP_MOVE_COST * (movedNonFighterShips(transports) - 1)
                - context.defense().leaveCost(origin, legal.get());
        return Optional.of(new TacticalPlan(Kind.GARRISON, tile.getPosition(), legal.get(), landings, score));
    }

    private static Optional<TacticalPlan> expand(Context context, Tile tile) {
        Game game = context.game;
        Player seat = context.seat;
        if (BoardView.hasEnemyUnits(game, seat, tile)) return Optional.empty();
        List<Planet> free = tile.getPlanetUnitHolders().stream()
                .filter(planet -> BoardView.controller(game, planet.getName()) == null)
                .filter(planet -> !BoardView.hasCustodians(planet) || context.canPayCustodians())
                .sorted(IconStake.claimOrder(game, seat))
                .toList();
        if (free.isEmpty()) return Optional.empty();
        TacticalPlan best = landInPlace(context, tile, free)
                .flatMap(found -> afterCannon(context, tile, found))
                .orElse(null);
        for (Tile origin : context.origins()) {
            if (origin == tile) continue;
            Optional<TacticalPlan> plan = expandFrom(context, tile, origin, free)
                    .map(found -> withCommanderLandings(context, tile, found, free))
                    .flatMap(found -> afterCannon(context, tile, found));
            if (plan.isPresent() && riftPricedBetter(context, plan.get(), best)) best = plan.get();
        }
        return Optional.ofNullable(best);
    }

    private static Optional<TacticalPlan> landInPlace(Context context, Tile tile, List<Planet> free) {
        Player seat = context.seat;
        UnitHolder space = BoardView.space(tile);
        List<UnitMove> groundForces = new ArrayList<>();
        addMove(
                groundForces,
                tile.getPosition(),
                BoardView.SPACE,
                UnitType.Infantry,
                BoardView.count(space, seat, UnitType.Infantry));
        addMove(
                groundForces,
                tile.getPosition(),
                BoardView.SPACE,
                UnitType.Mech,
                BoardView.count(space, seat, UnitType.Mech));
        groundForces.addAll(context.commanderMoves(tile));
        int landed = Math.min(unitCount(groundForces), free.size());
        if (landed == 0) return Optional.empty();
        List<Planet> targets = free.subList(0, landed);
        List<UnitMove> landing = take(mechsFirstForHazardousPlanets(context.seat, groundForces, targets), landed);
        Map<Planet, int[]> forces =
                distribute(context.seat, targets, countOf(landing, UnitType.Infantry), countOf(landing, UnitType.Mech));
        Map<String, Integer> landings = new LinkedHashMap<>();
        double value = 0;
        for (Planet planet : targets) {
            int[] split = forces.get(planet);
            landings.put(planet.getName(), split[INFANTRY] + split[MECH]);
            value += BoardView.planetValue(planet)
                    + planetTempo(context.game)
                    + context.exploreValue(tile, planet, split[INFANTRY], split[MECH]);
            if (BoardView.hasCustodians(planet)) value += context.custodiansValue(tile);
            if (isMecatol(context.game, planet)) {
                value += context.mecatolTakeValue() + context.mecatolCash();
            }
            value += context.expansionZoneBonus(tile);
        }
        value += context.objectiveGain(tile, List.of(), landings.keySet());
        return Optional.of(new TacticalPlan(Kind.EXPAND, tile.getPosition(), List.of(), landings, value));
    }

    private static Optional<TacticalPlan> expandFrom(Context context, Tile tile, Tile origin, List<Planet> free) {
        Optional<TacticalPlan> first = expandFrom(context, tile, origin, free, List.of());
        return secondPass(context, origin, first, leaving -> expandFrom(context, tile, origin, free, leaving));
    }

    private static Optional<TacticalPlan> expandFrom(
            Context context, Tile tile, Tile origin, List<Planet> free, List<UnitMove> shipsLeaving) {
        Player seat = context.seat;
        List<UnitMove> groundForces =
                availableGroundForces(context.game, seat, origin, context.defense(), shipsLeaving);
        int available = unitCount(groundForces);
        if (available == 0) return Optional.empty();
        int hazardous = (int) free.stream().filter(TacticalPlanner::isHazardous).count();
        List<UnitMove> transports = transports(context, origin, tile, Math.min(available, free.size() + hazardous));
        if (transports.isEmpty()) return Optional.empty();
        int capacity = capacityOf(seat, transports);
        int forward = context.forwardNeed(tile, transports.getFirst().type());
        int reserved = context.reservedForOtherTransports(origin, tile, transports);
        int landed = Math.min(Math.min(capacity, available), free.size());
        int loadable = Math.max(landed, Math.min(capacity, available - reserved));
        boolean approaching = context.approaches(tile);
        if (approaching) loadable = Math.max(loadable, Math.min(landed + 1, Math.min(capacity, available - reserved)));
        List<Planet> targets = free.subList(0, landed);
        List<UnitMove> ordered = mechsFirstForHazardousPlanets(context.seat, groundForces, targets);
        List<UnitMove> cargo = take(ordered, loadable);
        Optional<List<UnitMove>> legal = loadedMoves(context, origin, tile, transports, cargo);
        if (legal.isEmpty()) {
            cargo = take(ordered, landed);
            legal = loadedMoves(context, origin, tile, transports, cargo);
        }
        if (legal.isEmpty()) return Optional.empty();
        Map<Planet, int[]> forces =
                distribute(context.seat, targets, countOf(cargo, UnitType.Infantry), countOf(cargo, UnitType.Mech));
        Map<String, Integer> landings = new LinkedHashMap<>();
        for (Planet planet : targets) {
            int[] landing = forces.get(planet);
            landings.put(planet.getName(), landing[INFANTRY] + landing[MECH]);
        }
        double value = landingValue(context, tile, targets, forces);
        int spareForces = unitCount(cargo) - landed;
        double approach = approaching && spareForces > 0 ? APPROACH_SHARE * context.approachGain(tile, legal.get()) : 0;
        if (approach > 0) spareForces--;
        value += approach;
        value += context.offense()
                .expansionImperial(tile, targets, defendersAfterExpanding(context, tile, transports, forces));
        value += FORWARD_GROUND_FORCE_VALUE * Math.min(spareForces, forward);
        value += FIGHTER_ESCORT_VALUE * countOf(legal.get(), UnitType.Fighter);
        value += context.objectiveGain(tile, legal.get(), landings.keySet());
        double score = value
                - DISTANCE_COST
                        * context.distance(origin, tile, transports.getFirst().type())
                - GROUP_MOVE_COST * (movedNonFighterShips(transports) - 1)
                - context.defense().leaveCost(origin, legal.get())
                - EXPAND_EXPOSURE_SHARE * context.exposure(tile, legal.get(), landedFrom(tile, forces))
                + forwardPositionGain(
                        context, origin, tile, transports.getFirst().type());
        TacticalPlan plan = new TacticalPlan(Kind.EXPAND, tile.getPosition(), legal.get(), landings, score);
        return Optional.of(withFollowers(context, tile, plan));
    }

    private static double landingValue(Context context, Tile tile, List<Planet> targets, Map<Planet, int[]> forces) {
        double value = 0;
        for (Planet planet : targets) {
            int[] landing = forces.get(planet);
            value += BoardView.planetValue(planet)
                    + planetTempo(context.game)
                    + context.exploreValue(tile, planet, landing[INFANTRY], landing[MECH]);
            if (BoardView.hasCustodians(planet)) value += context.custodiansValue(tile);
            if (isMecatol(context.game, planet)) value += context.mecatolTakeValue();
            value += context.expansionZoneBonus(tile);
        }
        return value;
    }

    private static List<Planet> landingTargets(Context context, Tile tile) {
        return freePlanetsIn(context, tile).stream()
                .filter(planet -> !BoardView.enemyGroundForcesOn(context.game, context.seat, planet))
                .filter(planet -> !BoardView.enemyStructuresOn(context.game, context.seat, planet))
                .sorted(IconStake.claimOrder(context.game, context.seat))
                .toList();
    }

    private static TacticalPlan withLandings(Context context, Tile tile, TacticalPlan plan) {
        return withFighters(context, tile, withGroundLandings(context, tile, plan));
    }

    private static TacticalPlan withFighters(Context context, Tile tile, TacticalPlan plan) {
        TacticalPlan best = plan;
        for (Tile origin : originsOf(context, plan.moves())) {
            best = withFightersFrom(context, tile, origin, best);
        }
        return best;
    }

    private static TacticalPlan withFightersFrom(Context context, Tile tile, Tile origin, TacticalPlan plan) {
        List<UnitMove> leaving = movesFrom(origin, plan.moves());
        int spare = capacityOf(context.seat, shipsIn(leaving)) - cargoIn(leaving);
        int fighters = Math.min(spare, escortFighters(context, origin, leaving) - countOf(leaving, UnitType.Fighter));
        if (fighters <= 0) return plan;
        UnitMove escort = new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, fighters);
        Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, concat(leaving, List.of(escort)));
        if (legal.isEmpty()) return plan;
        List<UnitMove> moves = new ArrayList<>(plan.moves());
        moves.removeIf(move -> move.origin().equals(origin.getPosition()));
        moves.addAll(legal.get());
        moves = merge(moves);
        double carried = countOf(moves, UnitType.Fighter) - countOf(plan.moves(), UnitType.Fighter);
        double objectiveDelta = context.objectiveGain(
                        tile, moves, plan.landings().keySet())
                - context.objectiveGain(tile, plan.moves(), plan.landings().keySet());
        double score = plan.score()
                + escortValue(FIGHTER_ESCORT_VALUE * carried, objectiveDelta)
                - leaveCosts(context, moves)
                + leaveCosts(context, plan.moves());
        if (score <= plan.score()) return plan;
        return new TacticalPlan(plan.kind(), plan.target(), moves, plan.landings(), score);
    }

    private static double escortValue(double escort, double objectiveDelta) {
        return objectiveDelta < 0 ? escort + objectiveDelta : Math.max(escort, objectiveDelta);
    }

    private static TacticalPlan withGroundLandings(Context context, Tile tile, TacticalPlan plan) {
        if (!plan.landings().isEmpty() || !movesAHauler(context, plan.moves())) return plan;
        List<Planet> free = landingTargets(context, tile);
        if (free.isEmpty() || BoardView.hasEnemyShips(context.game, context.seat, tile)) return plan;
        TacticalPlan best = plan;
        for (Tile origin : originsOf(context, plan.moves())) {
            TacticalPlan loaded = loadedFrom(context, tile, origin, free, plan);
            if (loaded.score() > best.score()) best = loaded;
        }
        return best;
    }

    private static boolean movesAHauler(Context context, List<UnitMove> moves) {
        return shipsIn(moves).stream().anyMatch(move -> BoardView.capacity(context.seat, move.type()) > 0);
    }

    private static TacticalPlan loadedFrom(
            Context context, Tile tile, Tile origin, List<Planet> free, TacticalPlan plan) {
        Player seat = context.seat;
        List<UnitMove> leaving = movesFrom(origin, plan.moves());
        int spare = capacityOf(seat, shipsIn(leaving)) - cargoIn(leaving);
        int aboard = unitCount(groundIn(leaving));
        List<UnitMove> onPlanets =
                availableGroundForces(context.game, seat, origin, context.defense(), shipsIn(leaving)).stream()
                        .filter(move -> !BoardView.SPACE.equals(move.holder()))
                        .toList();
        onPlanets = mechsFirstForHazardousPlanets(context.seat, onPlanets, free);
        int room = Math.min(Math.min(spare, unitCount(onPlanets)), free.size() - aboard);
        if (room <= 0 && aboard == 0) return plan;
        TacticalPlan best = plan;
        for (int added = Math.max(room, 0); added >= (aboard == 0 ? 1 : 0); added--) {
            Optional<TacticalPlan> loaded = loadedPlan(context, tile, origin, free, plan, take(onPlanets, added));
            if (loaded.isPresent() && loaded.get().score() > best.score()) best = loaded.get();
        }
        return best;
    }

    private static Optional<TacticalPlan> loadedPlan(
            Context context, Tile tile, Tile origin, List<Planet> free, TacticalPlan plan, List<UnitMove> cargo) {
        List<UnitMove> fromOrigin = concat(movesFrom(origin, plan.moves()), cargo);
        Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, fromOrigin);
        if (legal.isEmpty()) return Optional.empty();
        List<UnitMove> moves = new ArrayList<>(plan.moves());
        moves.removeIf(move -> move.origin().equals(origin.getPosition()));
        moves.addAll(legal.get());
        moves = merge(moves);
        List<UnitMove> ground = groundIn(legal.get());
        int landed = Math.min(unitCount(ground), free.size());
        List<Planet> targets = free.subList(0, landed);
        List<UnitMove> ordered = take(mechsFirstForHazardousPlanets(context.seat, ground, targets), landed);
        Map<Planet, int[]> forces =
                distribute(context.seat, targets, countOf(ordered, UnitType.Infantry), countOf(ordered, UnitType.Mech));
        Map<String, Integer> landings = new LinkedHashMap<>();
        forces.forEach((planet, landing) -> landings.put(planet.getName(), landing[INFANTRY] + landing[MECH]));
        double score = plan.score()
                + landingValue(context, tile, targets, forces)
                + context.objectiveGain(tile, moves, landings.keySet())
                - context.objectiveGain(tile, plan.moves(), List.of())
                - leaveCosts(context, moves)
                + leaveCosts(context, plan.moves())
                + CapacityUse.emptyHaulerPenalty(context.seat, plan.moves())
                - CapacityUse.emptyHaulerPenalty(context.seat, moves)
                - EXPAND_EXPOSURE_SHARE
                        * Math.max(
                                0,
                                context.exposure(tile, moves, landedFrom(tile, forces))
                                        - context.exposure(tile, plan.moves(), List.of()));
        return Optional.of(new TacticalPlan(Kind.EXPAND, tile.getPosition(), moves, landings, score));
    }

    private static double leaveCosts(Context context, List<UnitMove> moves) {
        return originsOf(context, moves).stream()
                .mapToDouble(origin -> context.defense().leaveCost(origin, moves))
                .sum();
    }

    private static TacticalPlan withCommanderLandings(
            Context context, Tile tile, TacticalPlan plan, List<Planet> free) {
        List<Planet> uncovered = free.stream()
                .filter(planet -> !plan.landings().containsKey(planet.getName()))
                .limit(context.commanderPulls(tile).size())
                .toList();
        if (uncovered.isEmpty()) return plan;
        Map<String, Integer> landings = new LinkedHashMap<>(plan.landings());
        double value = plan.score()
                - context.objectiveGain(tile, plan.moves(), plan.landings().keySet());
        for (Planet planet : uncovered) {
            landings.put(planet.getName(), 1);
            value += BoardView.planetValue(planet)
                    + planetTempo(context.game)
                    + context.exploreValue(tile, planet, 1, 0)
                    + context.expansionZoneBonus(tile);
        }
        value += context.objectiveGain(tile, plan.moves(), landings.keySet());
        return new TacticalPlan(plan.kind(), plan.target(), plan.moves(), landings, value);
    }

    private static List<UnitMove> landedFrom(Tile tile, Map<Planet, int[]> forces) {
        int infantry =
                forces.values().stream().mapToInt(landing -> landing[INFANTRY]).sum();
        int mechs = forces.values().stream().mapToInt(landing -> landing[MECH]).sum();
        List<UnitMove> landed = new ArrayList<>();
        addMove(landed, tile.getPosition(), BoardView.SPACE, UnitType.Infantry, infantry);
        addMove(landed, tile.getPosition(), BoardView.SPACE, UnitType.Mech, mechs);
        return landed;
    }

    private static Defenders defendersAfterExpanding(
            Context context, Tile tile, List<UnitMove> transports, Map<Planet, int[]> forces) {
        Defenders ours = context.defense().defendersAt(tile);
        for (UnitMove transport : transports) ours = ours.plusShips(transport.type(), transport.count(), 0);
        for (Map.Entry<Planet, int[]> landing : forces.entrySet()) {
            ours = ours.plusGround(landing.getKey().getName(), UnitType.Infantry, landing.getValue()[INFANTRY]);
            ours = ours.plusGround(landing.getKey().getName(), UnitType.Mech, landing.getValue()[MECH]);
        }
        return ours;
    }

    private static List<UnitMove> transports(Context context, Tile origin, Tile tile, int wanted) {
        Player seat = context.seat;
        UnitHolder space = BoardView.space(origin);
        List<UnitMove> transports = new ArrayList<>();
        int capacity = 0;
        for (UnitType type : transportOrder(context, origin, tile, wanted)) {
            int ships = hullsAt(space, seat, type);
            int taken = 0;
            while (taken < ships
                    && (capacity == 0 || capacity < wanted)
                    && context.withinMoveBoosts(
                            tile,
                            concat(
                                    transports,
                                    List.of(new UnitMove(origin.getPosition(), BoardView.SPACE, type, taken + 1))))) {
                taken++;
                capacity += BoardView.capacity(seat, type);
            }
            if (taken > 0) transports.add(new UnitMove(origin.getPosition(), BoardView.SPACE, type, taken));
        }
        return transports;
    }

    private static List<UnitType> transportOrder(Context context, Tile origin, Tile tile, int wanted) {
        Player seat = context.seat;
        List<UnitType> usable = transportPreference(seat).stream()
                .filter(type ->
                        BoardView.capacity(seat, type) > 0 && context.reachesWithGravityDrive(origin, tile, type))
                .toList();
        if (!CapacityUse.on(seat)) return usable;
        UnitHolder space = BoardView.space(origin);
        return usable.stream()
                .sorted(Comparator.comparingInt(type -> hullsToCarryAlone(seat, space, type, wanted)))
                .toList();
    }

    private static int hullsToCarryAlone(Player seat, UnitHolder space, UnitType type, int wanted) {
        int capacity = BoardView.capacity(seat, type);
        int hulls = Math.max(1, (wanted + capacity - 1) / capacity);
        return hulls <= hullsAt(space, seat, type) ? hulls : Integer.MAX_VALUE;
    }

    private static List<UnitMove> mechsFirstForHazardousPlanets(
            Player seat, List<UnitMove> forces, List<Planet> targets) {
        long hazardous = mechanizes(seat)
                ? targets.size()
                : targets.stream().filter(TacticalPlanner::isHazardous).count();
        List<UnitMove> mechs = ofType(forces, UnitType.Mech);
        int forHazardous = (int) Math.min(hazardous, unitCount(mechs));
        List<UnitMove> ordered = new ArrayList<>(take(mechs, forHazardous));
        ordered.addAll(ofType(forces, UnitType.Infantry));
        ordered.addAll(skip(mechs, forHazardous));
        return ordered;
    }

    private static List<UnitMove> ofType(List<UnitMove> moves, UnitType type) {
        return moves.stream().filter(move -> move.type() == type).toList();
    }

    private static int countOf(List<UnitMove> moves, UnitType type) {
        return unitCount(ofType(moves, type));
    }

    private static boolean isHazardous(Planet planet) {
        return planet.getPlanetTypes().contains(HAZARDOUS);
    }

    private static Map<Planet, int[]> distribute(Player seat, List<Planet> targets, int infantry, int mechs) {
        Map<Planet, int[]> forces = new LinkedHashMap<>();
        targets.forEach(planet -> forces.put(planet, new int[2]));
        int[] left = {infantry, mechs};
        boolean mechanize = mechanizes(seat);
        for (Planet planet : targets) {
            if (mechanize || isHazardous(planet)) give(forces.get(planet), left, MECH);
        }
        for (Planet planet : targets) {
            if (total(forces.get(planet)) == 0) giveEither(forces.get(planet), left);
        }
        for (Planet planet : targets) {
            if (isHazardous(planet) && forces.get(planet)[MECH] == 0) give(forces.get(planet), left, INFANTRY);
        }
        while (left[INFANTRY] + left[MECH] > 0) {
            for (Planet planet : targets) giveEither(forces.get(planet), left);
        }
        return forces;
    }

    private static void giveEither(int[] landing, int[] left) {
        if (left[INFANTRY] > 0) {
            give(landing, left, INFANTRY);
        } else {
            give(landing, left, MECH);
        }
    }

    private static void give(int[] landing, int[] left, int type) {
        if (left[type] <= 0) return;
        left[type]--;
        landing[type]++;
    }

    private static int total(int[] landing) {
        return landing[INFANTRY] + landing[MECH];
    }

    private static Optional<List<UnitMove>> loadedMoves(
            Context context, Tile origin, Tile tile, List<UnitMove> transports, List<UnitMove> cargo) {
        List<UnitMove> moves = new ArrayList<>(transports);
        moves.addAll(cargo);
        int spare = capacityOf(context.seat, transports) - unitCount(cargo);
        int fighters = Math.min(spare, escortFighters(context, origin, moves));
        if (fighters > 0) moves.add(new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, fighters));
        return legalMoves(context, origin, tile, moves);
    }

    private static int escortFighters(Context context, Tile origin, List<UnitMove> leaving) {
        int fighters = BoardView.count(BoardView.space(origin), context.seat, UnitType.Fighter);
        if (fighters == 0) return 0;
        List<UnitMove> all = List.of(new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, fighters));
        return countOf(context.defense().holdBack(origin, leaving, all), UnitType.Fighter);
    }

    private static Optional<TacticalPlan> secondPass(
            Context context,
            Tile origin,
            Optional<TacticalPlan> first,
            Function<List<UnitMove>, Optional<TacticalPlan>> again) {
        if (first.isEmpty()) return first;
        DefenseOutlook defense = context.defense();
        if (!defense.isGuarded(origin)
                || defense.leaveCost(origin, first.get().moves()) <= DefenseOutlook.GARRISON_TOLERANCE) {
            return first;
        }
        return better(first, again.apply(departingShips(first.get().moves())));
    }

    private static Optional<TacticalPlan> better(Optional<TacticalPlan> first, Optional<TacticalPlan> second) {
        if (second.isEmpty()) return first;
        if (first.isEmpty()) return second;
        return second.get().score() > first.get().score() ? second : first;
    }

    private static List<UnitMove> departingShips(List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> BoardView.SPACE.equals(move.holder()))
                .filter(move -> BoardView.MOVING_SHIPS.contains(move.type()) || move.type() == UnitType.Fighter)
                .toList();
    }

    private static Optional<TacticalPlan> attack(Context context, Tile tile) {
        return context.attackPlan(tile);
    }

    private static Optional<TacticalPlan> cannonRaid(Context context, Tile tile) {
        Game game = context.game;
        Player seat = context.seat;
        if (BoardView.hasOwnShips(seat, tile)
                || !CannonWipeRules.coversAShip(game, seat, tile)
                || !context.offers(tile)) {
            return Optional.empty();
        }
        Player target = CannonWipeRules.shipOwner(game, seat, tile);
        double chance = CannonWipeRules.chanceToWipe(game, seat, tile, target, Map.of());
        double secretChance = TradedSecretPoint.gainsPoints(game, seat, tile, 1) ? chance : 0;
        double score = TradedSecretPoint.share(
                                game,
                                seat,
                                tile,
                                CannonWipeRules.TURN_THEIR_FLEETS_TO_DUST,
                                secretShare(game, seat, CannonWipeRules.TURN_THEIR_FLEETS_TO_DUST))
                        * ObjectiveValue.VICTORY_POINT_VALUE
                        * secretChance
                + chance * (target.isNeutral() ? 0 : BoardView.shipCost(BoardView.space(tile), target));
        if (score < Math.max(MIN_SCORE, CardValueScale.HELD_TOKEN)) return Optional.empty();
        return Optional.of(new TacticalPlan(Kind.RAID, tile.getPosition(), List.of(), Map.of(), score));
    }

    private static Optional<TacticalPlan> bestAttack(Context context, Tile tile) {
        Player opponent = singleOpponent(context.game, context.seat, tile);
        if (opponent == null) return SharedSystemAttack.best(context, tile);
        return finalPlan(context, tile, candidatePool(context, tile, opponent));
    }

    static List<Candidate> candidatePool(Context context, Tile tile, Player opponent) {
        List<Candidate> pool = new ArrayList<>();
        for (Tile origin : context.origins()) {
            if (origin != tile) pool.addAll(candidatesFrom(context, tile, origin, opponent));
        }
        List<Part> transports = skipsStyxTake(context, opponent, tile) ? List.of() : transportParts(context, tile);
        pool.addAll(combinations(context, tile, opponent, pool, transports));
        commanderOnly(context, tile, opponent).ifPresent(pool::add);
        return pool;
    }

    private static Optional<Candidate> commanderOnly(Context context, Tile tile, Player opponent) {
        if (BoardView.hasEnemyShips(context.game, context.seat, tile)) return Optional.empty();
        if (context.commanderPulls(tile).isEmpty()
                && waitingGround(context, tile, opponent).isEmpty()) {
            return Optional.empty();
        }
        return candidate(context, tile, opponent, List.of(), false, null);
    }

    private static List<Candidate> combinations(
            Context context, Tile tile, Player opponent, List<Candidate> singles, List<Part> transports) {
        Map<Tile, Candidate> bestPerOrigin = new LinkedHashMap<>();
        for (Candidate single : singles) {
            Tile origin = single.parts().getFirst().origin();
            Candidate known = bestPerOrigin.get(origin);
            if (known == null || context.pricedQuick(tile, single) > context.pricedQuick(tile, known)) {
                bestPerOrigin.put(origin, single);
            }
        }
        if (bestPerOrigin.isEmpty()) return List.of();
        Candidate start = bestPerOrigin.values().stream()
                .max(Comparator.comparingDouble(found -> context.pricedQuick(tile, found)))
                .orElseThrow();
        List<Candidate> others = bestPerOrigin.values().stream()
                .filter(found -> found != start)
                .sorted(Comparator.comparingDouble((Candidate found) -> fleetCost(context.seat, found.moves()))
                        .reversed())
                .toList();
        List<Candidate> combined = new ArrayList<>();
        boolean resplits = poolsMoveBoosts(context.game, context.seat);
        List<Part> originals = new ArrayList<>(start.parts());
        Candidate current = start;
        for (Candidate next : others) {
            if (current.parts().size() >= MAX_ORIGINS) break;
            List<Part> parts = new ArrayList<>(current.parts());
            parts.addAll(next.parts());
            boolean heldBack = current.heldBack() || next.heldBack();
            Optional<Candidate> merged = merged(context, tile, opponent, parts, transports, heldBack);
            if (merged.isEmpty() && resplits && failsMoveBoosts(context, tile, parts, transports)) {
                merged = resplit(context, tile, opponent, originals, next, transports, heldBack);
            }
            if (merged.isEmpty() || context.pricedQuick(tile, merged.get()) <= context.pricedQuick(tile, current))
                continue;
            combined.add(merged.get());
            current = merged.get();
            originals.addAll(next.parts());
        }
        List<Candidate> bases = current == start ? List.of(start) : List.of(start, current);
        for (Candidate base : bases) {
            for (Part transport : transports) {
                if (base.parts().size() >= MAX_ORIGINS) break;
                if (base.parts().stream().anyMatch(part -> part.origin() == transport.origin())) continue;
                List<Part> parts = new ArrayList<>(base.parts());
                parts.add(transport);
                merged(context, tile, opponent, parts, transports, base.heldBack())
                        .ifPresent(combined::add);
            }
        }
        return combined;
    }

    private static Optional<Candidate> merged(
            Context context, Tile tile, Player opponent, List<Part> parts, List<Part> transports, boolean heldBack) {
        List<Part> fitted = fitToSupply(context, tile, parts, transports);
        if (fitted.isEmpty() || !context.withinMoveBoosts(tile, departingShipsOf(fitted))) return Optional.empty();
        return candidate(context, tile, opponent, fitted, heldBack, null);
    }

    public static boolean poolsMoveBoosts(Game game, Player seat) {
        return AiExperiments.enabled(DecidingSeat.orSelf(game, seat), AiExperiments.Experiment.POOLED_BOOST_RESPLIT);
    }

    private static boolean failsMoveBoosts(Context context, Tile tile, List<Part> parts, List<Part> transports) {
        if (!context.withinMoveBoosts(tile, departingShipsOf(parts))) return true;
        List<Part> fitted = fitToSupply(context, tile, parts, transports);
        return !fitted.isEmpty() && !context.withinMoveBoosts(tile, departingShipsOf(fitted));
    }

    private static Optional<Candidate> resplit(
            Context context,
            Tile tile,
            Player opponent,
            List<Part> originals,
            Candidate next,
            List<Part> transports,
            boolean heldBack) {
        if (originals.size() >= MAX_ORIGINS) return Optional.empty();
        List<Part> union = new ArrayList<>(originals);
        union.addAll(next.parts());
        List<Part> pooled = pooled(context, tile, union);
        Tile added = next.parts().getFirst().origin();
        if (pooled.size() < 2 || pooled.stream().noneMatch(part -> part.origin() == added)) return Optional.empty();
        return merged(context, tile, opponent, pooled, transports, heldBack);
    }

    static List<Part> pooled(Context context, Tile tile, List<Part> parts) {
        Player seat = context.seat;
        Map<String, Map<UnitType, Integer>> available = new LinkedHashMap<>();
        boolean fightersFly = FighterWings.flies(context.game, seat);
        int cargo = 0;
        for (Part part : parts) {
            Map<UnitType, Integer> ships = countsOf(shipsIn(part.departure().ships()));
            int fighters = countOf(part.departure().ships(), UnitType.Fighter);
            if (fighters > 0 && fightersFly) ships.put(UnitType.Fighter, fighters);
            if (!ships.isEmpty()) available.put(part.origin().getPosition(), ships);
            cargo += count(part.departure().cargo());
        }
        int room = FleetLimit.ships(seat) - nonFighterCount(BoardView.ships(BoardView.space(tile), seat));
        Map<String, Map<UnitType, Integer>> allotted =
                context.arriving(tile, available, room, strikeShipValue(context, tile, cargo));
        List<Part> shrunk = new ArrayList<>();
        for (Part part : parts) {
            Map<UnitType, Integer> ships = allotted.getOrDefault(part.origin().getPosition(), Map.of());
            shrunk(context, tile, part, ships).ifPresent(shrunk::add);
        }
        return shrunk;
    }

    private static Optional<Part> shrunk(Context context, Tile tile, Part part, Map<UnitType, Integer> allotted) {
        Player seat = context.seat;
        Tile origin = part.origin();
        List<UnitMove> warships = shipsIn(spaceMoves(origin, allotted));
        int fighters = countOf(part.departure().ships(), UnitType.Fighter);
        int flown = FighterWings.flies(context.game, seat)
                ? Math.min(fighters, allotted.getOrDefault(UnitType.Fighter, 0))
                : 0;
        if (warships.isEmpty() && flown == 0) return Optional.empty();
        int capacity = capacityOf(seat, warships);
        int escort = Math.min(fighters - flown, capacity);
        List<UnitMove> ships = new ArrayList<>(warships);
        if (escort + flown > 0) {
            ships.add(new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, escort + flown));
        }
        List<UnitMove> cargo = take(part.departure().cargo(), capacity - escort);
        if (!context.carriesItsOwnSpeed(origin, tile, ships)) return Optional.empty();
        return Optional.of(
                new Part(origin, new Departure(ships, cargo, part.departure().heldBack())));
    }

    static List<Part> fitToSupply(Context context, Tile tile, List<Part> parts, List<Part> transports) {
        List<Part> fitted = new ArrayList<>(parts);
        while (exceedsFleetAfter(context, tile, departingShipsOf(fitted))) {
            if (!droppedCheapestWarship(context, fitted, transports)) return List.of();
            fitted.removeIf(part -> part.departure().ships().isEmpty());
            if (fitted.isEmpty()) return List.of();
        }
        return fitted;
    }

    private static boolean droppedCheapestWarship(Context context, List<Part> parts, List<Part> transports) {
        Player seat = context.seat;
        int chosenPart = -1;
        UnitMove chosen = null;
        boolean chosenCarries = false;
        for (int index = 0; index < parts.size(); index++) {
            Part part = parts.get(index);
            if (transports.contains(part)) continue;
            for (UnitMove move : shipsIn(part.departure().ships())) {
                if (move.count() <= 0) continue;
                boolean carries = carriesCargo(seat, part, move);
                if (chosen == null || cheaperToDrop(seat, move, carries, chosen, chosenCarries)) {
                    chosen = move;
                    chosenPart = index;
                    chosenCarries = carries;
                }
            }
        }
        if (chosen == null) return false;
        parts.set(chosenPart, withoutOne(context, parts.get(chosenPart), chosen));
        return true;
    }

    private static boolean carriesCargo(Player seat, Part part, UnitMove move) {
        int capacity = capacityOf(seat, shipsIn(part.departure().ships()));
        return capacity - BoardView.capacity(seat, move.type())
                < count(part.departure().cargo());
    }

    private static boolean cheaperToDrop(
            Player seat, UnitMove option, boolean optionCarries, UnitMove best, boolean bestCarries) {
        if (optionCarries != bestCarries) return !optionCarries;
        boolean optionHauls = BoardView.capacity(seat, option.type()) > 0;
        boolean bestHauls = BoardView.capacity(seat, best.type()) > 0;
        if (optionHauls != bestHauls) return !optionHauls;
        return cost(seat, option.type()) < cost(seat, best.type());
    }

    private static Part withoutOne(Context context, Part part, UnitMove dropped) {
        Player seat = context.seat;
        boolean flies = FighterWings.flies(context.game, seat);
        List<UnitMove> warships = new ArrayList<>();
        for (UnitMove move : shipsIn(part.departure().ships())) {
            int count = move == dropped ? move.count() - 1 : move.count();
            if (count > 0) warships.add(new UnitMove(move.origin(), move.holder(), move.type(), count));
        }
        int fighters = countOf(part.departure().ships(), UnitType.Fighter);
        if (warships.isEmpty() && !(flies && fighters > 0)) {
            return new Part(
                    part.origin(),
                    new Departure(List.of(), List.of(), part.departure().heldBack()));
        }
        int capacity = capacityOf(seat, warships);
        List<UnitMove> ships = new ArrayList<>(warships);
        if (flies) {
            if (fighters > 0) {
                ships.add(new UnitMove(part.origin().getPosition(), BoardView.SPACE, UnitType.Fighter, fighters));
            }
            return new Part(
                    part.origin(),
                    new Departure(
                            ships,
                            take(part.departure().cargo(), capacity),
                            part.departure().heldBack()));
        }
        int carried = Math.min(fighters, capacity);
        if (carried > 0) {
            ships.add(new UnitMove(part.origin().getPosition(), BoardView.SPACE, UnitType.Fighter, carried));
        }
        List<UnitMove> cargo = take(part.departure().cargo(), capacity - carried);
        return new Part(
                part.origin(), new Departure(ships, cargo, part.departure().heldBack()));
    }

    private static List<Part> transportParts(Context context, Tile tile) {
        if (!planetsToTake(context, tile)) return List.of();
        List<Part> parts = new ArrayList<>();
        for (Tile origin : context.origins()) {
            if (origin != tile) transportPart(context, tile, origin).ifPresent(parts::add);
        }
        parts.sort(Comparator.comparingInt((Part part) -> count(part.departure().cargo()))
                .reversed());
        return parts.subList(0, Math.min(MAX_TRANSPORT_PARTS, parts.size()));
    }

    private static Optional<Part> transportPart(Context context, Tile tile, Tile origin) {
        Game game = context.game;
        Player seat = context.seat;
        UnitHolder space = BoardView.space(origin);
        Map<UnitType, Integer> haulers = stock(
                BoardView.MOVING_SHIPS,
                type -> BoardView.capacity(seat, type) > 0 ? BoardView.count(space, seat, type) : 0);
        if (haulers.isEmpty()) return Optional.empty();
        List<UnitMove> allHaulers = spaceMoves(origin, haulers);
        int waiting = unitCount(availableGroundForces(game, seat, origin, context.defense(), allHaulers));
        if (waiting <= 0) return Optional.empty();
        List<UnitMove> reaching =
                shipsIn(reachingShips(context, origin, tile, haulers, type -> BoardView.capacity(seat, type)));
        List<UnitMove> ships = cheapestCarrying(seat, reaching, waiting);
        if (ships.isEmpty()) return Optional.empty();
        List<UnitMove> cargo =
                take(availableGroundForces(game, seat, origin, context.defense(), ships), capacityOf(seat, ships));
        if (cargo.isEmpty()) return Optional.empty();
        List<UnitMove> departing = concat(ships, cargo);
        if (!context.carriesItsOwnSpeed(origin, tile, departing)) return Optional.empty();
        return legalMoves(context, origin, tile, departing)
                .map(moves -> new Part(origin, new Departure(nonGround(moves), groundIn(moves), false)));
    }

    private static List<UnitMove> nonGround(List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> !BoardView.GROUND_FORCES.contains(move.type()))
                .toList();
    }

    private static List<UnitMove> cheapestCarrying(Player seat, List<UnitMove> reaching, int wanted) {
        List<UnitMove> byValue = reaching.stream()
                .sorted(Comparator.comparingDouble(
                                (UnitMove move) -> cost(seat, move.type()) / BoardView.capacity(seat, move.type()))
                        .thenComparingDouble(move -> cost(seat, move.type())))
                .toList();
        List<UnitMove> chosen = new ArrayList<>();
        int capacity = 0;
        for (UnitMove move : byValue) {
            if (capacity >= wanted) break;
            int perShip = BoardView.capacity(seat, move.type());
            int count = Math.min(move.count(), (wanted - capacity + perShip - 1) / perShip);
            chosen.add(new UnitMove(move.origin(), move.holder(), move.type(), count));
            capacity += count * perShip;
        }
        return chosen;
    }

    static Optional<StrikeValue> explainAttack(Game game, Player seat, String position) {
        Tile tile = game.getTileByPosition(position);
        Player opponent = tile == null ? null : singleOpponent(game, seat, tile);
        if (opponent == null) return Optional.empty();
        Context context = new Context(game, seat);
        return candidatePool(context, tile, opponent).stream()
                .max(Comparator.comparingDouble(found -> found.quick().score()))
                .map(found -> context.offense().evaluate(found.strike(), found.estimate(), found.terms(), true));
    }

    record Departure(List<UnitMove> ships, List<UnitMove> cargo, boolean heldBack) {}

    record Part(Tile origin, Departure departure) {}

    private static List<UnitMove> departingShipsOf(List<Part> parts) {
        return parts.stream()
                .flatMap(part -> Stream.concat(part.departure().ships().stream(), part.departure().cargo().stream()))
                .toList();
    }

    static TacticalPlan riftPriced(Context context, TacticalPlan plan) {
        Tile target = context.game.getTileByPosition(plan.target());
        if (target == null || plan.moves().isEmpty()) return plan;
        double priced =
                riftPricedScore(context, target, plan.moves(), plan.score()) - riftParkingCost(context, target, plan);
        return priced == plan.score() ? plan : plan.withScore(priced);
    }

    private static double riftParkingCost(Context context, Tile target, TacticalPlan plan) {
        if (!pricesRiftParking(context.seat)) return 0;
        double share = riftExitShare(plan.kind());
        if (share <= 0 || !AnomalyRules.rollsLeaving(context.game, context.seat, target)) return 0;
        return GameHorizon.applyFutureBonus(
                context.game,
                context.seat,
                () -> share
                        * RiftRisk.parkingLoss(
                                context.game,
                                context.seat,
                                target,
                                departuresOf(withoutLanded(plan.moves(), plan.landings())),
                                type -> cost(context.seat, type)));
    }

    static double riftExitShare(Kind kind) {
        return switch (kind) {
            case STAGE -> STAGED_RIFT_LEAVE_SHARE;
            case POSITION, PICKUP -> PARKED_RIFT_LEAVE_SHARE;
            case ATTACK, EXPAND, DEFEND, GARRISON -> HELD_RIFT_LEAVE_SHARE;
            case RAID, PRODUCE -> 0;
        };
    }

    static List<UnitMove> withoutLanded(List<UnitMove> moves, Map<String, Integer> landings) {
        int landed = landings.values().stream().mapToInt(Integer::intValue).sum();
        if (landed <= 0) return moves;
        List<UnitMove> parked = new ArrayList<>();
        for (UnitMove move : moves) {
            if (!BoardView.GROUND_FORCES.contains(move.type()) || landed <= 0) {
                parked.add(move);
                continue;
            }
            int stays = Math.min(landed, move.count());
            landed -= stays;
            if (move.count() > stays) {
                parked.add(new UnitMove(move.origin(), move.holder(), move.type(), move.count() - stays));
            }
        }
        return parked;
    }

    private static boolean pricesRiftParking(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.RIFT_PARKING_COST);
    }

    static double riftPricedScore(Context context, Tile target, List<UnitMove> moves, double score) {
        if (moves.isEmpty()) return score;
        List<ti4.ai.eval.Departure> departures = departuresOf(moves);
        List<ti4.ai.eval.Departure> exits = MoveBudget.riftExits(context.game, context.seat, target, departures);
        if (exits.isEmpty()) return score;
        ToDoubleFunction<UnitType> cost = type -> cost(context.seat, type);
        double loss = RiftRisk.expectedLoss(context.seat, target, departures, exits, cost);
        double arrive = pricesRiftParking(context.seat)
                ? RiftRisk.arrivingShare(loss, departures, cost)
                : RiftRisk.allArrive(RiftRisk.count(exits));
        return (score > 0 ? arrive * score : score) - loss;
    }

    private static boolean riftPricedBetter(Context context, TacticalPlan plan, @Nullable TacticalPlan best) {
        return best == null
                || riftPriced(context, plan).score() > riftPriced(context, best).score();
    }

    static List<ti4.ai.eval.Departure> departuresOf(List<UnitMove> moves) {
        return moves.stream()
                .map(move -> new ti4.ai.eval.Departure(move.origin(), move.type(), move.count()))
                .toList();
    }

    private static Map<UnitType, Integer> countsOf(Collection<UnitMove> moves) {
        Map<UnitType, Integer> counts = new EnumMap<>(UnitType.class);
        moves.forEach(move -> counts.merge(move.type(), move.count(), Integer::sum));
        return counts;
    }

    private static List<UnitMove> spaceMoves(Tile origin, Map<UnitType, Integer> counts) {
        List<UnitMove> moves = new ArrayList<>();
        for (UnitType type : BoardView.MOVING_SHIPS) {
            addMove(moves, origin.getPosition(), BoardView.SPACE, type, counts.getOrDefault(type, 0));
        }
        addMove(
                moves,
                origin.getPosition(),
                BoardView.SPACE,
                UnitType.Fighter,
                counts.getOrDefault(UnitType.Fighter, 0));
        return moves;
    }

    record Candidate(
            List<Part> parts,
            Strike strike,
            StrikeEstimate estimate,
            ContextTerms terms,
            StrikeValue quick,
            boolean heldBack,
            @Nullable Blend blend) {

        List<UnitMove> moves() {
            return strike.moves();
        }
    }

    private static List<Candidate> candidatesFrom(Context context, Tile tile, Tile origin, Player opponent) {
        List<Candidate> pool = new ArrayList<>(withGarrisonPasses(context, tile, origin, opponent, 0));
        int fighters = BoardView.count(BoardView.space(origin), context.seat, UnitType.Fighter);
        if (fighters > 0 && BoardView.hasEnemyShips(context.game, context.seat, tile)) {
            pool.addAll(withGarrisonPasses(context, tile, origin, opponent, fighters));
        }
        return pool;
    }

    private static List<Candidate> withGarrisonPasses(
            Context context, Tile tile, Tile origin, Player opponent, int fightersAvailable) {
        List<Candidate> first = variants(context, tile, origin, opponent, fightersAvailable, List.of());
        Optional<Candidate> top = first.stream()
                .max(Comparator.comparingDouble(found -> found.quick().score()));
        DefenseOutlook defense = context.defense();
        if (top.isEmpty()
                || !defense.isGuarded(origin)
                || defense.leaveCost(origin, top.get().moves(), top.get().blend())
                        <= DefenseOutlook.GARRISON_TOLERANCE) {
            return first;
        }
        List<Candidate> pool = new ArrayList<>(first);
        pool.addAll(variants(
                context,
                tile,
                origin,
                opponent,
                fightersAvailable,
                departingShips(top.get().moves())));
        return pool;
    }

    private static List<Candidate> variants(
            Context context,
            Tile tile,
            Tile origin,
            Player opponent,
            int fightersAvailable,
            List<UnitMove> shipsLeaving) {
        DefenseOutlook defense = context.defense();
        Departure allIn = departure(context, tile, origin, fightersAvailable, false, shipsLeaving, null);
        Optional<Candidate> everyShip =
                candidate(context, tile, opponent, List.of(new Part(origin, allIn)), false, null);
        List<Candidate> variants = new ArrayList<>(everyShip.stream().toList());
        if (!defense.isGuarded(origin)) return variants;
        double w0 = everyShip
                .map(found ->
                        found.estimate().escaped() ? 0.0 : found.estimate().spaceWin())
                .orElse(0.0);
        Blend blend = w0 > 0 ? new Blend(defense.excluding(new Exclusion(opponent, tile)), w0) : null;
        Departure held = departure(context, tile, origin, fightersAvailable, true, shipsLeaving, blend);
        if (held.heldBack()) {
            candidate(context, tile, opponent, List.of(new Part(origin, held)), true, blend)
                    .ifPresent(variants::add);
        }
        return variants;
    }

    private static Departure departure(
            Context context,
            Tile tile,
            Tile origin,
            int fightersAvailable,
            boolean holdBack,
            List<UnitMove> shipsLeaving,
            @Nullable Blend blend) {
        Game game = context.game;
        Player seat = context.seat;
        UnitHolder originSpace = BoardView.space(origin);
        boolean landing = !enemyPlanets(game, seat, tile).isEmpty()
                || !freePlanetsIn(context, tile).isEmpty();
        boolean loads = landing || (reachFleet(seat) && StyxBreach.isBreach(context, tile));
        List<UnitMove> groundForces =
                loads ? availableGroundForces(game, seat, origin, context.defense(), shipsLeaving, blend) : List.of();
        Map<UnitType, Integer> available =
                stock(BoardView.MOVING_SHIPS, type -> BoardView.count(originSpace, seat, type));
        if (fightersAvailable > 0 && FighterWings.flies(game, seat)) available.put(UnitType.Fighter, fightersAvailable);
        List<UnitMove> reaching =
                reachingShips(context, origin, tile, available, strikeShipValue(context, tile, count(groundForces)));
        int flown = countOf(reaching, UnitType.Fighter);
        List<UnitMove> ships = shipsIn(reaching);
        if (ships.isEmpty() && flown == 0) return new Departure(List.of(), List.of(), false);
        int escort = Math.min(fightersAvailable - flown, capacityOf(seat, ships));
        List<UnitMove> candidates = new ArrayList<>(ships);
        if (escort + flown > 0) {
            candidates.add(new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, escort + flown));
        }
        List<UnitMove> cargo = take(groundForces, capacityOf(seat, ships) - escort);
        List<UnitMove> leaving = holdBack ? context.defense().holdBack(origin, cargo, candidates, blend) : candidates;
        List<UnitMove> leavingShips = shipsIn(leaving);
        int capacity = capacityOf(seat, leavingShips);
        int fighters = Math.min(countOf(leaving, UnitType.Fighter), capacity + flown);
        int carriedFighters = fighters - Math.min(flown, fighters);
        List<UnitMove> load = take(cargo, capacity - carriedFighters);
        fighters = fightersWithinSupply(context, origin, tile, leavingShips, load, fighters, carriedFighters);
        List<UnitMove> departing = new ArrayList<>(leavingShips);
        if (fighters > 0) {
            departing.add(new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, fighters));
        }
        if (departing.isEmpty() || !context.carriesItsOwnSpeed(origin, tile, departing)) {
            return new Departure(List.of(), List.of(), false);
        }
        return new Departure(departing, load, unitCount(leaving) < unitCount(candidates));
    }

    private static int fightersWithinSupply(
            Context context,
            Tile origin,
            Tile tile,
            List<UnitMove> ships,
            List<UnitMove> cargo,
            int fighters,
            int carried) {
        int kept = fighters;
        while (kept > carried) {
            List<UnitMove> moving = new ArrayList<>(ships);
            moving.addAll(cargo);
            moving.add(new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, kept));
            if (!exceedsFleetAfter(context, tile, moving)) return kept;
            kept--;
        }
        return kept;
    }

    private record SpaceAfter(Map<UnitType, Integer> ships, int ground, int dockAllowance) {}

    private static SpaceAfter spaceAfter(Player seat, Tile target, List<UnitMove> moves) {
        UnitHolder space = BoardView.space(target);
        Map<UnitType, Integer> ships = BoardView.ships(space, seat);
        int ground = BoardView.groundForces(space, seat);
        for (UnitMove move : moves) {
            if (move.origin().equals(target.getPosition()) || move.count() <= 0) continue;
            if (BoardView.GROUND_FORCES.contains(move.type())) {
                ground += move.count();
            } else if (move.type() == UnitType.Fighter || BoardView.MOVING_SHIPS.contains(move.type())) {
                ships.merge(move.type(), move.count(), Integer::sum);
            }
        }
        return new SpaceAfter(ships, ground, FighterWings.dockAllowance(seat, target));
    }

    static int fleetSlotsAfter(Context context, Tile target, List<UnitMove> moves) {
        SpaceAfter after = spaceAfter(context.seat, target, moves);
        return FighterWings.fleetSlots(
                context.game, context.seat, after.ships(), after.ground(), after.dockAllowance());
    }

    private static boolean exceedsFleetAfter(Context context, Tile target, List<UnitMove> moves) {
        return fleetSlotsAfter(context, target, moves) > FleetLimit.ships(context.seat);
    }

    private static boolean fitsCapacityAfter(Context context, Tile target, List<UnitMove> moves) {
        SpaceAfter after = spaceAfter(context.seat, target, moves);
        return FighterWings.fitsCapacity(
                context.game, context.seat, after.ships(), after.ground(), after.dockAllowance());
    }

    private static List<Planet> freePlanetsIn(Context context, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> BoardView.controller(context.game, planet.getName()) == null)
                .filter(planet -> !BoardView.hasCustodians(planet) || context.canPayCustodians())
                .toList();
    }

    private static Optional<Candidate> candidate(
            Context context, Tile tile, Player opponent, List<Part> parts, boolean heldBack, @Nullable Blend blend) {
        if (parts.stream().anyMatch(part -> part.departure().ships().isEmpty())) return Optional.empty();
        if (!context.withinMoveBoosts(tile, departingShipsOf(parts))) return Optional.empty();
        Optional<Candidate> first = evaluated(context, tile, opponent, parts, heldBack, blend, true);
        if (first.isEmpty()) return first;
        boolean raidsAHome = isAnotherPlayersHome(context.game, context.seat, tile)
                && !first.get().estimate().landings().isEmpty();
        if (!raidsAHome
                || ImaginedTurn.imagines(context.seat)
                || homeLandingJustified(context, opponent, first.get())) {
            return first;
        }
        return evaluated(context, tile, opponent, parts, heldBack, blend, false);
    }

    private static boolean homeLandingJustified(Context context, Player opponent, Candidate candidate) {
        return raidsForHeldSecret(context.seat, candidate.estimate())
                || homeLandingJustified(context, opponent, candidate.quick());
    }

    private static boolean raidsForHeldSecret(Player seat, StrikeEstimate estimate) {
        Set<String> held = ImaginedTurn.unscoredSecrets(seat).keySet();
        return estimate.groundCombat() && (held.contains(DARKEN_THE_SKIES) || held.contains(BECOME_A_MARTYR));
    }

    private static boolean homeLandingJustified(Context context, Player opponent, StrikeValue value) {
        double points = HOME_LANDING_SHARE * ObjectiveValue.VICTORY_POINT_VALUE;
        return context.defense().standings().winThreat(opponent) >= HOME_LANDING_THREAT
                || value.homeBlock() >= points
                || value.ownObjective() >= points;
    }

    private static Optional<Candidate> evaluated(
            Context context,
            Tile tile,
            Player opponent,
            List<Part> parts,
            boolean heldBack,
            @Nullable Blend blend,
            boolean homeLandings) {
        Game game = context.game;
        Player seat = context.seat;
        List<Tile> origins = parts.stream().map(Part::origin).toList();
        List<UnitMove> departing = new ArrayList<>();
        for (Part part : parts) {
            departing.addAll(part.departure().ships());
            departing.addAll(part.departure().cargo());
        }
        Strike strike = Strike.of(
                        seat, tile, opponent, origins, departing, rules(context, tile, opponent, homeLandings))
                .withPulled(pulledForces(context, tile, opponent));
        StrikeEstimate estimate = StrikeEvaluator.estimate(game, seat, strike);
        if (estimate.spaceWin() <= 0) return Optional.empty();
        Optional<List<UnitMove>> legal = executedMoves(context, parts, tile, strike, estimate);
        if (legal.isEmpty()) return Optional.empty();
        Strike executed = strike.withMoves(legal.get());
        ContextTerms terms = terms(context, tile, executed, estimate);
        StrikeValue quick = context.offense().evaluate(executed, estimate, terms, false);
        return Optional.of(new Candidate(parts, executed, estimate, terms, quick, heldBack, blend));
    }

    static StrikeRules rules(Context context, Tile tile, Player opponent, boolean homeLandings) {
        Game game = context.game;
        double threat = context.defense().standings().winThreat(opponent);
        boolean conquering = tile.isHomeSystem(game) && wantsToConquer(game, context.seat);
        double minWin = threat >= DESPERATE_THREAT ? DESPERATE_MIN_WIN : MIN_WIN;
        return new StrikeRules(conquering, minWin, homeLandings, context.canPayCustodians());
    }

    private static Map<UnitType, Integer> pulledForces(Context context, Tile tile, Player opponent) {
        Map<UnitType, Integer> forces = new EnumMap<>(UnitType.class);
        forces.putAll(context.commanderForces(tile));
        waitingGround(context, tile, opponent).forEach((type, count) -> forces.merge(type, count, Integer::sum));
        return forces;
    }

    private static Map<UnitType, Integer> waitingGround(Context context, Tile tile, Player opponent) {
        if (!landsStyxCargo(context.seat) || !isNeutralStyx(context, tile, opponent)) return Map.of();
        Map<UnitType, Integer> ground = new EnumMap<>(UnitType.class);
        UnitHolder space = BoardView.space(tile);
        for (UnitType type : BoardView.GROUND_FORCES) {
            int count = BoardView.count(space, context.seat, type);
            if (count > 0) ground.put(type, count);
        }
        return ground;
    }

    private static boolean landsStyxCargo(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.STYX_LANDING_CARGO);
    }

    private static Optional<List<UnitMove>> executedMoves(
            Context context, List<Part> parts, Tile tile, Strike strike, StrikeEstimate estimate) {
        int landed = Math.max(0, groundSent(estimate) - strike.pulledForces());
        int waiting =
                waitsInStyxSpace(context, tile, strike, estimate) ? waitingCargo(context.seat, strike, estimate) : 0;
        if (waiting <= landed) return executedMoves(context, parts, tile, estimate, landed);
        return executedMoves(context, parts, tile, estimate, waiting)
                .or(() -> executedMoves(context, parts, tile, estimate, landed));
    }

    private static boolean waitsInStyxSpace(Context context, Tile tile, Strike strike, StrikeEstimate estimate) {
        if (!estimate.landings().isEmpty()) return false;
        if (landsStyxCargo(context.seat) && isNeutralStyx(context, tile, strike.opponent())) return true;
        return reachFleet(context.seat) && StyxBreach.isBreach(context, tile);
    }

    private static int waitingCargo(Player seat, Strike strike, StrikeEstimate estimate) {
        return Math.max(0, unitCount(StrikeEvaluator.cargoLeft(seat, strike, estimate)) - strike.pulledForces());
    }

    static Optional<List<UnitMove>> executedMoves(
            Context context, List<Part> parts, Tile tile, StrikeEstimate estimate) {
        return executedMoves(context, parts, tile, estimate, landedCount(context, tile, estimate));
    }

    private static int landedCount(Context context, Tile tile, StrikeEstimate estimate) {
        return Math.max(0, groundSent(estimate) - context.commanderPulls(tile).size());
    }

    private static int groundSent(StrikeEstimate estimate) {
        return estimate.groundSent().values().stream()
                .mapToInt(Integer::intValue)
                .sum();
    }

    private static Optional<List<UnitMove>> executedMoves(
            Context context, List<Part> parts, Tile tile, StrikeEstimate estimate, int carriedCount) {
        Player seat = context.seat;
        List<UnitMove> allCargo = new ArrayList<>();
        parts.forEach(part -> allCargo.addAll(part.departure().cargo()));
        List<UnitMove> carried = take(allCargo, carriedCount);
        List<UnitMove> moving = new ArrayList<>(carried);
        parts.forEach(part -> moving.addAll(part.departure().ships()));
        boolean overflow = SeatStrike.landsOnSeat(context.game, seat, tile, estimate);
        if (!overflow && exceedsFleetAfter(context, tile, moving)) return Optional.empty();
        List<UnitMove> executed = new ArrayList<>();
        for (Part part : parts) {
            List<UnitMove> own = new ArrayList<>(part.departure().ships());
            carried.stream()
                    .filter(move -> move.origin().equals(part.origin().getPosition()))
                    .forEach(own::add);
            Optional<List<UnitMove>> legal = legalMoves(context, part.origin(), tile, own, overflow);
            if (legal.isEmpty()) return Optional.empty();
            executed.addAll(legal.get());
        }
        if (!overflow && exceedsFleetAfter(context, tile, executed)) return Optional.empty();
        return Optional.of(merge(executed));
    }

    private static ContextTerms terms(Context context, Tile tile, Strike strike, StrikeEstimate estimate) {
        Game game = context.game;
        Player seat = context.seat;
        double objective =
                context.objectiveGain(tile, strike.moves(), estimate.landings().keySet())
                        + context.seatAdjustment(tile, strike.moves(), estimate);
        Map<String, Double> explore = new HashMap<>();
        estimate.groundSent().forEach((name, sent) -> {
            if (tile.getUnitHolders().get(name) instanceof Planet planet) {
                explore.put(name, unexploredValue(context, tile, planet, sent));
            }
        });
        SecretSlots combatSecrets = secretSlots(game, seat, tile, strike, estimate);
        boolean ownHome = tile == seat.getHomeSystemTile();
        double homeDefence = ownHome && estimate.spaceCombat() ? HOME_DEFENCE_VALUE : 0;
        double retake = ownHome ? context.defense().publicScoringLock() : 0;
        Map<UnitType, Integer> bombarding =
                StrikeEvaluator.bombardingShips(seat, BoardView.space(tile), new Side(seat, strike.ships()));
        Optional<BombardmentRules.Target> bombardment = BombardmentRules.target(game, seat, tile, bombarding);
        SecretSlot example = makeAnExample(game, seat, tile, bombarding, bombardment);
        double[] secrets = secretTerms(game, seat, tile, combatSecrets, example);
        return new ContextTerms(
                objective,
                explore,
                secrets[0],
                secrets[1],
                homeDefence,
                retake,
                secrets[2],
                territoryValues(context, tile),
                TraitRaid.exposedObjective(context, tile, strike, estimate),
                context.seatStake(tile, estimate),
                laterLanding(context, tile, strike, estimate),
                breachTerm(context, tile, strike, estimate));
    }

    private static double breachTerm(Context context, Tile tile, Strike strike, StrikeEstimate estimate) {
        if (!StyxBreach.isBreach(context, tile)) return 0;
        List<UnitMove> cargo = estimate.landings().isEmpty() ? groundIn(strike.moves()) : List.of();
        return GameHorizon.applyFutureBonus(
                context.game,
                context.seat,
                () -> StyxBreach.value(context, tile, strike.origins(), estimate, cargo, strike.moves()));
    }

    private static double laterLanding(Context context, Tile tile, Strike strike, StrikeEstimate estimate) {
        Player opponent = strike.opponent();
        if (!isNeutralStyx(context, tile, opponent) || !estimate.landings().isEmpty() || estimate.spaceWin() <= 0) {
            return 0;
        }
        if (!canFetch(context)) return 0;
        if (StyxLandingFollowup.enabled(context.seat) && !followupLands(context, tile, strike, estimate)) return 0;
        return GameHorizon.applyFutureBonus(
                context.game, context.seat, () -> laterLandingValue(context, tile, strike, estimate));
    }

    private static boolean followupLands(Context context, Tile tile, Strike strike, StrikeEstimate estimate) {
        int occupied =
                nonFighterCount(estimate.survivors()) + BoardView.nonFighterShips(BoardView.space(tile), context.seat);
        int ground = laterGround(context, tile, strike, occupied);
        return StyxLandingFollowup.landsLater(context.game, context.seat, strike, estimate.survivors(), ground);
    }

    private static double laterLandingValue(Context context, Tile tile, Strike strike, StrikeEstimate estimate) {
        int occupied = nonFighterCount(estimate.survivors());
        int capacity = landsStyxCargo(context.seat)
                ? laterGround(
                        context,
                        tile,
                        strike,
                        occupied + BoardView.nonFighterShips(BoardView.space(tile), context.seat))
                : context.laterCapacity(tile, strike.origins(), occupied);
        return estimate.spaceWin()
                * stagePrize(context, tile, strike.opponent())
                * styxShareAtGate(context)
                * GatherProgress.laterLandingShare(capacity, defendingGround(strike), true);
    }

    private static int laterGround(Context context, Tile tile, Strike strike, int occupied) {
        int alreadyInSpace = unitCount(waitingGround(context, tile, strike.opponent()));
        return alreadyInSpace
                + unitCount(groundIn(strike.moves()))
                + context.laterGround(tile, strike.moves(), occupied);
    }

    static Map<String, Double> territoryValues(Context context, Tile tile) {
        double bonus = ownAreaBonus(context.territory().zone(tile));
        if (bonus == 0) return Map.of();
        Map<String, Double> values = new HashMap<>();
        tile.getPlanetUnitHolders().forEach(planet -> values.put(planet.getName(), bonus));
        return values;
    }

    private static Optional<TacticalPlan> finalPlan(Context context, Tile tile, List<Candidate> pool) {
        return finalPlan(context, tile, pool, finalist -> fullPlan(context, tile, finalist));
    }

    static Optional<TacticalPlan> finalPlan(
            Context context, Tile tile, List<Candidate> pool, Function<Candidate, Optional<TacticalPlan>> planner) {
        return finalPlan(
                pool,
                planner,
                found -> context.pricedQuick(tile, found),
                plan -> riftPriced(context, plan).score());
    }

    static Optional<TacticalPlan> finalPlan(List<Candidate> pool, Function<Candidate, Optional<TacticalPlan>> planner) {
        return finalPlan(pool, planner, found -> found.quick().score(), TacticalPlan::score);
    }

    private static Optional<TacticalPlan> finalPlan(
            List<Candidate> pool,
            Function<Candidate, Optional<TacticalPlan>> planner,
            ToDoubleFunction<Candidate> rank,
            ToDoubleFunction<TacticalPlan> judge) {
        if (pool.isEmpty()) return Optional.empty();
        List<Candidate> ranked = pool.stream()
                .sorted(Comparator.comparingDouble(rank).reversed())
                .toList();
        List<Candidate> finalists = new ArrayList<>(ranked.subList(0, Math.min(FINALISTS, ranked.size())));
        ranked.stream().filter(Candidate::heldBack).findFirst().ifPresent(found -> addDistinct(finalists, found));
        ranked.stream()
                .filter(found -> !found.heldBack())
                .findFirst()
                .ifPresent(found -> addDistinct(finalists, found));
        TacticalPlan best = null;
        double bestJudged = Double.NEGATIVE_INFINITY;
        for (Candidate finalist : finalists) {
            Optional<TacticalPlan> plan = planner.apply(finalist);
            if (plan.isEmpty()) continue;
            double judged = judge.applyAsDouble(plan.get());
            if (best == null || judged > bestJudged) {
                best = plan.get();
                bestJudged = judged;
            }
        }
        return Optional.ofNullable(best);
    }

    static double attackMinScore(Player opponent) {
        return opponent.isNeutral() ? NEUTRAL_ATTACK_MIN_SCORE : ATTACK_MIN_SCORE;
    }

    private static void addDistinct(List<Candidate> finalists, Candidate candidate) {
        if (finalists.stream().noneMatch(found -> found == candidate)) finalists.add(candidate);
    }

    static Optional<TacticalPlan> fullPlan(Context context, Tile tile, Candidate candidate) {
        if (candidate.estimate().spaceWin() < candidate.strike().rules().landMinWin()) return Optional.empty();
        double minimum = attackMinScore(candidate.strike().opponent());
        StrikeValue value =
                context.offense().evaluate(candidate.strike(), candidate.estimate(), candidate.terms(), true, minimum);
        double score = value.score() - CapacityUse.loneHaulerPenalty(context.seat, candidate.moves());
        if (riftPricedScore(context, tile, candidate.moves(), score) < minimum) return Optional.empty();
        return Optional.of(new TacticalPlan(
                Kind.ATTACK,
                tile.getPosition(),
                candidate.moves(),
                candidate.estimate().landings(),
                score));
    }

    private static List<TacticalPlan> stage(Context context, Predicate<Tile> activatable) {
        if (!STAGE_ENABLED) return List.of();
        Map<String, TacticalPlan> best = new LinkedHashMap<>();
        for (Tile target : stageTargets(context)) {
            Player opponent = singleOpponent(context.game, context.seat, target);
            for (TacticalPlan plan : stageAgainst(context, activatable, target, opponent)) {
                TacticalPlan known = best.get(plan.target());
                if (known == null || plan.score() > known.score()) best.put(plan.target(), plan);
            }
        }
        for (TacticalPlan plan : approachPlans(context, activatable)) {
            TacticalPlan known = best.get(plan.target());
            if (known == null || plan.score() > known.score()) best.put(plan.target(), plan);
        }
        for (TacticalPlan plan : marchPlans(context, activatable)) {
            TacticalPlan known = best.get(plan.target());
            if (known == null || plan.score() > known.score()) best.put(plan.target(), plan);
        }
        for (TacticalPlan plan : styxReinforcements(context, activatable)) {
            TacticalPlan known = best.get(plan.target());
            if (known == null || plan.score() > known.score()) best.put(plan.target(), plan);
        }
        return new ArrayList<>(best.values());
    }

    static List<TacticalPlan> styxReinforcements(Context context, Predicate<Tile> activatable) {
        if (!StyxStageByStrike.enabled(context.seat) || !takesStyx(context)) return List.of();
        Optional<Tile> styx = styxToTake(context);
        if (styx.isEmpty()) return List.of();
        Player opponent = singleOpponent(context.game, context.seat, styx.get());
        if (opponent == null || !isNeutralStyx(context, styx.get(), opponent)) return List.of();
        double prize = stagePrize(context, styx.get(), opponent);
        if (prize <= 0) return List.of();
        List<TacticalPlan> plans = new ArrayList<>();
        for (Tile stack : context.game.getTileMap().values()) {
            if (!StyxStageByStrike.besideStyx(stack, styx.get()) || !activatable.test(stack)) continue;
            if (BoardView.nonFighterShips(BoardView.space(stack), context.seat) <= 0) continue;
            if (BoardView.hasEnemyShips(context.game, context.seat, stack)) continue;
            reinforcePlan(context, styx.get(), opponent, stack, prize).ifPresent(plans::add);
        }
        return plans;
    }

    private static Optional<TacticalPlan> reinforcePlan(
            Context context, Tile styx, Player opponent, Tile stack, double prize) {
        StyxStageByStrike.Odds before = styxStackOdds(context, styx, opponent, stack, List.of(), List.of());
        if (before.spaceWin() >= StyxStageByStrike.SPACE_GATE) return Optional.empty();
        Optional<Gathering> found = gather(context, styx, stack, stageLead(context, opponent, styx));
        if (found.isEmpty()) return Optional.empty();
        Gathering gathering = found.get().withCounter(counterAt(context, found.get(), opponent));
        StyxStageByStrike.Odds after =
                styxStackOdds(context, styx, opponent, stack, gathering.ships(), gathering.cargo());
        double gain = StyxStageByStrike.reinforcement(prize, before, after);
        if (gain <= 0) return Optional.empty();
        List<UnitMove> moves = merge(gathering.contributions().stream()
                .flatMap(contribution -> contribution.moves().stream())
                .toList());
        double share = styxShare(context, stack, styx, concat(gathering.ships(), context.stageGroup(stack)), false);
        double leaving = gathering.contributions().stream()
                .mapToDouble(contribution -> context.defense().leaveCost(contribution.origin(), contribution.moves()))
                .sum();
        int farthest = gathering.contributions().stream()
                .flatMap(contribution -> contribution.ships().stream()
                        .filter(move -> move.type() != UnitType.Fighter)
                        .map(move -> context.distance(contribution.origin(), stack, move.type())))
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
        double score = share * gain
                - gathering.counter()
                - leaving
                + context.departureLoss(stack, moves)
                - DISTANCE_COST * farthest;
        TacticalPlan plan =
                riftPriced(context, new TacticalPlan(Kind.STAGE, stack.getPosition(), moves, Map.of(), score));
        return afterCannon(
                context,
                stack,
                plan.withScore(PlayAreaNotes.adjustedScore(context.game, context.seat, stack, plan)
                        + SetupHint.bonusFor(context.hints, plan)));
    }

    private static List<TacticalPlan> approachPlans(Context context, Predicate<Tile> activatable) {
        Tile mecatol = context.game.getMecatolTile();
        if (mecatol == null
                || !context.race().isOpen()
                || context.expansionPlan(mecatol).isPresent()) {
            return List.of();
        }
        List<TacticalPlan> plans = new ArrayList<>();
        for (Tile origin : context.origins())
            approachFrom(context, activatable, origin).ifPresent(plans::add);
        return plans;
    }

    private static List<TacticalPlan> marchPlans(Context context, Predicate<Tile> activatable) {
        if (context.iconTiles().isEmpty()) return List.of();
        List<TacticalPlan> plans = new ArrayList<>();
        for (Tile origin : context.origins())
            marchFrom(context, activatable, origin).ifPresent(plans::add);
        return plans;
    }

    private static Optional<TacticalPlan> marchFrom(Context context, Predicate<Tile> activatable, Tile origin) {
        Game game = context.game;
        Player seat = context.seat;
        int distanceHere = context.iconDistance(origin);
        Optional<UnitMove> transport = cheapestTransport(context, origin);
        if (distanceHere == Integer.MAX_VALUE || transport.isEmpty()) return Optional.empty();
        List<UnitMove> ground = availableGroundForces(game, seat, origin, context.defense(), List.of(transport.get()));
        if (ground.isEmpty()) return Optional.empty();
        int capacity = BoardView.capacity(seat, transport.get().type());
        List<UnitMove> group = new ArrayList<>(List.of(transport.get()));
        group.addAll(take(ground, Math.min(APPROACH_GROUND_FORCES, capacity)));
        TacticalPlan best = null;
        for (Tile destination : game.getTileMap().values()) {
            if (destination == origin || !activatable.test(destination)) continue;
            int distanceThere = context.iconDistance(destination);
            if (distanceThere >= distanceHere || context.iconTiles().contains(destination)) continue;
            if (!canStageAt(context, origin, destination, group.getFirst().type())) continue;
            double closed = (double) (distanceHere - distanceThere) / distanceHere;
            double gain = ICON_MARCH_SHARE * ObjectiveValue.VICTORY_POINT_VALUE * closed;
            Optional<TacticalPlan> plan = stagingPlan(context, origin, destination, group, gain);
            if (plan.isPresent() && (best == null || plan.get().score() > best.score())) best = plan.get();
        }
        return Optional.ofNullable(best);
    }

    private static Optional<TacticalPlan> approachFrom(Context context, Predicate<Tile> activatable, Tile origin) {
        Game game = context.game;
        Player seat = context.seat;
        OptionalInt hopsHere = context.race().hopsToMecatol(seat, origin);
        Optional<UnitMove> transport = cheapestTransport(context, origin);
        if (hopsHere.isEmpty() || transport.isEmpty()) return Optional.empty();
        List<UnitMove> ground = availableGroundForces(game, seat, origin, context.defense(), List.of(transport.get()));
        if (ground.isEmpty()) return Optional.empty();
        int capacity = BoardView.capacity(seat, transport.get().type());
        List<UnitMove> group = new ArrayList<>(List.of(transport.get()));
        group.addAll(take(ground, Math.min(APPROACH_GROUND_FORCES, capacity)));
        TacticalPlan best = null;
        for (Tile destination : game.getTileMap().values()) {
            Optional<TacticalPlan> plan =
                    approachTo(context, activatable, origin, destination, group, hopsHere.getAsInt());
            if (plan.isPresent() && (best == null || plan.get().score() > best.score())) best = plan.get();
        }
        return Optional.ofNullable(best);
    }

    private static Optional<TacticalPlan> approachTo(
            Context context,
            Predicate<Tile> activatable,
            Tile origin,
            Tile destination,
            List<UnitMove> group,
            int hopsHere) {
        Game game = context.game;
        Player seat = context.seat;
        if (destination == origin || destination.isMecatol(game) || !activatable.test(destination)) {
            return Optional.empty();
        }
        if (!canStageAt(context, origin, destination, group.getFirst().type())) return Optional.empty();
        OptionalInt hopsThere = context.race().hopsToMecatol(seat, destination);
        if (hopsThere.isEmpty() || hopsThere.getAsInt() >= hopsHere) return Optional.empty();
        double gain = context.approachGain(destination, group);
        if (gain <= 0) return Optional.empty();
        return stagingPlan(context, origin, destination, group, APPROACH_SHARE * gain);
    }

    private static boolean canStageAt(Context context, Tile origin, Tile destination, UnitType transport) {
        return MovementGraph.canEnter(context.game, context.seat, destination)
                && !BoardView.hasEnemyShips(context.game, context.seat, destination)
                && context.reachesWithGravityDrive(origin, destination, transport);
    }

    private static Optional<TacticalPlan> stagingPlan(
            Context context, Tile origin, Tile destination, List<UnitMove> group, double gain) {
        Game game = context.game;
        Player seat = context.seat;
        UnitMove transport = group.getFirst();
        Optional<List<UnitMove>> legal = legalMoves(context, origin, destination, group);
        if (legal.isEmpty() || !context.withinMoveBoosts(destination, legal.get())) return Optional.empty();
        Defenders after = context.defense().defendersAt(destination).plusShips(transport.type(), transport.count(), 0);
        double stake = STAGE_SHIP_STAKE * fleetCost(seat, List.of(transport));
        double counter = context.defense().counterstrike(destination, after, List.of(), stake, 0, seat);
        double score = gain
                - counter
                - context.defense().leaveCost(origin, legal.get())
                + context.departureLoss(destination, legal.get())
                - DISTANCE_COST * context.distance(origin, destination, transport.type());
        TacticalPlan plan = riftPriced(
                context, new TacticalPlan(Kind.STAGE, destination.getPosition(), legal.get(), Map.of(), score));
        return afterCannon(
                context,
                destination,
                plan.withScore(PlayAreaNotes.adjustedScore(game, seat, destination, plan)
                        + SetupHint.bonusFor(context.hints, plan)));
    }

    private static Optional<UnitMove> cheapestTransport(Context context, Tile origin) {
        Player seat = context.seat;
        UnitHolder space = BoardView.space(origin);
        Comparator<UnitType> cheapest = Comparator.comparingDouble(type -> cost(seat, type));
        if (CapacityUse.on(seat)) {
            cheapest = Comparator.comparing((UnitType type) -> BoardView.capacity(seat, type) < APPROACH_GROUND_FORCES)
                    .thenComparing(cheapest);
        }
        return transportPreference(seat).stream()
                .filter(type -> BoardView.capacity(seat, type) > 0 && hullsAt(space, seat, type) > 0)
                .min(cheapest)
                .map(type -> new UnitMove(origin.getPosition(), BoardView.SPACE, type, 1));
    }

    private record RankedTarget(Tile tile, double worth) {}

    static List<Tile> stageTargets(Context context) {
        Game game = context.game;
        Player seat = context.seat;
        List<RankedTarget> ranked = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            Player opponent = singleOpponent(game, seat, tile);
            if (opponent == null || !worthStagingFor(context, tile, opponent)) continue;
            double feasibility = stageFeasibility(context, tile, opponent);
            if (tooFarToStage(context, feasibility, tile, opponent)
                    || context.attackPlan(tile).isPresent()) continue;
            double worth =
                    feasibility <= 0 && isNeutralStyx(context, tile, opponent) ? STAGE_MIN_FEASIBILITY : feasibility;
            ranked.add(new RankedTarget(tile, stagePrize(context, tile, opponent) * worth));
        }
        ranked.sort(Comparator.comparingDouble(RankedTarget::worth).reversed());
        return ranked.stream().limit(STAGE_TARGETS).map(RankedTarget::tile).toList();
    }

    private static boolean tooFarToStage(Context context, double feasibility, Tile tile, Player opponent) {
        if (!isNeutralStyx(context, tile, opponent)) return feasibility < STAGE_MIN_FEASIBILITY;
        return feasibility <= 0 && !parkedAtIngress(context);
    }

    private static boolean parkedAtIngress(Context context) {
        return marchProgress(context.seat)
                && context.game.getTileMap().values().stream()
                        .filter(FracturePrize::hasIngress)
                        .anyMatch(tile -> BoardView.nonFighterShips(BoardView.space(tile), context.seat) > 0);
    }

    private static boolean belowStageBar(Context context, double future, Tile target, Player opponent) {
        return isNeutralStyx(context, target, opponent) ? future <= 0 : future < attackMinScore(opponent);
    }

    static boolean worthStagingFor(Context context, Tile tile, Player opponent) {
        if (StyxBreach.isBreach(context, tile)) return true;
        if (opponent.isNeutral()) return tile.getPlanetUnitHolders().stream().anyMatch(FracturePrize::isFracturePlanet);
        if (FracturePrize.holdsStyx(tile, opponent)) return true;
        if (context.defense().standings().denialWeight(opponent) >= STAGE_MIN_DENIAL) return true;
        if (tile == opponent.getHomeSystemTile() || holdsMecatol(context.game, tile)) return true;
        if (IconStake.marks(context.game, context.seat, tile)) return true;
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> BoardView.controller(context.game, planet.getName()) == opponent)
                .anyMatch(planet -> context.offense().deniesObjectives(opponent, planet));
    }

    static double stagePrize(Context context, Tile tile, Player opponent) {
        Game game = context.game;
        Player seat = context.seat;
        double prize = tile.getPlanetUnitHolders().stream()
                .filter(planet -> !seat.getPlanets().contains(planet.getName()))
                .mapToDouble(planet -> BoardView.planetValue(planet) + FracturePrize.gain(game, seat, planet))
                .sum();
        if (tile == opponent.getHomeSystemTile()) {
            prize += ObjectiveValue.VICTORY_POINT_VALUE
                    * context.defense().standings().denialWeight(opponent);
        }
        if (IconStake.marks(game, seat, tile)) prize += ObjectiveValue.VICTORY_POINT_VALUE;
        prize += SeatStrike.prize(game, seat, tile);
        boolean opponentHoldsMecatol = tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> game.mecatols().contains(planet.getName())
                        && BoardView.controller(game, planet.getName()) == opponent);
        if (opponentHoldsMecatol) {
            prize += MecatolStake.ownHoldValue(game, seat)
                    + context.defense().standings().denialWeight(opponent) * MecatolStake.holdValue(game, opponent);
        }
        return prize + StyxBreach.stagePrize(context, tile);
    }

    static double stageFeasibility(Context context, Tile target, Player opponent) {
        Journey journey = Journey.rounds(stageLead(context, opponent, target) + 1);
        double ours = gatherableFleetCost(context, target, journey, Set.of());
        if (ours <= 0 && isNeutralStyx(context, target, opponent))
            ours = pastWeakWallFleetCost(context, target, journey);
        double theirs = Math.max(
                        1,
                        context.defense()
                                .force(opponent, target, IncomingForces.Horizon.NEXT_ROUND)
                                .fleetCost())
                + pdsOn(target, opponent);
        return Math.min(1, ours / theirs);
    }

    private static double pastWeakWallFleetCost(Context context, Tile styx, Journey journey) {
        double best = 0;
        for (Tile wall : StyxBreach.weakWalls(context)) {
            double ours = gatherableFleetCost(context, styx, journey, Set.of(wall.getPosition()));
            best = Math.max(best, ours - StyxBreach.weakWallCost(context, wall));
        }
        return best;
    }

    private static double gatherableFleetCost(Context context, Tile target, Journey journey, Set<String> cleared) {
        Player seat = context.seat;
        Map<String, Tile> origins = new HashMap<>();
        context.origins().forEach(origin -> origins.put(origin.getPosition(), origin));
        Map<String, Map<UnitType, Integer>> within = MoveBudget.shipsWithin(
                context.game,
                seat,
                target,
                journey,
                origin -> origins.containsKey(origin.getPosition()),
                type -> cost(seat, type),
                FleetLimit.ships(seat),
                Set.of(),
                cleared);
        double ours = 0;
        for (Map.Entry<String, Map<UnitType, Integer>> found : within.entrySet()) {
            Map<UnitType, Integer> stationed = countsOf(context.stageGroup(origins.get(found.getKey())));
            for (Map.Entry<UnitType, Integer> ships : found.getValue().entrySet()) {
                int count = Math.min(ships.getValue(), stationed.getOrDefault(ships.getKey(), 0));
                ours += count * cost(seat, ships.getKey());
            }
        }
        return ours;
    }

    static double marchShare(
            Context context, Tile styx, Tile wall, Map<UnitType, Integer> survivors, List<UnitMove> departed) {
        double fleet = takingFleetCost(context);
        if (fleet <= 0) return 0;
        int room = FleetLimit.ships(context.seat) - nonFighterCount(survivors);
        double joining =
                shipCost(context.seat, survivors) + marchJoinerCost(context, styx, wall, departed, Math.max(0, room));
        return Math.min(1, joining / fleet);
    }

    private static double marchJoinerCost(Context context, Tile styx, Tile wall, List<UnitMove> departed, int room) {
        if (room <= 0) return 0;
        Player seat = context.seat;
        Map<String, Tile> origins = new TreeMap<>();
        context.origins().stream()
                .filter(origin -> origin != wall && origin != styx)
                .filter(origin -> !idleAt(context, origin, departed).isEmpty())
                .filter(origin -> !StyxBreach.reachesStyxUnbroken(context, origin, styx))
                .forEach(origin -> origins.put(origin.getPosition(), origin));
        if (origins.isEmpty()) return 0;
        String key = wall.getPosition() + "#" + room + "#" + origins.keySet();
        Map<String, Map<UnitType, Integer>> within = context.marchWithin.computeIfAbsent(
                key,
                ignored -> MoveBudget.shipsWithin(
                        context.game,
                        seat,
                        styx,
                        Journey.rounds(FRACTURE_STAGE_LEAD),
                        origin -> origins.containsKey(origin.getPosition()),
                        type -> cost(seat, type),
                        room,
                        Set.of(),
                        StyxBreach.cleared(context, wall)));
        double joining = 0;
        for (Map.Entry<String, Map<UnitType, Integer>> found : within.entrySet()) {
            Tile origin = origins.get(found.getKey());
            if (origin == null) continue;
            Map<UnitType, Integer> stationed = countsOf(context.stageGroup(origin));
            for (Map.Entry<UnitType, Integer> ships : found.getValue().entrySet()) {
                UnitType type = ships.getKey();
                int left = stationed.getOrDefault(type, 0) - movedFrom(departed, origin, type);
                int count = Math.min(ships.getValue(), left);
                if (count > 0) joining += count * cost(seat, type);
            }
        }
        return joining;
    }

    private static int pdsOn(Tile target, Player opponent) {
        return target.getPlanetUnitHolders().stream()
                .mapToInt(planet -> BoardView.count(planet, opponent, UnitType.Pds))
                .sum();
    }

    private static boolean holdsMecatol(Game game, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> game.mecatols().contains(planet.getName()));
    }

    record Contribution(Tile origin, List<UnitMove> ships, List<UnitMove> cargo, List<UnitMove> moves) {

        double shipCost(Player seat) {
            return fleetCost(seat, ships);
        }
    }

    record Gathering(Tile staging, List<Contribution> contributions, double cost, double counter) {

        List<UnitMove> ships() {
            return contributions.stream()
                    .flatMap(found -> found.ships().stream())
                    .toList();
        }

        List<UnitMove> cargo() {
            return contributions.stream()
                    .flatMap(found -> found.cargo().stream())
                    .toList();
        }

        Gathering withCounter(double newCounter) {
            return new Gathering(staging, contributions, cost, newCounter);
        }
    }

    // TODO: staging toward a player leaves fighters behind, and staged ships are assumed undamaged
    private static List<TacticalPlan> stageAgainst(
            Context context, Predicate<Tile> activatable, Tile target, Player opponent) {
        Game game = context.game;
        Player seat = context.seat;
        List<Gathering> gatherings = new ArrayList<>();
        for (Tile staging : game.getTileMap().values()) {
            if (staging == target || staging == seat.getHomeSystemTile() || !activatable.test(staging)) continue;
            if (!MovementGraph.canEnter(game, seat, staging)) continue;
            if (BoardView.hasEnemyShips(game, seat, staging)) continue;
            gather(context, target, staging, stageLead(context, opponent, target))
                    .ifPresent(gatherings::add);
        }
        gatherings.sort(Comparator.comparingDouble(Gathering::cost)
                .reversed()
                .thenComparingInt(gathering -> systemsTo(context, gathering.staging(), target)));
        if (isNeutralStyx(context, target, opponent)) {
            gatherings = byStyxProgress(context, target, opponent, gatherings);
        }
        List<Gathering> candidates = new ArrayList<>();
        for (Gathering gathering : gatherings.subList(0, Math.min(STAGING_CANDIDATES, gatherings.size()))) {
            candidates.add(gathering.withCounter(counterAt(context, gathering, opponent)));
        }
        if (marchProgress(seat) && isNeutralStyx(context, target, opponent)) {
            candidates.sort(Comparator.comparingDouble((Gathering gathering) ->
                            styxProgress(context, target, opponent, gathering) - gathering.counter())
                    .reversed());
        } else {
            candidates.sort(Comparator.comparingDouble(Gathering::counter));
        }
        List<TacticalPlan> plans = new ArrayList<>();
        for (Gathering gathering : candidates.subList(0, Math.min(STAGING_TILES_PER_TARGET, candidates.size()))) {
            stagePlan(context, target, opponent, gathering).ifPresent(plans::add);
        }
        return plans;
    }

    private static List<Gathering> byStyxProgress(
            Context context, Tile target, Player opponent, List<Gathering> byCost) {
        List<Gathering> top = new ArrayList<>(byCost.subList(0, Math.min(STYX_GATHERINGS_RANKED, byCost.size())));
        Map<Gathering, Double> progress = new IdentityHashMap<>();
        top.forEach(gathering -> progress.put(gathering, styxProgress(context, target, opponent, gathering)));
        top.sort(Comparator.comparingDouble((Gathering gathering) -> progress.get(gathering))
                .reversed());
        return top;
    }

    private static double styxProgress(Context context, Tile target, Player opponent, Gathering gathering) {
        double reached = stageShare(context, target, opponent, gathering)
                * futureScore(context, target, opponent, gathering.staging(), gathering.ships(), gathering.cargo());
        return marchProgress(context.seat)
                ? reached - stationedMarch(context, target, opponent, gathering.staging())
                : reached;
    }

    static int stageLead(Player opponent) {
        return opponent.isNeutral() ? FRACTURE_STAGE_LEAD : 1;
    }

    static int stageLead(Context context, Player opponent, Tile target) {
        if (isNeutralStyx(context, target, opponent)) return STYX_MARCH_HORIZON;
        return StyxBreach.isBreach(context, target) ? FRACTURE_STAGE_LEAD : stageLead(opponent);
    }

    private static boolean takesStyx(Context context) {
        return FractureCampaign.takesStyx(context.seat);
    }

    private static boolean takesStyx(Context context, Tile target) {
        return isStyxSystem(target) && takesStyx(context);
    }

    private static boolean skipsStyxTake(Context context, Player opponent, Tile target) {
        return opponent.isNeutral() && revertsStyxTake(context, target);
    }

    private static boolean revertsStyxTake(Context context, Tile target) {
        return isStyxSystem(target) && !takesStyx(context);
    }

    static boolean isStyxSystem(Tile tile) {
        return tile.getPlanetUnitHolders().stream().anyMatch(FracturePrize::isStyx);
    }

    static int systemsTo(Context context, Tile from, Tile target) {
        return context.laterReach(from, STYX_MARCH_HORIZON).getOrDefault(target.getPosition(), Integer.MAX_VALUE);
    }

    static double styxShare(Context context, Tile from, Tile styx, List<UnitMove> ships, boolean movesNow) {
        int systems = systemsTo(context, from, styx);
        if (systems == Integer.MAX_VALUE) return StyxBreach.pastWeakWall(context, from, styx, ships, movesNow);
        return reachedStyxShare(context, from, styx, ships, movesNow, systems);
    }

    static double reachedStyxShare(
            Context context, Tile from, Tile styx, List<UnitMove> ships, boolean movesNow, int systems) {
        double activations = context.boostsOneShip()
                ? activationsWithOneBoostedShip(context, from, styx, ships, movesNow, systems)
                : activationsWithEveryShipBoosted(context, from, styx, ships, movesNow, systems);
        double share = routeShare(context) * Math.pow(FRACTURE_STEP_SHARE, activations - 1);
        if (!reachFleet(context.seat)) return share;
        return share * context.laterRoundsShare(laterRounds(activations, movesNow));
    }

    private static int laterRounds(double activations, boolean movesNow) {
        int needed = (int) Math.ceil(activations - ACTIVATION_SLACK);
        return movesNow ? needed - 1 : needed;
    }

    static boolean reachFleet(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.STYX_REACH_FLEET);
    }

    private static double activationsWithEveryShipBoosted(
            Context context, Tile from, Tile styx, List<UnitMove> ships, boolean movesNow, int systems) {
        double activations = 1;
        for (UnitMove ship : ships) {
            activations = Math.max(
                    activations, activationsToCover(context, from, styx, ship.type(), systems, movesNow, true));
        }
        return activations;
    }

    private static double activationsWithOneBoostedShip(
            Context context, Tile from, Tile styx, List<UnitMove> ships, boolean movesNow, int systems) {
        double slowest = 0;
        double boostedSlowest = 0;
        double rest = 1;
        for (UnitMove ship : ships) {
            if (ship.count() <= 0) continue;
            double unboosted = activationsToCover(context, from, styx, ship.type(), systems, movesNow, false);
            if (unboosted <= 0) continue;
            if (unboosted > slowest) {
                rest = Math.max(rest, slowest);
                slowest = unboosted;
                boostedSlowest = activationsToCover(context, from, styx, ship.type(), systems, movesNow, true);
                if (ship.count() > 1) rest = Math.max(rest, unboosted);
            } else {
                rest = Math.max(rest, unboosted);
            }
        }
        return Math.max(rest, boostedSlowest);
    }

    private static double activationsToCover(
            Context context, Tile from, Tile goal, UnitType type, int systems, boolean movesNow, boolean boosted) {
        int first =
                movesNow ? rangeNow(context, from, goal, type, boosted) : onward(context, from, goal, type, 1, boosted);
        if (first <= 0) return 0;
        if (systems <= first) return (double) systems / first;
        int later = onward(context, from, goal, type, 2, boosted) - onward(context, from, goal, type, 1, boosted);
        return later <= 0 ? 0 : 1 + (double) (systems - first) / later;
    }

    private static int rangeNow(Context context, Tile from, Tile goal, UnitType type, boolean boosted) {
        return boosted ? context.rangeNow(from, goal, type) : context.unboostedRangeNow(from, goal, type);
    }

    private static int onward(Context context, Tile from, Tile goal, UnitType type, int legs, boolean boosted) {
        return boosted
                ? context.onwardRange(from, goal, type, legs)
                : context.unboostedOnwardRange(from, goal, type, legs);
    }

    private static double stageShare(Context context, Tile target, Player opponent, Gathering gathering) {
        if (!opponent.isNeutral()) return STAGE_SHARE;
        if (takesStyx(context, target)) {
            List<UnitMove> ships = marchProgress(context.seat)
                    ? concat(gathering.ships(), context.stageGroup(gathering.staging()))
                    : gathering.ships();
            return styxShare(context, gathering.staging(), target, ships, false);
        }
        List<UnitMove> ships = gathering.ships().stream()
                .filter(move -> move.type() != UnitType.Fighter)
                .toList();
        return stepShare(context, gathering.staging(), target, ships);
    }

    private static double stepShare(Context context, Tile from, Tile target, List<UnitMove> ships) {
        int steps = ships.stream()
                .mapToInt(move -> stepsToTarget(context, from, target, move.type(), FRACTURE_STAGE_LEAD))
                .max()
                .orElse(FRACTURE_STAGE_LEAD);
        return routeShare(context) * Math.pow(FRACTURE_STEP_SHARE, steps - 1);
    }

    private static double routeShare(Context context) {
        return context.routeShare();
    }

    private static boolean marchProgress(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.STYX_MARCH_PROGRESS);
    }

    private static List<TacticalPlan> movementCardPlans(Context context, Predicate<Tile> activatable) {
        if (MovementCard.anyAssumed(context.seat)) return List.of();
        List<TacticalPlan> found = new ArrayList<>();
        for (MovementCard card : MovementCard.values()) {
            if (card.held(context.seat).isEmpty()
                    || card.played(context.game, context.seat)
                    || !MovementCardGates.worthAPass(context.game, context.seat, card, context.origins())) {
                continue;
            }
            plansWith(context, card, activatable).stream()
                    .filter(plan -> cardFits(card, plan) && needsCard(context.game, context.seat, plan, card))
                    .map(plan -> plan.withScore(plan.score() - card.cost()))
                    .forEach(found::add);
        }
        return found;
    }

    private static List<TacticalPlan> plansWith(Context context, MovementCard card, Predicate<Tile> activatable) {
        if (card != MovementCard.TAIVRA) {
            return card.assuming(context.seat, () -> passPlans(context, activatable));
        }
        List<TacticalPlan> plans = new ArrayList<>();
        context.game.getTileMap().values().stream()
                .filter(activatable)
                .filter(tile -> TaivraLink.canAimAt(context.game, tile.getPosition()))
                .filter(tile -> MovementCardGates.taivraShortens(
                        context.game, context.seat, tile.getPosition(), context.origins()))
                .forEach(tile -> card.assuming(
                                context.seat,
                                () -> TaivraLink.aimedAt(tile.getPosition(), () -> aimedPlan(context, tile)))
                        .ifPresent(plans::add));
        return plans;
    }

    private static Optional<TacticalPlan> aimedPlan(Context context, Tile tile) {
        return bestFor(new Context(context.game, context.seat, context.freed, context.hints), tile);
    }

    private static List<TacticalPlan> passPlans(Context context, Predicate<Tile> activatable) {
        Context assumed = new Context(context.game, context.seat, context.freed, context.hints);
        List<TacticalPlan> plans = new ArrayList<>();
        context.game.getTileMap().values().stream()
                .filter(activatable)
                .forEach(tile -> bestFor(assumed, tile).ifPresent(plans::add));
        stage(assumed, activatable).stream()
                .filter(plan -> isFractureTile(context.game, plan.target()))
                .forEach(plans::add);
        return plans;
    }

    private static boolean isFractureTile(Game game, String position) {
        Tile tile = game.getTileByPosition(position);
        return tile != null && tile.isFracture();
    }

    private static boolean cardFits(MovementCard card, TacticalPlan plan) {
        return card != MovementCard.SILENCE_OF_SPACE || singleOrigin(plan).isPresent();
    }

    public static Optional<String> singleOrigin(TacticalPlan plan) {
        List<String> origins = plan.moves().stream()
                .map(UnitMove::origin)
                .filter(origin -> !origin.equals(plan.target()))
                .distinct()
                .toList();
        return origins.size() == 1 ? Optional.of(origins.getFirst()) : Optional.empty();
    }

    public static boolean needsFlankSpeed(Game game, Player seat, TacticalPlan plan) {
        return needsCard(game, seat, plan, MovementCard.FLANK_SPEED);
    }

    public static boolean needsCard(Game game, Player seat, TacticalPlan plan, MovementCard card) {
        Tile target = game.getTileByPosition(plan.target());
        if (target == null) return false;
        List<ti4.ai.eval.Departure> departing = departuresOf(plan.moves());
        if (MoveBudget.feasible(game, seat, target, departing)) return false;
        return card.assuming(
                seat,
                () -> TaivraLink.aimedAt(plan.target(), () -> MoveBudget.feasible(game, seat, target, departing)));
    }

    public static Optional<MovementCard> nextMovementCard(Game game, Player seat, TacticalPlan plan) {
        Tile target = game.getTileByPosition(plan.target());
        if (target == null) return Optional.empty();
        List<ti4.ai.eval.Departure> departing = departuresOf(plan.moves());
        if (MoveBudget.feasible(game, seat, target, departing)) return Optional.empty();
        List<MovementCard> needed = new ArrayList<>();
        for (MovementCard card : MovementCard.values()) {
            if (card.held(seat).isPresent() && !card.played(game, seat) && cardFits(card, plan)) needed.add(card);
        }
        Supplier<Boolean> reaches =
                () -> TaivraLink.aimedAt(plan.target(), () -> MoveBudget.feasible(game, seat, target, departing));
        if (needed.isEmpty() || !MovementCard.assumingAll(seat, needed, reaches)) return Optional.empty();
        for (MovementCard card : List.copyOf(needed)) {
            List<MovementCard> without = new ArrayList<>(needed);
            without.remove(card);
            if (MovementCard.assumingAll(seat, without, reaches)) needed = without;
        }
        return needed.stream().findFirst();
    }

    private static double marchForfeit(Context context, TacticalPlan plan, Optional<TacticalPlan> strike) {
        try (Thinking.Span ignored = Thinking.enter("tactical.for.marchForfeit")) {
            return marchForfeitOf(context, plan, strike);
        }
    }

    static double marchForfeitOf(Context context, TacticalPlan plan, Optional<TacticalPlan> strike) {
        double march = styxMarchForfeit(context, plan);
        double given = strike.map(found -> strikeCharge(context, plan, found)).orElse(0.0);
        return (given > 0 ? Math.max(march, given) : march) + fractureStrikeForfeit(context, plan);
    }

    static boolean forfeitsCargo(Context context) {
        return AiExperiments.enabled(context.seat, AiExperiments.Experiment.STYX_FORFEIT_CARGO);
    }

    private static double strikeCharge(Context context, TacticalPlan plan, TacticalPlan strike) {
        double forfeit = strikeForfeit(context, plan, strike);
        if (!forfeitsCargo(context)) return forfeit;
        return Math.max(forfeit, strikeDelayCost(context, plan, strike));
    }

    static double strikeDelayCost(Context context, TacticalPlan plan, TacticalPlan strike) {
        if (plan.target().equals(strike.target()) || strike.score() <= 0) return 0;
        return strike.score() * strikeGoneChance(context, strike);
    }

    static double strikeGoneChance(Context context, TacticalPlan strike) {
        return context.strikeGoneChances.computeIfAbsent(strike, found -> {
            double counterShare = strikeValue(context, found)
                    .filter(value -> value.value() > 0)
                    .map(value -> Math.max(0, value.counter()) / value.value())
                    .orElse(0.0);
            return Math.clamp(context.lastRoundChance() + counterShare, 0.0, 1.0);
        });
    }

    private static Optional<StrikeValue> strikeValue(Context context, TacticalPlan strike) {
        Tile tile = context.game.getTileByPosition(strike.target());
        if (tile == null) return Optional.empty();
        Player opponent = singleOpponent(context.game, context.seat, tile);
        if (opponent == null) return Optional.empty();
        List<Tile> origins = originsOf(context, strike.moves());
        Strike planned = Strike.of(context.seat, tile, opponent, origins, strike.moves(), PlanetTake.RULES);
        StrikeEstimate estimate = StrikeEvaluator.estimate(context.game, context.seat, planned);
        return Optional.of(
                context.offense().evaluate(planned, estimate, terms(context, tile, planned, estimate), true));
    }

    static Optional<TacticalPlan> readyStyxStrike(Context context, List<TacticalPlan> plans) {
        if (!AiExperiments.enabled(context.seat, AiExperiments.Experiment.STYX_STRIKE_FORFEIT)) return Optional.empty();
        return plans.stream()
                .filter(plan -> plan.kind() == Kind.ATTACK)
                .filter(plan -> !offLimits(context.game, context.seat, plan))
                .filter(plan -> ReadyStyxStrike.isReady(context.game, context.seat, plan))
                .max(Comparator.comparingDouble(TacticalPlan::score));
    }

    static double strikeForfeit(Context context, TacticalPlan plan, TacticalPlan strike) {
        Tile styx = context.game.getTileByPosition(strike.target());
        if (styx == null || plan.target().equals(strike.target()) || advancesOn(context, plan, styx)) return 0;
        List<UnitMove> strikeShips = departingShips(strike.moves());
        double stationed = fleetCost(context.seat, strikeShips);
        if (stationed <= 0) return 0;
        double leaving = fleetCost(context.seat, shipsTakenFrom(context, strikeShips, departingShips(plan.moves())));
        double share = Math.min(1, leaving / stationed);
        if (forfeitsCargo(context)) share = Math.max(share, groundShareTaken(context, strike, plan));
        if (share <= 0) return 0;
        double march = strikeShips.stream()
                .map(UnitMove::origin)
                .distinct()
                .map(context.game::getTileByPosition)
                .filter(Objects::nonNull)
                .mapToDouble(origin -> marchValue(context, origin, styx))
                .max()
                .orElse(0);
        return Math.max(march, strike.score()) * share;
    }

    private static double groundShareTaken(Context context, TacticalPlan strike, TacticalPlan plan) {
        List<UnitMove> carried = groundIn(strike.moves());
        int total = unitCount(carried);
        if (total <= 0) return 0;
        List<UnitMove> leaving = groundIn(plan.moves());
        int taken = 0;
        for (UnitMove ground : carried) {
            int moved = leaving.stream()
                    .filter(move -> move.origin().equals(ground.origin())
                            && move.holder().equals(ground.holder())
                            && move.type() == ground.type())
                    .mapToInt(UnitMove::count)
                    .sum();
            taken += Math.min(ground.count(), Math.max(0, moved - spareOn(context, ground)));
        }
        return Math.min(1, (double) taken / total);
    }

    private static int spareOn(Context context, UnitMove move) {
        Tile origin = context.game.getTileByPosition(move.origin());
        if (origin == null) return 0;
        UnitHolder holder = origin.getUnitHolders().get(move.holder());
        return Math.max(0, BoardView.count(holder, context.seat, move.type()) - move.count());
    }

    private static boolean advancesOn(Context context, TacticalPlan plan, Tile styx) {
        Tile target = context.game.getTileByPosition(plan.target());
        if (plan.kind() != Kind.STAGE || target == null) return false;
        return departingShips(plan.moves()).stream()
                .map(UnitMove::origin)
                .distinct()
                .map(context.game::getTileByPosition)
                .allMatch(origin -> origin != null && closerTo(context, styx, target, origin));
    }

    private static List<UnitMove> shipsTakenFrom(
            Context context, List<UnitMove> strikeShips, List<UnitMove> planShips) {
        List<UnitMove> taken = new ArrayList<>();
        for (UnitMove ship : strikeShips) {
            int moved = planShips.stream()
                    .filter(move -> move.origin().equals(ship.origin()) && move.type() == ship.type())
                    .mapToInt(UnitMove::count)
                    .sum();
            int shared = Math.min(ship.count(), Math.max(0, moved - spareAt(context, ship)));
            if (shared > 0) taken.add(new UnitMove(ship.origin(), ship.holder(), ship.type(), shared));
        }
        return taken;
    }

    private static int spareAt(Context context, UnitMove ship) {
        Tile origin = context.game.getTileByPosition(ship.origin());
        if (origin == null) return 0;
        return Math.max(0, BoardView.count(BoardView.space(origin), context.seat, ship.type()) - ship.count());
    }

    private static double fractureStrikeForfeit(Context context, TacticalPlan plan) {
        if (isFractureTile(context.game, plan.target())) return 0;
        double forfeit = 0;
        for (String position :
                plan.moves().stream().map(UnitMove::origin).distinct().toList()) {
            Tile origin = context.game.getTileByPosition(position);
            if (origin == null || !origin.isFracture()) continue;
            double held = heldFractureStrike(context, origin);
            if (held > 0) forfeit += held * departingShare(context, origin, plan.moves());
        }
        return forfeit;
    }

    private static double heldFractureStrike(Context context, Tile origin) {
        return FracturePrize.tiles(context.game).stream()
                .filter(target -> target != origin && !holdsEveryPlanet(context.seat, target))
                .filter(target -> target.getPlanetUnitHolders().stream().noneMatch(FracturePrize::isStyx))
                .mapToDouble(target -> marchValue(context, origin, target))
                .max()
                .orElse(0);
    }

    private static boolean holdsEveryPlanet(Player seat, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .allMatch(planet -> seat.getPlanets().contains(planet.getName()));
    }

    private static double departingShare(Context context, Tile origin, List<UnitMove> moves) {
        List<UnitMove> fromOrigin = moves.stream()
                .filter(move -> move.origin().equals(origin.getPosition()))
                .toList();
        double stationed = fleetCost(context.seat, context.stageGroup(origin));
        double ships =
                stationed <= 0 ? 0 : Math.min(1, fleetCost(context.seat, departingShips(fromOrigin)) / stationed);
        int ground = BoardView.groundForces(BoardView.space(origin), context.seat);
        double cargo = ground <= 0 ? 0 : Math.min(1, (double) unitCount(groundIn(fromOrigin)) / ground);
        return Math.max(ships, cargo);
    }

    private static double styxMarchForfeit(Context context, TacticalPlan plan) {
        Optional<Tile> styx = styxToTake(context);
        if (styx.isEmpty() || plan.target().equals(styx.get().getPosition())) return 0;
        Tile target = context.game.getTileByPosition(plan.target());
        double forfeit = 0;
        for (String position : departingShips(plan.moves()).stream()
                .map(UnitMove::origin)
                .distinct()
                .toList()) {
            Tile origin = context.game.getTileByPosition(position);
            if (origin == null || origin == styx.get()) continue;
            if (!origin.isFracture()
                    && !context.marchesFrom(position)
                    && !(takesStyx(context) && FractureCampaign.isDock(context.game, context.seat, origin))) continue;
            if (plan.kind() == Kind.STAGE && target != null && closerTo(context, styx.get(), target, origin)) continue;
            double stationed = fleetCost(context.seat, context.stageGroup(origin));
            if (stationed <= 0) continue;
            List<UnitMove> leavingShips = departingShips(plan.moves()).stream()
                    .filter(move -> move.origin().equals(position))
                    .toList();
            double leaving = fleetCost(context.seat, leavingShips);
            double charge = takesStyx(context) && target != null && closerTo(context, styx.get(), target, origin)
                    ? -marchGain(context, origin, target, styx.get(), leavingShips)
                    : 1;
            forfeit += marchValue(context, origin, styx.get()) * Math.min(1, leaving / stationed) * charge;
        }
        return forfeit;
    }

    private static double marchGain(Context context, Tile origin, Tile destination, Tile styx, List<UnitMove> ships) {
        if (StyxBreach.isBreach(context, destination) && systemsTo(context, origin, styx) == Integer.MAX_VALUE)
            return 0;
        double before = styxShare(context, origin, styx, ships, true);
        return before <= 0 ? 0 : styxShare(context, destination, styx, ships, false) / before - 1;
    }

    public static boolean isMarchStep(Game game, Player seat, TacticalPlan plan) {
        if (plan.kind() != Kind.STAGE) return false;
        Context context = new Context(game, seat);
        Optional<Tile> styx = styxToTake(context);
        Tile target = game.getTileByPosition(plan.target());
        if (styx.isEmpty() || target == null) return false;
        int systems = routeSystems(context, target, styx.get());
        if (systems == Integer.MAX_VALUE || !takesStyx(context) && systems > FRACTURE_STAGE_LEAD) return false;
        List<String> origins = departingShips(plan.moves()).stream()
                .map(UnitMove::origin)
                .distinct()
                .toList();
        return !origins.isEmpty()
                && origins.stream()
                        .map(game::getTileByPosition)
                        .allMatch(origin -> origin != null && closerTo(context, styx.get(), target, origin));
    }

    private static Optional<Tile> styxToTake(Context context) {
        return FracturePrize.tiles(context.game).stream()
                .filter(tile -> tile.getPlanetUnitHolders().stream()
                        .anyMatch(planet -> FracturePrize.isStyx(planet)
                                && !context.seat.getPlanets().contains(planet.getName())))
                .findFirst();
    }

    private static boolean closerTo(Context context, Tile goal, Tile next, Tile origin) {
        if (takesStyx(context)) return routeSystems(context, next, goal) < routeSystems(context, origin, goal);
        int beyond = FRACTURE_STAGE_LEAD + 2;
        return Math.min(beyond, systemsTo(context, next, goal)) < Math.min(beyond, systemsTo(context, origin, goal));
    }

    private static int routeSystems(Context context, Tile from, Tile styx) {
        int systems = systemsTo(context, from, styx);
        if (systems != Integer.MAX_VALUE || !StyxBreach.plansWallBreaks(context.seat)) return systems;
        return StyxBreach.systemsPastWeakWall(context, from, styx);
    }

    private static double marchValue(Context context, Tile origin, Tile styx) {
        return context.marchValues.computeIfAbsent(origin.getPosition() + "#" + styx.getPosition(), key -> {
            Player opponent = singleOpponent(context.game, context.seat, styx);
            if (opponent == null) return 0.0;
            String position = origin.getPosition();
            UnitHolder space = BoardView.space(origin);
            List<UnitMove> cargo = BoardView.GROUND_FORCES.stream()
                    .filter(type -> BoardView.count(space, context.seat, type) > 0)
                    .map(type ->
                            new UnitMove(position, BoardView.SPACE, type, BoardView.count(space, context.seat, type)))
                    .toList();
            double future = futureScore(context, styx, opponent, origin, List.of(), cargo);
            if (belowStageBar(context, future, styx, opponent)) return 0.0;
            if (revertsStyxTake(context, styx))
                return stepShare(context, origin, styx, context.stageGroup(origin)) * future;
            return styxShare(context, origin, styx, context.stageGroup(origin), true) * future;
        });
    }

    private static int stepsToTarget(Context context, Tile from, Tile target, UnitType type, int maxSteps) {
        for (int steps = 1; steps <= maxSteps; steps++) {
            if (context.reachesOnward(from, target, type, steps)) return steps;
        }
        return maxSteps + 1;
    }

    static Optional<Gathering> gather(Context context, Tile target, Tile staging, int lead) {
        Player seat = context.seat;
        List<Contribution> contributions = new ArrayList<>();
        for (Tile origin : context.origins()) {
            if (origin == staging || origin == target) continue;
            contribution(context, target, staging, origin, lead).ifPresent(contributions::add);
        }
        contributions.sort(Comparator.comparingDouble((Contribution found) -> found.shipCost(seat))
                .reversed());
        Player opponent = singleOpponent(context.game, seat, target);
        boolean keepsHauler = opponent == null || !skipsStyxTake(context, opponent, target);
        Optional<Gathering> byCost =
                gathering(context, staging, fitTogether(context, staging, contributions, keepsHauler));
        Optional<Contribution> hauler = contributions.stream()
                .filter(found -> !found.cargo().isEmpty())
                .max(Comparator.comparingInt((Contribution found) -> count(found.cargo()))
                        .thenComparingDouble(found -> found.shipCost(seat)));
        if (!keepsHauler || opponent == null || hauler.isEmpty() || !planetsToTake(context, target)) return byCost;
        if (byCost.isPresent() && byCost.get().contributions().contains(hauler.get())) return byCost;
        List<Contribution> haulerFirst = new ArrayList<>(List.of(hauler.get()));
        contributions.stream().filter(found -> found != hauler.get()).forEach(haulerFirst::add);
        Optional<Gathering> carrying = gathering(context, staging, fitTogether(context, staging, haulerFirst, true));
        if (carrying.isEmpty() || byCost.isEmpty()) return byCost.isPresent() ? byCost : carrying;
        double costFirst = futureScore(
                context,
                target,
                opponent,
                staging,
                byCost.get().ships(),
                byCost.get().cargo());
        double cargoFirst = futureScore(
                context,
                target,
                opponent,
                staging,
                carrying.get().ships(),
                carrying.get().cargo());
        return cargoFirst > costFirst ? carrying : byCost;
    }

    private static Optional<Gathering> gathering(Context context, Tile staging, List<Contribution> kept) {
        if (kept.isEmpty()) return Optional.empty();
        double cost =
                kept.stream().mapToDouble(found -> found.shipCost(context.seat)).sum();
        return Optional.of(new Gathering(staging, kept, cost, 0));
    }

    private static boolean planetsToTake(Context context, Tile target) {
        return !enemyPlanets(context.game, context.seat, target).isEmpty()
                || !freePlanetsIn(context, target).isEmpty();
    }

    private static List<Contribution> fitTogether(
            Context context, Tile staging, List<Contribution> ordered, boolean keepsHauler) {
        Predicate<List<Contribution>> fits =
                chosen -> !exceedsFleetSupply(context, staging, chosen) && reachTogether(context, staging, chosen);
        List<Contribution> kept = new ArrayList<>();
        for (Contribution next : ordered) {
            if (kept.size() >= MAX_ORIGINS) break;
            kept.add(next);
            if (fits.test(kept)) continue;
            kept.removeLast();
            if (!keepsHauler || next.cargo().isEmpty()) continue;
            List<Contribution> roomMade = roomForHauler(context, staging, kept, next);
            if (!roomMade.isEmpty() && fits.test(roomMade)) {
                kept.clear();
                kept.addAll(roomMade);
            }
        }
        return kept;
    }

    private static List<Contribution> roomForHauler(
            Context context, Tile staging, List<Contribution> kept, Contribution hauler) {
        Player seat = context.seat;
        List<Contribution> haulers = new ArrayList<>(
                kept.stream().filter(found -> !found.cargo().isEmpty()).toList());
        haulers.add(hauler);
        List<Contribution> warshipsOnly =
                kept.stream().filter(found -> found.cargo().isEmpty()).toList();
        if (warshipsOnly.isEmpty()) return List.of();
        List<UnitMove> haulerMoves =
                haulers.stream().flatMap(found -> found.moves().stream()).toList();
        int room = FleetLimit.ships(seat) - fleetSlotsAfter(context, staging, haulerMoves);
        if (room < 0) return List.of();
        List<UnitMove> union =
                warshipsOnly.stream().flatMap(found -> found.ships().stream()).toList();
        List<UnitMove> fitted = FleetSupplyFit.fit(
                union,
                room,
                false,
                type -> cost(seat, type),
                type -> BoardView.capacity(seat, type),
                FighterWings.flies(context.game, seat) ? FighterWings.perFleetSlot(seat) : 0);
        List<Contribution> result = new ArrayList<>();
        for (Contribution found : kept) {
            if (!found.cargo().isEmpty()) {
                result.add(found);
                continue;
            }
            List<UnitMove> ships = movesFrom(found.origin(), fitted);
            if (ships.isEmpty()) continue;
            legalMoves(context, found.origin(), staging, ships)
                    .ifPresent(moves -> result.add(new Contribution(found.origin(), ships, List.of(), moves)));
        }
        result.add(hauler);
        return result;
    }

    static <T> List<T> keepEachThatFits(List<T> candidates, int limit, Predicate<List<T>> fits) {
        List<T> kept = new ArrayList<>();
        for (T candidate : candidates) {
            if (kept.size() >= limit) break;
            kept.add(candidate);
            if (!fits.test(kept)) kept.removeLast();
        }
        return kept;
    }

    private static boolean reachTogether(Context context, Tile staging, List<Contribution> contributions) {
        List<UnitMove> departing =
                contributions.stream().flatMap(found -> found.moves().stream()).toList();
        return context.withinMoveBoosts(staging, departing);
    }

    private static boolean exceedsFleetSupply(Context context, Tile staging, List<Contribution> contributions) {
        List<UnitMove> moving =
                contributions.stream().flatMap(found -> found.moves().stream()).toList();
        return exceedsFleetAfter(context, staging, moving);
    }

    private static Optional<Contribution> contribution(
            Context context, Tile target, Tile staging, Tile origin, int lead) {
        Game game = context.game;
        Player seat = context.seat;
        List<UnitMove> arriving = reachingShips(context, origin, staging, countsOf(context.stageGroup(origin)));
        List<UnitMove> slow = arriving.stream()
                .filter(move -> context.reachesOnward(staging, target, move.type(), lead))
                .filter(move -> !context.reaches(origin, target, move.type()))
                .filter(move -> advances(context, staging, origin, target, move.type(), lead))
                .toList();
        if (context.boostsOneShip()) slow = withOneBoostedShip(context, staging, target, slow, lead);
        if (slow.isEmpty()) return Optional.empty();
        List<UnitMove> gathered = new ArrayList<>(slow);
        if (lead > 1) gathered.addAll(escorts(context, staging, target, arriving, slow, lead));
        boolean planetsToTake = !enemyPlanets(game, seat, target).isEmpty()
                || !freePlanetsIn(context, target).isEmpty()
                || entersTheFractureToStrike(context, target);
        int room = FleetLimit.ships(seat) - fleetSlotsAfter(context, staging, List.of());
        if (room <= 0) return Optional.empty();
        boolean haul = planetsToTake
                && !availableGroundForces(game, seat, origin, context.defense(), gathered)
                        .isEmpty();
        List<UnitMove> ships = FleetSupplyFit.fit(
                gathered,
                room,
                haul && (lead == 1 || !revertsStyxTake(context, target)),
                type -> cost(seat, type),
                type -> BoardView.capacity(seat, type),
                FighterWings.flies(game, seat) ? FighterWings.perFleetSlot(seat) : 0);
        if (ships.isEmpty()) return Optional.empty();
        int capacity = capacityOf(seat, ships);
        int groundRoom =
                lead > 1 && revertsStyxTake(context, target) ? Math.min(capacity, FractureCampaign.INFANTRY) : capacity;
        List<UnitMove> cargo = planetsToTake
                ? take(availableGroundForces(game, seat, origin, context.defense(), ships), groundRoom)
                : List.of();
        List<UnitMove> group = new ArrayList<>(ships);
        if (lead > 1) group.addAll(fightersAboard(context, origin, capacity - count(cargo)));
        List<UnitMove> departing = new ArrayList<>(group);
        departing.addAll(cargo);
        return legalMoves(context, origin, staging, departing)
                .map(moves -> new Contribution(origin, group, cargo, moves));
    }

    // TODO: the one boosted ship is allowed per origin, not per gathering
    private static List<UnitMove> withOneBoostedShip(
            Context context, Tile staging, Tile target, List<UnitMove> ships, int lead) {
        List<UnitMove> kept = new ArrayList<>();
        UnitMove boosted = null;
        for (UnitMove move : ships) {
            if (context.reachesOnwardUnboosted(staging, target, move.type(), lead)) {
                kept.add(move);
            } else if (boosted == null || cost(context.seat, move.type()) > cost(context.seat, boosted.type())) {
                boosted = move;
            }
        }
        if (boosted != null) kept.add(new UnitMove(boosted.origin(), boosted.holder(), boosted.type(), 1));
        return kept;
    }

    private static boolean advances(Context context, Tile staging, Tile origin, Tile target, UnitType type, int lead) {
        if (lead == 1) return true;
        if (takesStyx(context, target)) return closerTo(context, target, staging, origin);
        return stepsToTarget(context, staging, target, type, lead)
                < stepsToTarget(context, origin, target, type, lead + 1);
    }

    private static List<UnitMove> escorts(
            Context context, Tile staging, Tile target, List<UnitMove> arriving, List<UnitMove> slow, int lead) {
        return arriving.stream()
                .filter(move -> !slow.contains(move))
                .filter(move -> move.type() != UnitType.Fighter)
                .filter(move -> context.boostsOneShip()
                        ? context.reachesOnwardUnboosted(staging, target, move.type(), lead)
                        : context.reachesOnward(staging, target, move.type(), lead))
                .toList();
    }

    private static boolean entersTheFractureToStrike(Context context, Tile target) {
        return target.isFracture()
                && target.getPlanetUnitHolders().isEmpty()
                && FracturePrize.interest(context.game, context.seat) > 0;
    }

    private static List<UnitMove> fightersAboard(Context context, Tile origin, int room) {
        int fighters = Math.min(room, BoardView.count(BoardView.space(origin), context.seat, UnitType.Fighter));
        if (fighters <= 0) return List.of();
        return List.of(new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, fighters));
    }

    private static int count(List<UnitMove> moves) {
        return moves.stream().mapToInt(UnitMove::count).sum();
    }

    static double counterAt(Context context, Gathering gathering, Player opponent) {
        Defenders after = context.defense().defendersAt(gathering.staging());
        for (UnitMove move : gathering.ships()) after = after.plusShips(move.type(), move.count(), 0);
        return context.defense()
                .counterstrike(gathering.staging(), after, List.of(), STAGE_SHIP_STAKE * gathering.cost(), 0, opponent);
    }

    static Optional<TacticalPlan> stagePlan(Context context, Tile target, Player opponent, Gathering gathering) {
        Player seat = context.seat;
        Tile staging = gathering.staging();
        boolean progress = marchProgress(seat) && isNeutralStyx(context, target, opponent);
        if (progress && !everyOriginCloser(context, target, gathering)) return Optional.empty();
        double future = futureScore(context, target, opponent, staging, gathering.ships(), gathering.cargo());
        if (belowStageBar(context, future, target, opponent)) return Optional.empty();
        boolean diplomacy = context.defense().standings().holdsUnplayedDiplomacy(opponent)
                && target.getPlanetUnitHolders().stream()
                        .anyMatch(planet -> BoardView.controller(context.game, planet.getName()) == opponent
                                && !context.game.mecatols().contains(planet.getName()));
        List<UnitMove> moves = merge(gathering.contributions().stream()
                .flatMap(found -> found.moves().stream())
                .toList());
        int farthest = gathering.contributions().stream()
                .flatMap(found -> found.ships().stream()
                        .filter(move -> move.type() != UnitType.Fighter)
                        .map(move -> context.distance(found.origin(), staging, move.type())))
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
        double leaving = gathering.contributions().stream()
                .mapToDouble(found -> progress
                        ? releasedLeaveCost(context, found)
                        : context.defense().leaveCost(found.origin(), found.moves()))
                .sum();
        double score = stageShare(context, target, opponent, gathering) * future * (diplomacy ? DIPLOMACY_DISCOUNT : 1)
                - (progress ? stationedMarch(context, target, opponent, staging) : 0)
                - gathering.counter()
                - leaving
                + context.departureLoss(staging, moves)
                - DISTANCE_COST * farthest
                - groupMoveCost(opponent, moves)
                - stagingHaulerPenalty(context, target, opponent, gathering);
        TacticalPlan plan =
                riftPriced(context, new TacticalPlan(Kind.STAGE, staging.getPosition(), moves, Map.of(), score));
        return afterCannon(
                context,
                staging,
                plan.withScore(PlayAreaNotes.adjustedScore(context.game, seat, staging, plan)
                        + SetupHint.bonusFor(context.hints, plan)));
    }

    private static boolean everyOriginCloser(Context context, Tile styx, Gathering gathering) {
        return gathering.contributions().stream()
                .allMatch(found -> closerTo(context, styx, gathering.staging(), found.origin()));
    }

    private static double releasedLeaveCost(Context context, Contribution found) {
        double cost = context.defense().leaveCost(found.origin(), found.moves());
        return Math.max(0, cost - marchRelease(context, found.origin()));
    }

    static double stationedMarch(Context context, Tile styx, Player opponent, Tile staging) {
        List<UnitMove> stationed = context.stageGroup(staging);
        if (stationed.isEmpty()) return 0;
        double future = futureScore(context, styx, opponent, staging, List.of(), List.of());
        if (future <= 0) return 0;
        return styxShare(context, staging, styx, stationed, false) * future;
    }

    static double marchRelease(Context context, Tile origin) {
        if (!marchProgress(context.seat)
                || !takesStyx(context)
                || !FracturePrize.hasIngress(origin)
                || !context.marchesFrom(origin.getPosition())
                || GameHorizon.likelyLastRound(context.game, context.seat)) return 0;
        return styxToTake(context)
                .map(styx -> MARCH_RELEASE_SHARE * styxPlanetsPrize(context, styx))
                .orElse(0.0);
    }

    private static double styxPlanetsPrize(Context context, Tile styx) {
        return styx.getPlanetUnitHolders().stream()
                .filter(planet -> !context.seat.getPlanets().contains(planet.getName()))
                .mapToDouble(planet ->
                        BoardView.planetValue(planet) + FracturePrize.gain(context.game, context.seat, planet))
                .sum();
    }

    private static double groupMoveCost(Player opponent, List<UnitMove> moves) {
        return opponent.isNeutral() ? 0 : GROUP_MOVE_COST * (movedNonFighterShips(moves) - 1);
    }

    private static double stagingHaulerPenalty(Context context, Tile target, Player opponent, Gathering gathering) {
        if (isNeutralStyx(context, target, opponent) && canFetch(context)) return 0;
        return emptyHaulerPenalty(context.seat, gathering);
    }

    private static double emptyHaulerPenalty(Player seat, Gathering gathering) {
        return gathering.contributions().stream()
                .mapToDouble(found -> CapacityUse.emptyHaulerPenalty(seat, found.moves()))
                .sum();
    }

    static double futureScore(
            Context context, Tile target, Player opponent, Tile staging, List<UnitMove> group, List<UnitMove> cargo) {
        return futureScore(context, target, opponent, staging, group, cargo, List.of());
    }

    static double futureScore(
            Context context,
            Tile target,
            Player opponent,
            Tile staging,
            List<UnitMove> group,
            List<UnitMove> cargo,
            List<UnitMove> departed) {
        String key = target.getPosition() + "#" + staging.getPosition() + "#"
                + BoardView.ships(BoardView.space(staging), context.seat) + "#" + group + "#" + cargo;
        if (!departed.isEmpty()) key += "#" + departed;
        Double known = context.futureScores.get(key);
        if (known != null) return known;
        double score = gatesStageFuture(context, target, staging, group)
                ? GameHorizon.applyFutureBonus(
                        context.game,
                        context.seat,
                        () -> computeFuture(context, target, opponent, staging, group, cargo, departed))
                : computeFuture(context, target, opponent, staging, group, cargo, departed);
        context.futureScores.put(key, score);
        return score;
    }

    private static boolean gatesStageFuture(Context context, Tile target, Tile staging, List<UnitMove> group) {
        return noLaterAction(context.seat) || !followsUpThisRound(context, target, staging, group);
    }

    private static boolean followsUpThisRound(Context context, Tile target, Tile staging, List<UnitMove> group) {
        Set<UnitType> types = EnumSet.noneOf(UnitType.class);
        BoardView.ships(BoardView.space(staging), context.seat).forEach((type, count) -> {
            if (count > 0) types.add(type);
        });
        group.forEach(move -> types.add(move.type()));
        types.remove(UnitType.Fighter);
        return types.stream().anyMatch(type -> context.reachesOnward(staging, target, type, 1));
    }

    private static boolean noLaterAction(Player seat) {
        return seat.isPassed() || seat.getTacticalCC() < 2;
    }

    private static double computeFuture(
            Context context,
            Tile target,
            Player opponent,
            Tile staging,
            List<UnitMove> group,
            List<UnitMove> cargo,
            List<UnitMove> departed) {
        Game game = context.game;
        Player seat = context.seat;
        Map<UnitType, Integer> staged = new EnumMap<>(UnitType.class);
        staged.putAll(BoardView.ships(BoardView.space(staging), seat));
        group.forEach(move -> staged.merge(move.type(), move.count(), Integer::sum));
        boolean styx = isNeutralStyx(context, target, opponent);
        Map<UnitType, Integer> carried = styx ? groundWithStaging(context, staging, cargo) : countsOf(cargo);
        RiftRisk.Survivors arriving = leavesARift(context, staging)
                ? RiftRisk.expectedSurvivors(seat, staged, carried, type -> cost(seat, type))
                : new RiftRisk.Survivors(staged, carried);
        Map<UnitType, Integer> ships = arriving.ships();
        Map<UnitType, Integer> ground = arriving.ground();
        IncomingForces.IncomingForce reinforcement =
                context.defense().force(opponent, target, IncomingForces.Horizon.NEXT_ROUND);
        UnitHolder targetSpace = BoardView.space(target);
        Map<UnitType, Integer> extraShips = minus(reinforcement.ships(), BoardView.ships(targetSpace, opponent));
        Map<UnitType, Integer> waiting = new EnumMap<>(UnitType.class);
        BoardView.GROUND_FORCES.forEach(type -> waiting.put(type, BoardView.count(targetSpace, opponent, type)));
        Map<UnitType, Integer> extraGround = minus(reinforcement.ground(), waiting);
        double score = 0;
        Strike strike = null;
        for (boolean homeLandings : new boolean[] {true, false}) {
            StrikeRules rules = rules(context, target, opponent, homeLandings);
            strike = new Strike(
                    target,
                    opponent,
                    List.of(),
                    List.of(),
                    ships,
                    Map.of(),
                    ground,
                    extraShips,
                    extraGround,
                    rules,
                    Map.of());
            StrikeEstimate estimate = StrikeEvaluator.estimate(game, seat, strike);
            if (estimate.spaceWin() < rules.landMinWin()) {
                return opponent.isNeutral() && !revertsStyxTake(context, target)
                        ? gatheringProgress(context, strike, staging, group, cargo, departed)
                        : 0;
            }
            StrikeValue value = context.offense()
                    .evaluate(
                            strike,
                            estimate,
                            futureTerms(
                                    context,
                                    target,
                                    staging,
                                    estimate,
                                    cargo,
                                    concat(concat(group, departed), stationedAt(context, staging))),
                            true,
                            ATTACK_MIN_SCORE);
            boolean raidsAHome = isAnotherPlayersHome(game, seat, target)
                    && !estimate.landings().isEmpty();
            score = value.score();
            if (!raidsAHome || homeLandingJustified(context, opponent, value)) break;
        }
        double reached = score > 0 ? arriving.share() * score : score;
        return styx ? Math.max(reached, gatheringProgress(context, strike, staging, group, cargo, departed)) : reached;
    }

    private static List<UnitMove> stationedAt(Context context, Tile staging) {
        List<UnitMove> stationed = new ArrayList<>();
        BoardView.ships(BoardView.space(staging), context.seat).forEach((type, count) -> {
            if (count > 0) stationed.add(new UnitMove(staging.getPosition(), BoardView.SPACE, type, count));
        });
        return stationed;
    }

    private static ContextTerms futureTerms(
            Context context,
            Tile target,
            Tile staging,
            StrikeEstimate estimate,
            List<UnitMove> cargo,
            List<UnitMove> departed) {
        ContextTerms terms = context.seatTerms(target, estimate);
        if (!StyxBreach.isBreach(context, target)) return terms;
        return terms.withBreach(StyxBreach.value(context, target, List.of(staging), estimate, cargo, departed));
    }

    private static boolean leavesARift(Context context, Tile staging) {
        return pricesRiftParking(context.seat) && AnomalyRules.rollsLeaving(context.game, context.seat, staging);
    }

    private static boolean isNeutralStyx(Context context, Tile target, Player opponent) {
        return opponent.isNeutral() && takesStyx(context, target);
    }

    private static Map<UnitType, Integer> groundWithStaging(Context context, Tile staging, List<UnitMove> cargo) {
        Map<UnitType, Integer> ground = countsOf(cargo.stream()
                .filter(move -> !move.origin().equals(staging.getPosition()))
                .toList());
        Map<UnitType, Integer> brought = countsOf(cargo.stream()
                .filter(move -> move.origin().equals(staging.getPosition()))
                .toList());
        Map<UnitType, Integer> waiting = countsOf(stagingGround(context, staging));
        for (UnitType type : BoardView.GROUND_FORCES) {
            int count = Math.max(brought.getOrDefault(type, 0), waiting.getOrDefault(type, 0));
            if (count > 0) ground.merge(type, count, Integer::sum);
        }
        return ground;
    }

    private static List<UnitMove> stagingGround(Context context, Tile staging) {
        return availableGroundForces(context.game, context.seat, staging, context.defense(), List.of());
    }

    private static double gatheringProgress(
            Context context,
            Strike strike,
            Tile staging,
            List<UnitMove> group,
            List<UnitMove> cargo,
            List<UnitMove> departed) {
        boolean styx = isNeutralStyx(context, strike.target(), strike.opponent());
        Joined joiners = styx
                ? styxJoiners(context, strike.target(), staging, group, cargo, strike.ships(), departed)
                : new Joined(withJoiners(context, strike.target(), staging, group, strike.ships()), 0);
        boolean byStrike = styx
                && StyxStageByStrike.enabled(context.seat)
                && StyxStageByStrike.besideStyx(staging, strike.target());
        Strike joined = new Strike(
                strike.target(),
                strike.opponent(),
                List.of(),
                List.of(),
                joiners.ships(),
                Map.of(),
                byStrike ? withJoinedInfantry(strike.cargo(), joiners.ground()) : strike.cargo(),
                strike.extraDefenderShips(),
                strike.extraDefenderGround(),
                strike.rules(),
                Map.of());
        StrikeEstimate grown = StrikeEvaluator.estimate(context.game, context.seat, joined);
        double spaceWin = grown.spaceWin();
        double prize = stagePrize(context, strike.target(), strike.opponent());
        int defenders = defendingGround(strike);
        double gate = strike.rules().landMinWin();
        if (!styx) {
            return GatherProgress.value(prize, spaceWin, gate)
                    * GatherProgress.landingShare(unitCount(strike.cargo()), defenders);
        }
        double strength =
                GatherProgress.strengthShare(shipCost(context.seat, joiners.ships()), takingFleetCost(context));
        double later = GatherProgress.laterLandingShare(
                capacityOf(context.seat, joiners.ships()), defenders, canFetch(context));
        double landing =
                Math.max(GatherProgress.landingShare(unitCount(strike.cargo()) + joiners.ground(), defenders), later);
        double progress = GatherProgress.value(prize, spaceWin, gate, strength, styxShareAtGate(context)) * landing;
        if (!byStrike) return progress;
        int ground = unitCount(joined.cargo());
        return Math.min(
                progress, StyxStageByStrike.cap(prize, spaceWin, StyxStageByStrike.groundWin(grown, ground, later)));
    }

    private static Map<UnitType, Integer> withJoinedInfantry(Map<UnitType, Integer> cargo, int joinedGround) {
        if (joinedGround <= 0) return cargo;
        Map<UnitType, Integer> total = new EnumMap<>(UnitType.class);
        total.putAll(cargo);
        total.merge(UnitType.Infantry, joinedGround, Integer::sum);
        return total;
    }

    static StyxStageByStrike.Odds styxStackOdds(
            Context context, Tile styx, Player opponent, Tile stack, List<UnitMove> group, List<UnitMove> cargo) {
        Map<UnitType, Integer> ships = new EnumMap<>(UnitType.class);
        ships.putAll(BoardView.ships(BoardView.space(stack), context.seat));
        group.stream()
                .filter(move -> !BoardView.GROUND_FORCES.contains(move.type()))
                .forEach(move -> ships.merge(move.type(), move.count(), Integer::sum));
        Map<UnitType, Integer> ground = groundWithStaging(context, stack, cargo);
        Strike strike = new Strike(
                styx,
                opponent,
                List.of(),
                List.of(),
                ships,
                Map.of(),
                ground,
                Map.of(),
                Map.of(),
                rules(context, styx, opponent, true),
                Map.of());
        StrikeEstimate estimate = StrikeEvaluator.estimate(context.game, context.seat, strike);
        double later = GatherProgress.laterLandingShare(
                capacityOf(context.seat, ships), defendingGround(strike), canFetch(context));
        return new StyxStageByStrike.Odds(
                estimate.spaceWin(), StyxStageByStrike.groundWin(estimate, unitCount(ground), later));
    }

    static double styxSpaceWinAfterGrowth(
            Context context, Tile styx, Player opponent, Tile staging, List<UnitMove> group, List<UnitMove> cargo) {
        Map<UnitType, Integer> ships = new EnumMap<>(UnitType.class);
        ships.putAll(BoardView.ships(BoardView.space(staging), context.seat));
        group.stream()
                .filter(move -> !BoardView.GROUND_FORCES.contains(move.type()))
                .forEach(move -> ships.merge(move.type(), move.count(), Integer::sum));
        Joined joiners = styxJoiners(context, styx, staging, group, cargo, ships);
        Strike joined = new Strike(
                styx,
                opponent,
                List.of(),
                List.of(),
                joiners.ships(),
                Map.of(),
                withJoinedInfantry(groundWithStaging(context, staging, cargo), joiners.ground()),
                Map.of(),
                Map.of(),
                rules(context, styx, opponent, true),
                Map.of());
        return StrikeEvaluator.estimate(context.game, context.seat, joined).spaceWin();
    }

    private static double styxShareAtGate(Context context) {
        return AiExperiments.enabled(context.seat, AiExperiments.Experiment.STYX_MARCH_VALUE)
                ? GatherProgress.STYX_SHARE_AT_GATE
                : GatherProgress.SHARE_AT_GATE;
    }

    record Joined(Map<UnitType, Integer> ships, int ground) {}

    static Joined styxJoiners(
            Context context,
            Tile target,
            Tile staging,
            List<UnitMove> group,
            List<UnitMove> cargo,
            Map<UnitType, Integer> ships) {
        return styxJoiners(context, target, staging, group, cargo, ships, List.of());
    }

    static Joined styxJoiners(
            Context context,
            Tile target,
            Tile staging,
            List<UnitMove> group,
            List<UnitMove> cargo,
            Map<UnitType, Integer> ships,
            List<UnitMove> departed) {
        Game game = context.game;
        Player seat = context.seat;
        Map<UnitType, Integer> joined = new EnumMap<>(UnitType.class);
        joined.putAll(ships);
        int room = FleetLimit.ships(seat) - nonFighterCount(joined);
        if (room <= 0) return new Joined(joined, 0);
        Map<String, Tile> origins = new LinkedHashMap<>();
        Map<String, Map<UnitType, Integer>> idle = new LinkedHashMap<>();
        for (Tile origin : context.origins()) {
            if (origin == staging || origin == target) continue;
            Map<UnitType, Integer> left = idleAt(context, origin, concat(group, departed));
            if (left.isEmpty()) continue;
            origins.put(origin.getPosition(), origin);
            idle.put(origin.getPosition(), left);
        }
        if (idle.isEmpty()) return new Joined(joined, 0);
        Map<String, Map<UnitType, Integer>> within = MoveBudget.shipsWithin(
                game,
                seat,
                target,
                Journey.nextRound(),
                origin -> idle.containsKey(origin.getPosition()),
                type -> cost(seat, type),
                room,
                Set.of(),
                StyxBreach.cleared(context, staging));
        int ground = 0;
        int slotsLeft = room;
        for (Map.Entry<String, Map<UnitType, Integer>> found : within.entrySet()) {
            Tile origin = origins.get(found.getKey());
            Map<UnitType, Integer> left = idle.get(found.getKey());
            if (origin == null || left == null) continue;
            List<UnitMove> moving = new ArrayList<>();
            for (Map.Entry<UnitType, Integer> ship : found.getValue().entrySet()) {
                if (ship.getKey() == UnitType.Fighter) continue;
                int count = Math.min(Math.min(ship.getValue(), left.getOrDefault(ship.getKey(), 0)), slotsLeft);
                if (count <= 0) continue;
                joined.merge(ship.getKey(), count, Integer::sum);
                moving.add(new UnitMove(origin.getPosition(), BoardView.SPACE, ship.getKey(), count));
                slotsLeft -= count;
            }
            int capacity = capacityOf(seat, moving);
            List<UnitMove> gone = concat(group, departed);
            int spareGround =
                    unitCount(availableGroundForces(game, seat, origin, context.defense(), concat(gone, moving)))
                            - Math.max(movedGround(cargo, origin), movedGround(departed, origin));
            int carried = Math.clamp(spareGround, 0, capacity);
            ground += carried;
            int flown = found.getValue().getOrDefault(UnitType.Fighter, 0);
            int fighters = Math.min(
                    capacity - carried + flown,
                    stationedFighters(context, origin) - movedFrom(gone, origin, UnitType.Fighter));
            if (fighters > 0) joined.merge(UnitType.Fighter, fighters, Integer::sum);
        }
        return new Joined(joined, ground);
    }

    private static double shipCost(Player seat, Map<UnitType, Integer> ships) {
        return ships.entrySet().stream()
                .mapToDouble(entry -> entry.getValue() * cost(seat, entry.getKey()))
                .sum();
    }

    private static int capacityOf(Player seat, Map<UnitType, Integer> ships) {
        return ships.entrySet().stream()
                .filter(entry -> entry.getKey() != UnitType.Fighter)
                .mapToInt(entry -> entry.getValue() * BoardView.capacity(seat, entry.getKey()))
                .sum();
    }

    static double takingFleetCost(Context context) {
        Player seat = context.seat;
        return FractureCampaign.fleet(context.game, seat).entrySet().stream()
                .mapToDouble(entry -> entry.getValue() * cost(seat, entry.getKey()))
                .sum();
    }

    static boolean canFetch(Context context) {
        if (context.canFetch == null) context.canFetch = fetchesGroundForces(context);
        return context.canFetch;
    }

    private static boolean fetchesGroundForces(Context context) {
        if (FractureCampaign.dock(context.game, context.seat).isPresent()) return true;
        return context.origins().stream()
                .anyMatch(origin -> !availableGroundForces(
                                context.game, context.seat, origin, context.defense(), List.of())
                        .isEmpty());
    }

    private static int defendingGround(Strike strike) {
        int waiting = strike.target().getPlanetUnitHolders().stream()
                .mapToInt(planet -> BoardView.GROUND_FORCES.stream()
                        .mapToInt(type -> BoardView.count(planet, strike.opponent(), type))
                        .sum())
                .sum();
        return waiting + unitCount(strike.extraDefenderGround());
    }

    private static int unitCount(Map<UnitType, Integer> units) {
        return units.values().stream().mapToInt(Integer::intValue).sum();
    }

    static Map<UnitType, Integer> withJoiners(
            Context context, Tile target, Tile staging, List<UnitMove> group, Map<UnitType, Integer> ships) {
        Map<UnitType, Integer> joined = new EnumMap<>(UnitType.class);
        joined.putAll(ships);
        int room = FleetLimit.ships(context.seat) - nonFighterCount(joined);
        Map<String, Tile> origins = new LinkedHashMap<>();
        Map<String, Map<UnitType, Integer>> idle = new LinkedHashMap<>();
        for (Tile origin : context.origins()) {
            if (origin == staging || origin == target) continue;
            Map<UnitType, Integer> left = idleAt(context, origin, group);
            if (left.isEmpty()) continue;
            origins.put(origin.getPosition(), origin);
            idle.put(origin.getPosition(), left);
        }
        context.arriving(staging, idle, room).forEach((position, arriving) -> {
            int capacity = 0;
            for (Map.Entry<UnitType, Integer> ship : arriving.entrySet()) {
                if (ship.getKey() == UnitType.Fighter) continue;
                joined.merge(ship.getKey(), ship.getValue(), Integer::sum);
                capacity += ship.getValue() * BoardView.capacity(context.seat, ship.getKey());
            }
            Tile origin = origins.get(position);
            int fighters =
                    Math.min(capacity, stationedFighters(context, origin) - movedFrom(group, origin, UnitType.Fighter));
            if (fighters > 0) joined.merge(UnitType.Fighter, fighters, Integer::sum);
        });
        return joined;
    }

    private static Map<UnitType, Integer> idleAt(Context context, Tile origin, List<UnitMove> group) {
        Map<UnitType, Integer> idle = new EnumMap<>(UnitType.class);
        countsOf(context.stageGroup(origin)).forEach((type, count) -> {
            int left = count - movedFrom(group, origin, type);
            if (type != UnitType.Fighter && left > 0) idle.put(type, left);
        });
        return idle;
    }

    private static int movedGround(List<UnitMove> cargo, Tile origin) {
        return cargo.stream()
                .filter(move -> move.origin().equals(origin.getPosition()))
                .filter(move -> BoardView.GROUND_FORCES.contains(move.type()))
                .mapToInt(UnitMove::count)
                .sum();
    }

    private static int stationedFighters(Context context, Tile origin) {
        return context.stageGroup(origin).stream()
                .filter(move -> move.type() == UnitType.Fighter)
                .mapToInt(UnitMove::count)
                .sum();
    }

    private static int movedFrom(List<UnitMove> group, Tile origin, UnitType type) {
        return group.stream()
                .filter(move -> move.type() == type && move.origin().equals(origin.getPosition()))
                .mapToInt(UnitMove::count)
                .sum();
    }

    private static int nonFighterCount(Map<UnitType, Integer> ships) {
        return ships.entrySet().stream()
                .filter(entry -> entry.getKey() != UnitType.Fighter)
                .mapToInt(Map.Entry::getValue)
                .sum();
    }

    private static Map<UnitType, Integer> minus(Map<UnitType, Integer> total, Map<UnitType, Integer> present) {
        Map<UnitType, Integer> extra = new EnumMap<>(UnitType.class);
        total.forEach((type, count) -> {
            int left = count - present.getOrDefault(type, 0);
            if (left > 0) extra.put(type, left);
        });
        return extra;
    }

    private static boolean isMecatol(Game game, Planet planet) {
        return game.mecatols().contains(planet.getName());
    }

    private static double unexploredValue(Context context, Tile tile, Planet planet, int infantry) {
        return BoardView.controller(context.game, planet.getName()) == null
                ? context.exploreValue(tile, planet, infantry, 0)
                : 0;
    }

    private static List<UnitMove> reachingShips(
            Context context, Tile origin, Tile tile, Map<UnitType, Integer> available) {
        return reachingShips(context, origin, tile, available, type -> cost(context.seat, type));
    }

    private static List<UnitMove> reachingShips(
            Context context,
            Tile origin,
            Tile tile,
            Map<UnitType, Integer> available,
            ToDoubleFunction<UnitType> value) {
        return spaceMoves(origin, context.arrivals(origin, tile, available, value));
    }

    private static ToDoubleFunction<UnitType> strikeShipValue(Context context, Tile tile, int cargoWaiting) {
        Player seat = context.seat;
        return type -> cost(seat, type) + TRANSPORT_SLOT_VALUE * Math.min(cargoWaiting, BoardView.capacity(seat, type));
    }

    private static Map<UnitType, Integer> stock(Collection<UnitType> types, ToIntFunction<UnitType> available) {
        Map<UnitType, Integer> counts = new EnumMap<>(UnitType.class);
        for (UnitType type : types) {
            int count = available.applyAsInt(type);
            if (count > 0) counts.put(type, count);
        }
        return counts;
    }

    static double cost(Player seat, UnitType type) {
        return BoardView.model(seat, type).map(UnitModel::getCost).orElse(0f);
    }

    private static SecretSlot makeAnExample(
            Game game,
            Player seat,
            Tile tile,
            Map<UnitType, Integer> bombarding,
            Optional<BombardmentRules.Target> bombardment) {
        if (!ImaginedTurn.unscoredSecrets(seat).containsKey(MAKE_AN_EXAMPLE) || bombardment.isEmpty()) {
            return SecretSlot.NONE;
        }
        if (!(tile.getUnitHolders().get(bombardment.get().planet()) instanceof Planet planet)) return SecretSlot.NONE;
        double chance = BombardmentRules.chanceToDestroyAll(
                seat, bombarding, planet, bombardment.get().defender());
        return SecretSlot.of(TradedSecretPoint.share(game, seat, tile, MAKE_AN_EXAMPLE, 1.0), chance);
    }

    private static double[] secretTerms(Game game, Player seat, Tile tile, SecretSlots combat, SecretSlot example) {
        List<SecretSlot> scored = Stream.of(combat.space(), combat.ground(), example)
                .filter(SecretSlot::scores)
                .toList();
        if (!TradedSecretPoint.gainsPoints(game, seat, tile, scored.size())) return new double[] {0, 0, 0};
        if (!TradedSecretPoint.winsOnlyTogether(game, seat, tile, scored.size())) {
            return new double[] {combat.space().points(), combat.ground().points(), example.points()};
        }
        double jointChance = scored.stream().mapToDouble(SecretSlot::chance).reduce(1.0, (left, right) -> left * right);
        double win = ScoringStakes.WIN_VALUE * jointChance;
        return combat.ground().scores() ? new double[] {0, win, 0} : new double[] {win, 0, 0};
    }

    static boolean isAnotherPlayersHome(Game game, Player seat, Tile tile) {
        return tile.isHomeSystem(game) && tile != seat.getHomeSystemTile();
    }

    private static boolean wantsToConquer(Game game, Player seat) {
        return game.getRevealedPublicObjectives().containsKey(CONQUER_THE_WEAK)
                && !ObjectivePolicy.hasScored(game, seat, CONQUER_THE_WEAK);
    }

    static double actionSecretBonus(
            Game game,
            Player seat,
            Tile tile,
            Player opponent,
            List<UnitMove> ships,
            boolean spaceCombat,
            boolean groundCombat) {
        Map<UnitType, Integer> moving = new EnumMap<>(UnitType.class);
        ships.forEach(move -> moving.merge(move.type(), move.count(), Integer::sum));
        return pointGaining(
                        game, seat, tile, secretSlots(game, seat, tile, opponent, moving, spaceCombat, groundCombat))
                .total();
    }

    static double[] secretBonuses(Game game, Player seat, Tile tile, Strike strike, StrikeEstimate estimate) {
        SecretSlots slots = pointGaining(game, seat, tile, secretSlots(game, seat, tile, strike, estimate));
        return new double[] {slots.space().points(), slots.ground().points()};
    }

    private static SecretSlots pointGaining(Game game, Player seat, Tile tile, SecretSlots slots) {
        return TradedSecretPoint.gainsPoints(game, seat, tile, slots.count()) ? slots : SecretSlots.NONE;
    }

    private static SecretSlots secretSlots(Game game, Player seat, Tile tile, Strike strike, StrikeEstimate estimate) {
        return secretSlots(
                game, seat, tile, strike.opponent(), strike.ships(), estimate.spaceCombat(), estimate.groundCombat());
    }

    private static SecretSlots secretSlots(
            Game game,
            Player seat,
            Tile tile,
            Player opponent,
            Map<UnitType, Integer> ships,
            boolean space,
            boolean ground) {
        if (!space && !ground) return SecretSlots.NONE;
        double wipe = space ? CannonWipeRules.chanceToWipe(game, seat, tile, opponent, ships) : 0;
        SecretSlots fought = allocatedSecrets(game, seat, tile, opponent, ships, space, ground, true, 0);
        if (wipe <= 0) return fought;
        SecretSlots wiped = allocatedSecrets(game, seat, tile, opponent, ships, space, ground, false, wipe);
        return wiped.total() > fought.total() ? wiped : fought;
    }

    private static SecretSlots allocatedSecrets(
            Game game,
            Player seat,
            Tile tile,
            Player opponent,
            Map<UnitType, Integer> ships,
            boolean space,
            boolean ground,
            boolean withDarkenTheSkies,
            double cannonWipe) {
        Set<String> held = ImaginedTurn.unscoredSecrets(seat).keySet();
        List<String> generic = new ArrayList<>();
        if (held.contains("sar")
                && !opponent.isNeutral()
                && opponent.getTotalVictoryPoints() == game.getHighestScore()) {
            generic.add("sar");
        }
        if (held.contains(BRAVE_THE_VOID) && tile.isAnomaly(game, seat)) generic.add(BRAVE_THE_VOID);
        if (withDarkenTheSkies
                && held.contains(DARKEN_THE_SKIES)
                && tile.isHomeSystem(game)
                && tile != seat.getHomeSystemTile()) {
            generic.add(DARKEN_THE_SKIES);
        }
        if (held.contains("baf")
                && seat.getPromissoryNotesInPlayArea().stream().anyMatch(note -> game.getPNOwner(note) == opponent)) {
            generic.add("baf");
        }
        List<String> spaceOnly = new ArrayList<>();
        if (space) {
            UnitHolder holder = BoardView.space(tile);
            int arriving = ships.entrySet().stream()
                            .filter(ship -> BoardView.MOVING_SHIPS.contains(ship.getKey()))
                            .mapToInt(Map.Entry::getValue)
                            .sum()
                    + BoardView.nonFighterShips(holder, seat);
            if (held.contains("uf") && ships.getOrDefault(UnitType.Flagship, 0) > 0) spaceOnly.add("uf");
            if (held.contains("dyp") && arriving >= DEMONSTRATION_SHIPS) spaceOnly.add("dyp");
            if (held.contains(DESTROY_THEIR_GREATEST_SHIP)
                    && !opponent.isNeutral()
                    && BoardView.count(holder, opponent, UnitType.Flagship)
                                    + BoardView.count(holder, opponent, UnitType.Warsun)
                            > 0) {
                spaceOnly.add(DESTROY_THEIR_GREATEST_SHIP);
            }
        }
        SecretSlot bestSpaceOnly = best(
                best(
                        secretSlots(game, seat, tile, opponent, spaceOnly).stream()
                                .findFirst()
                                .orElse(SecretSlot.NONE),
                        space ? barrageSlot(game, seat, tile, opponent, ships) : SecretSlot.NONE),
                cannonWipeSlot(game, seat, tile, cannonWipe));
        List<SecretSlot> genericSlots = secretSlots(game, seat, tile, opponent, generic);
        SecretSlot firstGeneric = genericSlots.isEmpty() ? SecretSlot.NONE : genericSlots.get(0);
        SecretSlot secondGeneric = genericSlots.size() < 2 ? SecretSlot.NONE : genericSlots.get(1);
        if (space && ground) {
            return bestSpaceOnly.points() >= secondGeneric.points()
                    ? new SecretSlots(bestSpaceOnly, firstGeneric)
                    : new SecretSlots(firstGeneric, secondGeneric);
        }
        if (space) return new SecretSlots(best(bestSpaceOnly, firstGeneric), SecretSlot.NONE);
        return new SecretSlots(SecretSlot.NONE, firstGeneric);
    }

    private static SecretSlot best(SecretSlot first, SecretSlot second) {
        return second.points() > first.points() ? second : first;
    }

    private static SecretSlot cannonWipeSlot(Game game, Player seat, Tile tile, double chance) {
        if (chance <= 0) return SecretSlot.NONE;
        return SecretSlot.of(
                TradedSecretPoint.share(game, seat, tile, CannonWipeRules.TURN_THEIR_FLEETS_TO_DUST, 1.0), chance);
    }

    private static List<SecretSlot> secretSlots(
            Game game, Player seat, Tile tile, Player opponent, List<String> secrets) {
        return secrets.stream()
                .map(secret -> SecretSlot.of(secretShare(game, seat, tile, opponent, secret), 1.0))
                .sorted(Comparator.comparingDouble(SecretSlot::points).reversed())
                .toList();
    }

    private static double secretShare(Game game, Player seat, Tile tile, Player opponent, String secret) {
        double share =
                opponent.isNeutral() && NEUTRAL_TARGET_SECRETS.contains(secret) ? 1.0 : secretShare(game, seat, secret);
        return TradedSecretPoint.share(game, seat, tile, secret, share);
    }

    private static double secretShare(Game game, Player seat, String secret) {
        double desperation = Desperation.actionSecretFactor(game, seat);
        if (WHOLE_POINT_SECRETS.contains(secret)) return desperation;
        return ActionSecretTiming.pursueNow(game, seat, secret) ? desperation : PATIENT_SHARE;
    }

    private static SecretSlot barrageSlot(
            Game game, Player seat, Tile tile, Player opponent, Map<UnitType, Integer> arriving) {
        if (!PrecisionRules.held(seat)) return SecretSlot.NONE;
        Map<UnitType, Integer> present = new EnumMap<>(BoardView.ships(BoardView.space(tile), seat));
        arriving.forEach((type, count) -> present.merge(type, count, Integer::sum));
        double chance = PrecisionRules.chanceToClear(
                seat, present, BoardView.count(BoardView.space(tile), opponent, UnitType.Fighter));
        if (chance <= 0) return SecretSlot.NONE;
        return SecretSlot.of(secretShare(game, seat, tile, opponent, PrecisionRules.FIGHT_WITH_PRECISION), chance);
    }

    private record SecretSlot(double points, double chance) {

        static final SecretSlot NONE = new SecretSlot(0, 0);

        static SecretSlot of(double share, double chance) {
            return new SecretSlot(ObjectiveValue.VICTORY_POINT_VALUE * share * chance, chance);
        }

        boolean scores() {
            return chance > 0;
        }
    }

    private record SecretSlots(SecretSlot space, SecretSlot ground) {

        static final SecretSlots NONE = new SecretSlots(SecretSlot.NONE, SecretSlot.NONE);

        double total() {
            return space.points() + ground.points();
        }

        int count() {
            return (space.scores() ? 1 : 0) + (ground.scores() ? 1 : 0);
        }
    }

    private static Optional<TacticalPlan> produce(Context context, Tile tile) {
        Player seat = context.seat;
        if (!hasDock(seat, tile)) return Optional.empty();
        ProductionPlanner.BuildPlan build = ProductionPlanner.freeBuild(context.game, seat, tile, context.defense())
                .orElseGet(() -> context.buildPlan(tile));
        if (build.isEmpty()) return Optional.empty();
        double objectiveGain = context.builtGain(tile, build);
        boolean forScoring = build.scoring() || objectiveGain > 0;
        Optional<GroundShift> shift = groundShift(context, tile);
        boolean worthBuilding = build.units() >= ProductionPlanner.MIN_UNITS
                || build.totalCost() >= ProductionPlanner.MIN_BUILD_RESOURCES
                || forScoring
                || build.defense();
        if (!worthBuilding && shift.isEmpty()) return Optional.empty();
        TacticalPlan plan =
                new TacticalPlan(Kind.PRODUCE, tile.getPosition(), List.of(), Map.of(), build.value() + objectiveGain);
        return Optional.of(shift.map(found -> found.before(plan)).orElse(plan));
    }

    private record GroundShift(List<UnitMove> moves, String planet, int wanted, double value) {
        TacticalPlan before(TacticalPlan produce) {
            return new TacticalPlan(
                    produce.kind(), produce.target(), moves, Map.of(planet, wanted), produce.score() + value);
        }
    }

    private static Optional<GroundShift> groundShift(Context context, Tile tile) {
        if (BoardView.hasEnemyUnits(context.game, context.seat, tile)) return Optional.empty();
        return Stream.of(mechShift(context, tile), fringeShift(context, tile))
                .flatMap(Optional::stream)
                .max(Comparator.comparingDouble(GroundShift::value));
    }

    private static Optional<GroundShift> mechShift(Context context, Tile tile) {
        Player seat = context.seat;
        if (!mechanizes(seat)) return Optional.empty();
        Optional<Planet> bare = ownedPlanets(seat, tile)
                .filter(planet -> context.campaign().bareTargets().contains(planet))
                .findFirst();
        Optional<Planet> spare = ownedPlanets(seat, tile)
                .filter(planet -> BoardView.count(planet, seat, UnitType.Mech) >= 2)
                .findFirst();
        if (bare.isEmpty() || spare.isEmpty()) return Optional.empty();
        List<UnitMove> mech =
                List.of(new UnitMove(tile.getPosition(), spare.get().getName(), UnitType.Mech, 1));
        return shiftOnto(context, tile, bare.get(), mech, 1);
    }

    private static Optional<GroundShift> fringeShift(Context context, Tile tile) {
        Player seat = context.seat;
        if (!context.campaign().holdsFringe()) return Optional.empty();
        Optional<Planet> fringe = fringeIn(context, tile);
        if (fringe.isEmpty()) return Optional.empty();
        int missing = context.campaign().fringeDemand();
        List<UnitMove> spare = spareFromDocks(context, tile);
        if (missing <= 0 || spare.isEmpty()) return Optional.empty();
        return shiftOnto(context, tile, fringe.get(), spare, missing);
    }

    private static List<UnitMove> spareFromDocks(Context context, Tile tile) {
        Player seat = context.seat;
        List<UnitMove> available = availableGroundForces(context.game, seat, tile, context.defense(), List.of());
        boolean guarded = context.defense().isGuarded(tile);
        List<UnitMove> spare = new ArrayList<>();
        for (Planet dock : ownedPlanets(seat, tile)
                .filter(planet -> BoardView.count(planet, seat, UnitType.Spacedock) > 0)
                .toList()) {
            List<UnitMove> here = available.stream()
                    .filter(move -> move.holder().equals(dock.getName()))
                    .toList();
            int keep = guarded && unitCount(here) >= BoardView.groundForces(dock, seat) ? 1 : 0;
            spare.addAll(take(here, unitCount(here) - keep));
        }
        return spare;
    }

    private static Optional<GroundShift> shiftOnto(
            Context context, Tile tile, Planet destination, List<UnitMove> cargo, int most) {
        Player seat = context.seat;
        int room = capacityOf(seat, shipsAt(seat, tile)) - BoardView.groundForces(BoardView.space(tile), seat);
        List<UnitMove> moves = new ArrayList<>();
        double cost = 0;
        if (room <= 0) {
            Optional<Map.Entry<List<UnitMove>, Double>> hauler = nearestHauler(context, tile);
            if (hauler.isEmpty()) return Optional.empty();
            moves.addAll(hauler.get().getKey());
            cost = hauler.get().getValue();
            room = capacityOf(seat, hauler.get().getKey());
        }
        List<UnitMove> lifted = take(cargo, Math.min(most, room));
        if (lifted.isEmpty()) return Optional.empty();
        moves.addAll(lifted);
        double gain = context.objectiveGain(tile, moves, List.of(destination.getName()));
        if (gain - cost <= 0) return Optional.empty();
        return Optional.of(new GroundShift(
                moves,
                destination.getName(),
                BoardView.groundForces(destination, seat) + unitCount(lifted),
                gain - cost));
    }

    private static Optional<Map.Entry<List<UnitMove>, Double>> nearestHauler(Context context, Tile tile) {
        Map.Entry<List<UnitMove>, Double> best = null;
        for (Tile origin : context.origins()) {
            if (origin == tile) continue;
            List<UnitMove> haulers = transports(context, origin, tile, 1).stream()
                    .filter(move -> CapacityUse.canFerry(context.seat, move.type()))
                    .toList();
            if (haulers.isEmpty()) continue;
            Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, haulers);
            if (legal.isEmpty()) continue;
            double cost = DISTANCE_COST
                            * context.distance(origin, tile, haulers.getFirst().type())
                    + context.defense().leaveCost(origin, legal.get());
            if (best == null || cost < best.getValue()) best = Map.entry(legal.get(), cost);
        }
        return Optional.ofNullable(best);
    }

    static double planetTempo(Game game) {
        return PLANET_TEMPO_VALUE * earlyGameWeight(game);
    }

    private static double zoneBonus(Game game, Territory.Zone zone) {
        if (zone == Territory.Zone.FOREIGN) return -FOREIGN_PLANET_PENALTY * earlyGameWeight(game);
        return ownAreaBonus(zone);
    }

    public static double claimedPlanetBonus(Game game, Territory territory, Tile tile) {
        return planetTempo(game) + zoneBonus(game, territory.zone(tile));
    }

    static double earlyGameWeight(Game game) {
        int roundsPastEarlyGame = Math.max(0, game.getRound() - LAST_EARLY_ROUND);
        return Math.max(0, 1 - EARLY_GAME_FADE_PER_ROUND * roundsPastEarlyGame);
    }

    private static Optional<TacticalPlan> advance(Context context, Tile tile) {
        Game game = context.game;
        Player seat = context.seat;
        if (tile.isHomeSystem(game) || BoardView.hasEnemyUnits(game, seat, tile)) return Optional.empty();
        TacticalPlan best = null;
        for (Tile origin : context.origins()) {
            if (origin == tile) continue;
            for (UnitType type : transportPreference(seat)) {
                if (hullsAt(BoardView.space(origin), seat, type) == 0
                        || BoardView.capacity(seat, type) <= 0
                        || !context.reachesWithEveryActionBoosts(origin, tile, type)) {
                    continue;
                }
                double gain = context.lockShare()
                        * context.goals().forwardGain(origin, tile, ShipSpeed.printed(game, seat, type), true);
                if (gain <= 0) continue;
                List<UnitMove> transport = List.of(new UnitMove(origin.getPosition(), BoardView.SPACE, type, 1));
                List<UnitMove> cargo = take(
                        availableGroundForces(game, seat, origin, context.defense(), transport),
                        Math.min(BoardView.capacity(seat, type), context.forwardNeed(tile, type)));
                if (cargo.isEmpty()) continue;
                Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, concat(transport, cargo));
                if (legal.isEmpty()) continue;
                double base = ADVANCE_SHARE * gain - DISTANCE_COST * context.distance(origin, tile, type);
                List<UnitMove> moves = withEscorts(context, tile, base, legal.get());
                double score = advanceScore(context, tile, base, moves);
                Optional<TacticalPlan> priced = afterCannon(
                        context, tile, new TacticalPlan(Kind.POSITION, tile.getPosition(), moves, Map.of(), score));
                if (priced.isPresent() && riftPricedBetter(context, priced.get(), best)) best = priced.get();
            }
        }
        return Optional.ofNullable(best);
    }

    private static Optional<TacticalPlan> pickup(Context context, Tile tile) {
        if (BoardView.hasEnemyUnits(context.game, context.seat, tile)) return Optional.empty();
        int unserved = unservedCargo(context, tile);
        if (unserved <= 0) return Optional.empty();
        TacticalPlan best = null;
        for (Tile origin : context.origins()) {
            if (origin == tile) continue;
            Optional<TacticalPlan> plan = pickupFrom(context, tile, origin, unserved);
            if (plan.isPresent() && (best == null || plan.get().score() > best.score())) best = plan.get();
        }
        return Optional.ofNullable(best);
    }

    private static int unservedCargo(Context context, Tile tile) {
        Player seat = context.seat;
        UnitHolder space = BoardView.space(tile);
        boolean dock = hasDock(seat, tile);
        int ground = dock
                ? unitCount(availableGroundForces(context.game, seat, tile, context.defense(), List.of()))
                : BoardView.groundForces(space, seat);
        int fighters =
                Math.max(0, BoardView.count(space, seat, UnitType.Fighter) - FighterWings.dockAllowance(seat, tile));
        return ground + fighters - capacityOf(seat, shipsAt(seat, tile));
    }

    private static List<UnitMove> shipsAt(Player seat, Tile tile) {
        UnitHolder space = BoardView.space(tile);
        List<UnitMove> ships = new ArrayList<>();
        for (UnitType type : BoardView.MOVING_SHIPS) {
            addMove(ships, tile.getPosition(), BoardView.SPACE, type, BoardView.count(space, seat, type));
        }
        return ships;
    }

    private static Optional<TacticalPlan> pickupFrom(Context context, Tile tile, Tile origin, int unserved) {
        Player seat = context.seat;
        if (movableGroundForces(context.game, seat, origin, context.defense()) > 0) return Optional.empty();
        List<UnitMove> haulers = transports(context, origin, tile, unserved).stream()
                .filter(move -> CapacityUse.canFerry(seat, move.type()))
                .toList();
        if (haulers.isEmpty()) return Optional.empty();
        Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, haulers);
        if (legal.isEmpty()) return Optional.empty();
        int pickedUp = Math.min(unserved, capacityOf(seat, haulers));
        double score = FORWARD_GROUND_FORCE_VALUE * pickedUp
                + secretCargoCredit(context, tile, pickedUp)
                - DISTANCE_COST
                        * context.distance(origin, tile, haulers.getFirst().type())
                - GROUP_MOVE_COST * (movedNonFighterShips(legal.get()) - 1)
                - context.defense().leaveCost(origin, legal.get())
                + context.departureLoss(tile, legal.get())
                - context.exposure(tile, legal.get(), List.of())
                + styxFollowupCredit(context, tile, haulers, pickedUp);
        return afterCannon(
                context, tile, new TacticalPlan(Kind.PICKUP, tile.getPosition(), legal.get(), Map.of(), score));
    }

    static double styxFollowupCredit(Context context, Tile tile, List<UnitMove> haulers, int pickedUp) {
        if (!StyxLandingFollowup.enabled(context.seat) || !takesStyx(context)) return 0;
        Optional<Tile> styx = styxToTake(context);
        if (styx.isEmpty()) return 0;
        Player keeper = singleOpponent(context.game, context.seat, styx.get());
        if (keeper == null || !StyxLandingFollowup.spaceHeld(context.game, context.seat, styx.get(), keeper)) {
            return 0;
        }
        int ground = Math.min(pickedUp, groundToLoad(context, tile));
        double prize = stagePrize(context, styx.get(), keeper);
        if (ground <= 0 || prize <= 0) return 0;
        List<UnitMove> loaded = haulers.stream()
                .map(move -> new UnitMove(tile.getPosition(), BoardView.SPACE, move.type(), move.count()))
                .toList();
        double share = styxShare(context, tile, styx.get(), loaded, false);
        if (share <= 0) return 0;
        Strike landing = new Strike(
                styx.get(),
                keeper,
                List.of(),
                List.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                Map.of(),
                rules(context, styx.get(), keeper, true),
                Map.of());
        double win = StyxLandingFollowup.groundWin(context.game, context.seat, landing, Map.of(), ground);
        if (win < StyxLandingFollowup.MIN_GROUND_WIN) return 0;
        return GameHorizon.applyFutureBonus(context.game, context.seat, () -> prize * share * win);
    }

    private static int groundToLoad(Context context, Tile tile) {
        return hasDock(context.seat, tile)
                ? unitCount(availableGroundForces(context.game, context.seat, tile, context.defense(), List.of()))
                : BoardView.groundForces(BoardView.space(tile), context.seat);
    }

    private static double secretCargoCredit(Context context, Tile tile, int pickedUp) {
        GroundCampaign campaign = context.campaign();
        if (!campaign.holdsEither()) return 0;
        int mechs = campaign.holdsMechanize() ? unitCount(spareMechs(context, tile)) : 0;
        int ground = campaign.holdsFringe()
                ? unitCount(availableGroundForces(context.game, context.seat, tile, context.defense(), List.of()))
                : 0;
        return campaign.cargoCredit(context.objectives(), mechs, ground, pickedUp);
    }

    private static double advanceScore(Context context, Tile tile, double base, List<UnitMove> moves) {
        double leaveCost = originsOf(context, moves).stream()
                .mapToDouble(origin -> context.defense().leaveCost(origin, moves))
                .sum();
        return base
                - leaveCost
                + context.departureLoss(tile, moves)
                - GROUP_MOVE_COST * (movedNonFighterShips(moves) - 1)
                - context.exposure(tile, moves, List.of());
    }

    private static List<UnitMove> withEscorts(Context context, Tile tile, double base, List<UnitMove> moves) {
        List<UnitMove> best = moves;
        double bestScore = advanceScore(context, tile, base, moves);
        for (int added = 0; added < MAX_ESCORTS && context.exposure(tile, best, List.of()) > 0; added++) {
            List<UnitMove> improved = null;
            for (UnitMove escort : escortCandidates(context, tile, best)) {
                Optional<List<UnitMove>> joined = withEscort(context, tile, best, escort);
                if (joined.isEmpty()) continue;
                double score = advanceScore(context, tile, base, joined.get());
                if (score > bestScore) {
                    improved = joined.get();
                    bestScore = score;
                }
            }
            if (improved == null) break;
            best = improved;
        }
        return best;
    }

    private static List<UnitMove> escortCandidates(Context context, Tile tile, List<UnitMove> moves) {
        List<UnitMove> candidates = new ArrayList<>();
        for (Tile origin : context.origins()) {
            if (origin == tile) continue;
            List<UnitMove> leaving = movesFrom(origin, moves);
            List<UnitMove> idle = new ArrayList<>();
            for (UnitType type : ESCORTS) {
                if (!context.canJoin(origin, tile, type)) continue;
                int spare = BoardView.count(BoardView.space(origin), context.seat, type) - countOf(leaving, type);
                if (spare > 0) idle.add(new UnitMove(origin.getPosition(), BoardView.SPACE, type, 1));
            }
            int room = capacityOf(context.seat, shipsIn(leaving)) - cargoIn(leaving);
            int fighters = BoardView.count(BoardView.space(origin), context.seat, UnitType.Fighter)
                    - countOf(leaving, UnitType.Fighter);
            if (room > 0 && fighters > 0) {
                idle.add(new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, 1));
            }
            candidates.addAll(context.defense().holdBack(origin, leaving, idle));
        }
        return candidates;
    }

    private static Optional<List<UnitMove>> withEscort(
            Context context, Tile tile, List<UnitMove> moves, UnitMove escort) {
        List<UnitMove> merged = merge(concat(moves, List.of(escort)));
        if (exceedsFleetAfter(context, tile, merged)) return Optional.empty();
        Tile origin = context.game.getTileByPosition(escort.origin());
        Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, movesFrom(origin, merged));
        if (legal.isEmpty()) return Optional.empty();
        List<UnitMove> joined = new ArrayList<>(merged);
        joined.removeIf(move -> move.origin().equals(escort.origin()));
        joined.addAll(legal.get());
        List<UnitMove> escorted = merge(joined);
        if (!context.withinMoveBoosts(tile, escorted)) return Optional.empty();
        return Optional.of(escorted);
    }

    static Optional<TacticalPlan> position(Context context, Tile tile) {
        Game game = context.game;
        Player seat = context.seat;
        double frontier = frontierExplore(seat, tile);
        boolean barrage = PrecisionRules.held(seat);
        double scar = scarGain(context, tile);
        if (!context.objectives().caresAboutPresence() && frontier == 0 && !barrage && scar == 0) {
            return Optional.empty();
        }
        if (BoardView.hasEnemyShips(game, seat, tile)) return Optional.empty();
        boolean contested =
                !context.cannonChances(tile).isEmpty() || SeatCover.contests(game, seat, tile, context.objectives());
        TacticalPlan best = null;
        for (Tile origin : context.origins()) {
            if (origin == tile) continue;
            for (UnitType type : POSITION_SHIPS) {
                if (hullsAt(BoardView.space(origin), seat, type) == 0
                        || !context.reachesWithGravityDrive(origin, tile, type)) {
                    continue;
                }
                List<UnitMove> moves = List.of(new UnitMove(origin.getPosition(), BoardView.SPACE, type, 1));
                Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, moves);
                if (legal.isEmpty()) continue;
                double barrageGain = barrageGain(context, origin, tile, legal.get());
                double gain = context.objectiveGain(tile, legal.get(), List.of()) + frontier + barrageGain + scar;
                if (gain <= 0) continue;
                double score = gain
                        - barrageExposure(context, tile, legal.get(), barrageGain)
                        - DISTANCE_COST * context.distance(origin, tile, type)
                        - SHIP_COST_WEIGHT * fleetCost(seat, legal.get())
                        - context.defense().leaveCost(origin, legal.get())
                        - CapacityUse.emptyHaulerPenalty(seat, legal.get());
                TacticalPlan plan = withLandings(
                        context,
                        tile,
                        new TacticalPlan(Kind.POSITION, tile.getPosition(), legal.get(), Map.of(), score));
                Optional<TacticalPlan> allowed = contested ? underCannon(context, tile, plan) : Optional.of(plan);
                if (allowed.isPresent() && riftPricedBetter(context, allowed.get(), best)) {
                    best = allowed.get();
                }
            }
            Optional<TacticalPlan> group = groupPosition(context, tile, origin);
            if (contested) group = group.flatMap(plan -> underCannon(context, tile, plan));
            if (group.isPresent() && riftPricedBetter(context, group.get(), best)) best = group.get();
        }
        return Optional.ofNullable(best);
    }

    private static Optional<TacticalPlan> afterCannon(Context context, Tile tile, TacticalPlan plan) {
        List<Double> chances = context.cannonChances(tile);
        if (chances.isEmpty()) return Optional.of(plan);
        if (context.cannonRisk()) return Optional.of(riskedUnderCannon(context, tile, plan, chances));
        TacticalPlan current = plan;
        Optional<TacticalPlan> priced = priced(context, tile, current, chances);
        for (int added = 0; priced.isEmpty() && added < MAX_ESCORTS; added++) {
            Optional<TacticalPlan> escorted = withCheapestEscort(context, tile, current);
            if (escorted.isEmpty()) break;
            current = escorted.get();
            priced = priced(context, tile, current, chances);
        }
        return priced;
    }

    private static TacticalPlan chargedForCannon(Context context, Tile tile, TacticalPlan plan) {
        CannonExposure.Outcome outcome = CannonExposure.of(
                context.seat, tile, plan.moves(), cargoDelivered(context, tile, plan), context.cannonChances(tile));
        return plan.withScore(plan.score() - outcome.expectedLoss());
    }

    private static Optional<TacticalPlan> priced(Context context, Tile tile, TacticalPlan plan, List<Double> chances) {
        CannonExposure.Outcome outcome =
                CannonExposure.of(context.seat, tile, plan.moves(), cargoDelivered(context, tile, plan), chances);
        if (!outcome.viable()) return Optional.empty();
        double realised = plan.score() > 0 ? plan.score() * outcome.delivery() : plan.score();
        return Optional.of(plan.withScore(realised - outcome.expectedLoss()));
    }

    private static TacticalPlan riskedUnderCannon(Context context, Tile tile, TacticalPlan plan, List<Double> chances) {
        TacticalPlan current = plan;
        TacticalPlan best = risked(context, tile, plan, chances);
        for (int added = 0; added < MAX_ESCORTS; added++) {
            Optional<TacticalPlan> escorted = withCheapestEscort(context, tile, current);
            if (escorted.isEmpty()) break;
            TacticalPlan charged =
                    escorted.get().withScore(current.score() - escortCost(context, current, escorted.get()));
            TacticalPlan candidate = risked(context, tile, charged, chances);
            if (candidate.score() <= best.score()) break;
            current = charged;
            best = candidate;
        }
        return best;
    }

    private static TacticalPlan risked(Context context, Tile tile, TacticalPlan plan, List<Double> chances) {
        CannonExposure.Outcome outcome =
                CannonExposure.of(context.seat, tile, plan.moves(), cargoDelivered(context, tile, plan), chances);
        double realised = plan.score() > 0 ? plan.score() * outcome.delivery() : plan.score();
        return plan.withScore(realised - outcome.expectedLoss());
    }

    private static double escortCost(Context context, TacticalPlan before, TacticalPlan after) {
        double cost =
                SHIP_COST_WEIGHT * (fleetCost(context.seat, after.moves()) - fleetCost(context.seat, before.moves()));
        Set<String> origins = new HashSet<>();
        after.moves().forEach(move -> origins.add(move.origin()));
        for (String position : origins) {
            Tile origin = context.game.getTileByPosition(position);
            if (origin == null) continue;
            cost += context.defense().leaveCost(origin, movesFrom(origin, after.moves()))
                    - context.defense().leaveCost(origin, movesFrom(origin, before.moves()));
        }
        return cost;
    }

    private static Optional<TacticalPlan> withCheapestEscort(Context context, Tile tile, TacticalPlan plan) {
        if (plan.moves().isEmpty()) return Optional.empty();
        return escortCandidates(context, tile, plan.moves()).stream()
                .sorted(Comparator.comparingDouble(escort -> cost(context.seat, escort.type())))
                .map(escort -> withEscort(context, tile, plan.moves(), escort))
                .flatMap(Optional::stream)
                .findFirst()
                .map(moves -> new TacticalPlan(plan.kind(), plan.target(), moves, plan.landings(), plan.score()));
    }

    private static int cargoDelivered(Context context, Tile tile, TacticalPlan plan) {
        int carried = plan.moves().stream()
                .filter(move -> BoardView.GROUND_FORCES.contains(move.type()))
                .mapToInt(UnitMove::count)
                .sum();
        int landed = 0;
        for (Map.Entry<String, Integer> landing : plan.landings().entrySet()) {
            if (tile.getUnitHolders().get(landing.getKey()) instanceof Planet planet) {
                landed += Math.max(0, landing.getValue() - BoardView.groundForces(planet, context.seat));
            }
        }
        return Math.max(carried, landed);
    }

    private static Optional<TacticalPlan> underCannon(Context context, Tile tile, TacticalPlan plan) {
        double fire = CannonExposure.expectedHits(context.game, context.seat, tile);
        Footprint after =
                context.footprintAfter(tile, plan.moves(), plan.landings().keySet());
        boolean chasing = SeatCover.chases(context.game, context.seat, tile, context.objectives());
        boolean completes = context.cannonRisk()
                ? SeatCover.completesAtRisk(context.game, context.seat, tile, plan.moves())
                : SeatCover.completesThroughCannon(
                        context.game, context.seat, tile, context.objectives(), after, plan.moves(), fire);
        if (chasing && !completes) return Optional.empty();
        double shortfall = SeatCover.shortfall(context.game, context.seat, tile, context.objectives(), plan.moves());
        if (context.cannonRisk() && chasing) {
            shortfall += SeatCover.seatShortfall(
                    context.game, context.seat, tile, context.objectives(), after, plan.moves());
        }
        TacticalPlan shortened = plan.withScore(plan.score() - shortfall);
        Optional<TacticalPlan> priced = chasing
                ? Optional.of(chargedForCannon(context, tile, shortened))
                : afterCannon(context, tile, shortened);
        if (shortfall > 0 && priced.filter(found -> found.score() > 0).isEmpty()) return Optional.empty();
        return priced;
    }

    private static Optional<TacticalPlan> screen(Context context, Tile tile) {
        Game game = context.game;
        Player seat = context.seat;
        if (!tile.isFracture() || BoardView.hasOwnShips(seat, tile)) return Optional.empty();
        double value = context.screen().valueOf(tile);
        if (value <= 0) return Optional.empty();
        TacticalPlan best = null;
        for (Tile origin : context.origins()) {
            if (origin == tile) continue;
            for (UnitType type : SCREEN_SHIPS) {
                if (hullsAt(BoardView.space(origin), seat, type) == 0
                        || !context.reachesWithGravityDrive(origin, tile, type)) {
                    continue;
                }
                List<UnitMove> moves = List.of(new UnitMove(origin.getPosition(), BoardView.SPACE, type, 1));
                Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, moves);
                if (legal.isEmpty()) continue;
                double score = value
                        - DISTANCE_COST * context.distance(origin, tile, type)
                        - SHIP_COST_WEIGHT * fleetCost(seat, legal.get())
                        - context.defense().leaveCost(origin, legal.get())
                        + context.departureLoss(tile, legal.get())
                        - context.exposure(tile, legal.get(), List.of());
                Optional<TacticalPlan> priced = afterCannon(
                        context,
                        tile,
                        new TacticalPlan(Kind.POSITION, tile.getPosition(), legal.get(), Map.of(), score));
                if (priced.isPresent() && riftPricedBetter(context, priced.get(), best)) best = priced.get();
            }
        }
        return Optional.ofNullable(best);
    }

    private static double scarGain(Context context, Tile tile) {
        Game game = context.game;
        Player seat = context.seat;
        if (!tile.isScar(game) || !ImaginedTurn.unscoredSecrets(seat).containsKey(ADAPT_NEW_STRATEGIES)) return 0;
        boolean alreadyInAScar = game.getTileMap().values().stream()
                .anyMatch(other -> other.isScar(game) && BoardView.hasOwnShips(seat, other));
        if (alreadyInAScar) return 0;
        OptionalInt needed = TechPath.factionTechsNeeded(seat);
        if (needed.isEmpty() || needed.getAsInt() <= 0) return 0;
        return ObjectiveValue.VICTORY_POINT_VALUE * SCAR_SHARE / needed.getAsInt();
    }

    private static double barrageGain(Context context, Tile origin, Tile tile, List<UnitMove> moves) {
        Player seat = context.seat;
        if (!PrecisionRules.held(seat)) return 0;
        Map<UnitType, Integer> arrived = new EnumMap<>(BoardView.ships(BoardView.space(tile), seat));
        moves.stream()
                .filter(move -> BoardView.MOVING_SHIPS.contains(move.type()))
                .forEach(move -> arrived.merge(move.type(), move.count(), Integer::sum));
        double after = PrecisionRules.bestChance(context.game, seat, tile, arrived, context::reach);
        double before = PrecisionRules.bestChance(
                context.game, seat, origin, BoardView.ships(BoardView.space(origin), seat), context::reach);
        double share = secretShare(context.game, seat, PrecisionRules.FIGHT_WITH_PRECISION);
        return Math.max(0, ObjectiveValue.VICTORY_POINT_VALUE * share * (after - before));
    }

    private static double barrageExposure(Context context, Tile tile, List<UnitMove> moves, double barrageGain) {
        return barrageGain > 0 ? context.exposure(tile, moves, List.of()) : 0;
    }

    private static double frontierExplore(Player seat, Tile tile) {
        if (!seat.hasTech(DARK_ENERGY_TAP) || BoardView.hasOwnShips(seat, tile)) return 0;
        boolean frontier = BoardView.space(tile).getTokenList().contains(Mapper.getTokenID(Constants.FRONTIER));
        return frontier ? frontierCardValue(seat) + FRONTIER_POSITION_VALUE : 0;
    }

    private static Optional<TacticalPlan> groupPosition(Context context, Tile tile, Tile origin) {
        Player seat = context.seat;
        UnitHolder originSpace = BoardView.space(origin);
        List<UnitMove> ships =
                reachingShips(context, origin, tile, stock(POSITION_SHIPS, type -> hullsAt(originSpace, seat, type)));
        List<UnitMove> departing = context.defense().holdBack(origin, List.of(), ships);
        if (movedNonFighterShips(departing) < 2 || !context.carriesItsOwnSpeed(origin, tile, departing)) {
            return Optional.empty();
        }
        Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, departing);
        if (legal.isEmpty()) return Optional.empty();
        double barrageGain = barrageGain(context, origin, tile, legal.get());
        double gain = context.objectiveGain(tile, legal.get(), List.of())
                + frontierExplore(seat, tile)
                + barrageGain
                + scarGain(context, tile);
        if (gain <= 0) return Optional.empty();
        int farthest = legal.get().stream()
                .filter(move -> BoardView.MOVING_SHIPS.contains(move.type()))
                .mapToInt(move -> context.distance(origin, tile, move.type()))
                .max()
                .orElse(0);
        double score = gain
                - barrageExposure(context, tile, legal.get(), barrageGain)
                - DISTANCE_COST * farthest
                - GROUP_MOVE_COST * movedNonFighterShips(legal.get())
                - context.defense().leaveCost(origin, legal.get())
                - CapacityUse.emptyHaulerPenalty(seat, legal.get());
        return Optional.of(withLandings(
                context, tile, new TacticalPlan(Kind.POSITION, tile.getPosition(), legal.get(), Map.of(), score)));
    }

    private record Reinforcement(
            UnitType type, int count, double gain, double perResource, Defenders after, double costAfter) {}

    private static Optional<TacticalPlan> defend(Context context, Tile tile) {
        Game game = context.game;
        Player seat = context.seat;
        DefenseOutlook defense = context.defense();
        if (!defense.isGuarded(tile) || BoardView.hasEnemyShips(game, seat, tile)) return Optional.empty();
        Defenders now = Defenders.of(seat, tile);
        double costNow = defense.cost(tile, now);
        if (costNow <= 0) return Optional.empty();
        double buildBonus = hasDock(seat, tile) ? context.buildPlan(tile).nonDefenseValue() : 0;
        TacticalPlan best = null;
        for (Tile origin : context.origins()) {
            if (origin == tile) continue;
            Optional<TacticalPlan> plan = defendFrom(context, tile, origin, now, costNow, buildBonus);
            if (plan.isPresent() && (best == null || plan.get().score() > best.score())) best = plan.get();
        }
        return Optional.ofNullable(best);
    }

    // TODO: arriving ships are assumed undamaged (the less defensive reading)
    private static Optional<TacticalPlan> defendFrom(
            Context context, Tile tile, Tile origin, Defenders now, double costNow, double buildBonus) {
        Player seat = context.seat;
        DefenseOutlook defense = context.defense();
        UnitHolder originSpace = BoardView.space(origin);
        List<UnitMove> available = reachingShips(
                context, origin, tile, stock(BoardView.MOVING_SHIPS, type -> BoardView.count(originSpace, seat, type)));
        List<UnitMove> candidates = defense.holdBack(origin, List.of(), available);
        List<UnitMove> chosen = new ArrayList<>();
        Defenders after = now;
        double costAfter = costNow;
        while (costAfter > 0) {
            Optional<Reinforcement> best = bestReinforcement(context, tile, candidates, after, costAfter);
            if (best.isEmpty() || best.get().gain() < DefenseOutlook.HOLD_MIN_GAIN) break;
            Reinforcement next = best.get();
            chosen.add(new UnitMove(origin.getPosition(), BoardView.SPACE, next.type(), next.count()));
            candidates = DefenseOutlook.without(candidates, next.type(), next.count());
            after = next.after();
            costAfter = next.costAfter();
        }
        if (!context.carriesItsOwnSpeed(origin, tile, chosen)) return Optional.empty();
        if (chosen.isEmpty()) {
            return ferriedDefence(context, tile, origin, candidates, now, costNow, buildBonus);
        }
        List<UnitMove> ships = merge(chosen);
        Optional<TacticalPlan> unloaded =
                defensePlan(context, tile, origin, ships, List.of(), after, costNow, buildBonus);
        if (defense.mostExposedPlanet(tile, after) == null) return unloaded;
        List<UnitMove> cargo =
                take(availableGroundForces(context.game, seat, origin, defense, ships), capacityOf(seat, ships));
        if (cargo.isEmpty()) return unloaded;
        return better(unloaded, defensePlan(context, tile, origin, ships, cargo, after, costNow, buildBonus));
    }

    private static Optional<TacticalPlan> ferriedDefence(
            Context context,
            Tile tile,
            Tile origin,
            List<UnitMove> candidates,
            Defenders now,
            double costNow,
            double buildBonus) {
        Player seat = context.seat;
        DefenseOutlook defense = context.defense();
        List<UnitMove> ferry = ferry(context, origin, candidates);
        if (ferry.isEmpty() || defense.mostExposedPlanet(tile, now) == null) return Optional.empty();
        Defenders reinforced = now;
        for (UnitMove ship : ferry) reinforced = reinforced.plusShips(ship.type(), ship.count(), 0);
        List<UnitMove> cargo =
                take(availableGroundForces(context.game, seat, origin, defense, ferry), capacityOf(seat, ferry));
        if (cargo.isEmpty()) return Optional.empty();
        return defensePlan(context, tile, origin, ferry, cargo, reinforced, costNow, buildBonus)
                .filter(plan -> plan.score() - buildBonus >= DefenseOutlook.HOLD_MIN_GAIN);
    }

    private static List<UnitMove> ferry(Context context, Tile origin, List<UnitMove> candidates) {
        Player seat = context.seat;
        int waiting = movableGroundForces(context.game, seat, origin, context.defense());
        List<UnitMove> ferry = new ArrayList<>();
        int capacity = 0;
        for (UnitMove candidate : candidates) {
            if (!CapacityUse.canFerry(seat, candidate.type())) continue;
            int taken = 0;
            while (taken < candidate.count() && capacity < waiting) {
                taken++;
                capacity += BoardView.capacity(seat, candidate.type());
            }
            if (taken > 0) ferry.add(new UnitMove(origin.getPosition(), BoardView.SPACE, candidate.type(), taken));
        }
        return ferry;
    }

    private static Optional<TacticalPlan> defensePlan(
            Context context,
            Tile tile,
            Tile origin,
            List<UnitMove> ships,
            List<UnitMove> cargo,
            Defenders reinforced,
            double costNow,
            double buildBonus) {
        DefenseOutlook defense = context.defense();
        Defenders after = reinforced;
        Optional<List<UnitMove>> legal = legalMoves(context, origin, tile, concat(ships, cargo));
        if (legal.isEmpty()) return Optional.empty();
        Map<String, Integer> landed = new LinkedHashMap<>();
        for (UnitMove move : legal.get()) {
            if (!BoardView.GROUND_FORCES.contains(move.type())) continue;
            for (int unit = 0; unit < move.count(); unit++) {
                Planet planet = defense.mostExposedPlanet(tile, after);
                if (planet == null) break;
                after = after.plusGround(planet.getName(), move.type(), 1);
                landed.put(planet.getName(), after.groundOn(planet.getName()));
            }
        }
        int farthest = legal.get().stream()
                .filter(move -> BoardView.MOVING_SHIPS.contains(move.type()))
                .mapToInt(move -> context.distance(origin, tile, move.type()))
                .max()
                .orElse(0);
        double score = costNow
                - defense.cost(tile, after)
                - defense.leaveCost(origin, legal.get())
                + context.departureLoss(tile, legal.get())
                - DISTANCE_COST * farthest
                - GROUP_MOVE_COST * (movedNonFighterShips(legal.get()) - 1)
                - CapacityUse.loneHaulerPenalty(context.seat, legal.get())
                + buildBonus;
        return Optional.of(new TacticalPlan(Kind.DEFEND, tile.getPosition(), legal.get(), landed, score));
    }

    private static Optional<Reinforcement> bestReinforcement(
            Context context, Tile tile, List<UnitMove> candidates, Defenders after, double costAfter) {
        Player seat = context.seat;
        Reinforcement best = null;
        for (UnitType type : candidates.stream().map(UnitMove::type).distinct().toList()) {
            int available = candidates.stream()
                    .filter(move -> move.type() == type)
                    .mapToInt(UnitMove::count)
                    .sum();
            for (int count = 1; count <= Math.min(REINFORCEMENT_BUNDLE, available); count++) {
                Defenders grown = after.plusShips(type, count, 0);
                double cost = context.defense().cost(tile, grown);
                double gain = costAfter - cost;
                double perResource = gain / Math.max(CHEAPEST_UNIT_COST, count * cost(seat, type));
                Reinforcement option = new Reinforcement(type, count, gain, perResource, grown, cost);
                if (best == null || cheaperReinforcement(seat, option, best)) best = option;
            }
        }
        return Optional.ofNullable(best);
    }

    private static boolean cheaperReinforcement(Player seat, Reinforcement option, Reinforcement best) {
        int byValue = Double.compare(option.perResource(), best.perResource());
        if (byValue != 0) return byValue > 0;
        int byCapacity =
                Integer.compare(BoardView.capacity(seat, best.type()), BoardView.capacity(seat, option.type()));
        if (byCapacity != 0) return byCapacity > 0;
        return cost(seat, option.type()) < cost(seat, best.type());
    }

    private static Optional<List<UnitMove>> legalMoves(
            Context context, Tile origin, Tile target, List<UnitMove> moves) {
        return legalMoves(context, origin, target, moves, false);
    }

    private static Optional<List<UnitMove>> legalMoves(
            Context context, Tile origin, Tile target, List<UnitMove> moves, boolean overflow) {
        Player seat = context.seat;
        if (!overflow && exceedsFleetAfter(context, target, moves)) return Optional.empty();
        List<UnitMove> legal = new ArrayList<>(moves);
        UnitHolder space = BoardView.space(origin);
        int spare = capacityOf(seat, shipsIn(legal)) - cargoIn(legal);
        for (UnitType type : GROUND_FORCE_ORDER) {
            int carried = Math.min(spare, leftInSpace(seat, space, legal, type));
            if (carried > 0) {
                legal.add(new UnitMove(origin.getPosition(), BoardView.SPACE, type, carried));
                spare -= carried;
            }
        }
        int fighters = BoardView.count(space, seat, UnitType.Fighter);
        int strandedFighters = stranded(context, origin, legal);
        if (fighters > 0 && spare > 0 && strandedFighters > 0) {
            int carried = Math.min(spare, Math.min(fighters, strandedFighters));
            legal.add(new UnitMove(origin.getPosition(), BoardView.SPACE, UnitType.Fighter, carried));
        }
        if (stranded(context, origin, legal) > 0 || !fitsCapacityAfter(context, target, legal)) return Optional.empty();
        return Optional.of(merge(legal));
    }

    private static int leftInSpace(Player seat, UnitHolder space, List<UnitMove> moves, UnitType type) {
        int moved = moves.stream()
                .filter(move -> BoardView.SPACE.equals(move.holder()) && move.type() == type)
                .mapToInt(UnitMove::count)
                .sum();
        return BoardView.count(space, seat, type) - moved;
    }

    private static int stranded(Context context, Tile origin, List<UnitMove> moves) {
        Player seat = context.seat;
        UnitHolder space = BoardView.space(origin);
        Map<UnitType, Integer> staying = new EnumMap<>(UnitType.class);
        staying.putAll(BoardView.ships(space, seat));
        for (UnitMove move : moves) {
            if (BoardView.SPACE.equals(move.holder()) && staying.containsKey(move.type())) {
                staying.merge(move.type(), -move.count(), Integer::sum);
            }
        }
        int capacity = staying.entrySet().stream()
                .filter(entry -> entry.getKey() != UnitType.Fighter)
                .mapToInt(entry -> Math.max(0, entry.getValue()) * BoardView.capacity(seat, entry.getKey()))
                .sum();
        int fighters = Math.max(0, staying.getOrDefault(UnitType.Fighter, 0));
        int allowance = FighterWings.dockAllowance(seat, origin) + selfMovingAllowance(context, staying);
        int ground = BoardView.groundForces(space, seat) - groundForcesFromSpace(moves);
        return ground + Math.max(0, fighters - allowance) - capacity;
    }

    private static int selfMovingAllowance(Context context, Map<UnitType, Integer> staying) {
        if (!FighterWings.flies(context.game, context.seat)) return 0;
        int nonFighters = staying.entrySet().stream()
                .filter(entry -> entry.getKey() != UnitType.Fighter)
                .mapToInt(entry -> Math.max(0, entry.getValue()))
                .sum();
        return Math.max(0, FleetLimit.ships(context.seat) - nonFighters) * FighterWings.perFleetSlot(context.seat);
    }

    private static double heroRoomBonus(Context context, TacticalPlan plan) {
        Player seat = context.seat;
        Tile home = seat.getHomeSystemTile();
        if (plan.kind() == Kind.PRODUCE || home == null || !ProductionPlanner.holdsHero(seat)) return 0;
        int leaving = plan.moves().stream()
                .filter(move -> move.origin().equals(home.getPosition()))
                .filter(move -> BoardView.MOVING_SHIPS.contains(move.type()))
                .mapToInt(UnitMove::count)
                .sum();
        if (leaving == 0 || !hasDock(seat, home)) return 0;
        return ProductionPlanner.heroGainFromRoom(
                context.game,
                seat,
                home,
                context.defense(),
                leaving,
                context.buildPlan(home).value());
    }

    private static boolean hasDock(Player seat, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> BoardView.count(planet, seat, UnitType.Spacedock) > 0);
    }

    private static List<UnitMove> merge(List<UnitMove> moves) {
        Map<String, UnitMove> merged = new LinkedHashMap<>();
        for (UnitMove move : moves) {
            merged.merge(
                    move.origin() + "|" + move.holder() + "|" + move.type(),
                    move,
                    (a, b) -> new UnitMove(a.origin(), a.holder(), a.type(), a.count() + b.count()));
        }
        return new ArrayList<>(merged.values());
    }

    private static List<UnitMove> shipsIn(List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> BoardView.MOVING_SHIPS.contains(move.type()))
                .toList();
    }

    private static int movedNonFighterShips(List<UnitMove> moves) {
        return shipsIn(moves).stream().mapToInt(UnitMove::count).sum();
    }

    private static int cargoIn(List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> BoardView.GROUND_FORCES.contains(move.type()) || move.type() == UnitType.Fighter)
                .mapToInt(UnitMove::count)
                .sum();
    }

    private static int groundForcesFromSpace(List<UnitMove> moves) {
        return moves.stream()
                .filter(move -> BoardView.SPACE.equals(move.holder()))
                .filter(move -> BoardView.GROUND_FORCES.contains(move.type()))
                .mapToInt(UnitMove::count)
                .sum();
    }

    private static int capacityOf(Player seat, List<UnitMove> moves) {
        return moves.stream()
                .mapToInt(move -> move.count() * BoardView.capacity(seat, move.type()))
                .sum();
    }

    @Nullable
    static Player singleOpponent(Game game, Player seat, Tile tile) {
        List<Player> others = othersIn(game, seat, tile);
        if (others.size() != 1
                || !(others.getFirst().isRealPlayer() || others.getFirst().isNeutral())) return null;
        return others.getFirst();
    }

    static List<Player> othersIn(Game game, Player seat, Tile tile) {
        return game.getPlayers().values().stream()
                .filter(other -> other != seat)
                .filter(other -> other.getColor() != null)
                .filter(other -> tile.containsPlayersUnits(other)
                        || tile.getPlanetUnitHolders().stream()
                                .anyMatch(planet -> other.getPlanets().contains(planet.getName())))
                .toList();
    }

    static boolean heldOnlyBy(Game game, Player seat, Planet planet, Player opponent) {
        Player controller = BoardView.controller(game, planet.getName());
        if (controller != null && controller != opponent) return false;
        return game.getRealPlayersNNeutral().stream()
                .filter(other -> other != seat && other != opponent)
                .noneMatch(other -> BoardView.groundForces(planet, other) > 0);
    }

    static List<Planet> enemyPlanets(Game game, Player seat, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> !seat.getPlanets().contains(planet.getName()))
                .filter(planet -> BoardView.controller(game, planet.getName()) != null
                        || BoardView.enemyGroundForcesOn(game, seat, planet))
                .sorted(IconStake.claimOrder(game, seat))
                .toList();
    }

    public static int movableGroundForces(Game game, Player seat, Tile origin) {
        return movableGroundForces(game, seat, origin, new DefenseOutlook(game, seat));
    }

    static List<UnitMove> spareGround(Game game, Player seat, Tile origin, DefenseOutlook defense) {
        return availableGroundForces(game, seat, origin, defense, List.of());
    }

    static int movableGroundForces(Game game, Player seat, Tile origin, DefenseOutlook defense) {
        return unitCount(availableGroundForces(game, seat, origin, defense, List.of()));
    }

    private static List<UnitMove> availableGroundForces(
            Game game, Player seat, Tile origin, DefenseOutlook defense, List<UnitMove> shipsLeaving) {
        return availableGroundForces(game, seat, origin, defense, shipsLeaving, null);
    }

    private static List<UnitMove> availableGroundForces(
            Game game,
            Player seat,
            Tile origin,
            DefenseOutlook defense,
            List<UnitMove> shipsLeaving,
            @Nullable Blend blend) {
        List<UnitMove> infantry = new ArrayList<>();
        List<UnitMove> mechs = new ArrayList<>();
        String position = origin.getPosition();
        UnitHolder space = BoardView.space(origin);
        addMove(
                infantry,
                position,
                BoardView.SPACE,
                UnitType.Infantry,
                BoardView.count(space, seat, UnitType.Infantry));
        addMove(mechs, position, BoardView.SPACE, UnitType.Mech, BoardView.count(space, seat, UnitType.Mech));
        for (Planet planet : origin.getPlanetUnitHolders()) {
            if (!seat.getPlanets().contains(planet.getName())) continue;
            int planetMechs = BoardView.count(planet, seat, UnitType.Mech);
            int planetInfantry = BoardView.count(planet, seat, UnitType.Infantry);
            int garrison = garrison(game, seat, origin, planet, defense, shipsLeaving, blend);
            int infantryFirst = mechanizes(seat) ? Math.min(planetInfantry, garrison) : 0;
            int mechsStaying = Math.min(planetMechs, garrison - infantryFirst);
            int infantryStaying = garrison - mechsStaying;
            addMove(infantry, position, planet.getName(), UnitType.Infantry, planetInfantry - infantryStaying);
            addMove(mechs, position, planet.getName(), UnitType.Mech, planetMechs - mechsStaying);
        }
        if (mechanizes(seat)) {
            mechs.addAll(infantry);
            return mechs;
        }
        infantry.addAll(mechs);
        return infantry;
    }

    private static boolean mechanizes(Player seat) {
        return ImaginedTurn.unscoredSecrets(seat).containsKey(GroundCampaign.MECHANIZE_THE_MILITARY);
    }

    private static void addMove(List<UnitMove> moves, String origin, String holder, UnitType type, int count) {
        if (count > 0) moves.add(new UnitMove(origin, holder, type, count));
    }

    private static int garrison(
            Game game,
            Player seat,
            Tile origin,
            Planet planet,
            DefenseOutlook defense,
            List<UnitMove> shipsLeaving,
            @Nullable Blend blend) {
        int fringe = defense.campaign().kept(planet);
        if (origin.isHomeSystem(game)) {
            return Math.max(fringe, defense.groundToKeep(origin, planet, shipsLeaving, blend));
        }
        return Math.max(fringe, game.mecatols().contains(planet.getName()) ? MECATOL_GARRISON : 0);
    }

    public static CommanderReach.Garrison garrison(Game game, Player seat) {
        return garrisonOf(game, new DefenseOutlook(game, seat));
    }

    private static CommanderReach.Garrison garrisonOf(Game game, DefenseOutlook defense) {
        return (tile, planet) -> {
            int mecatol = game.mecatols().contains(planet.getName()) ? MECATOL_GARRISON : 0;
            return Math.max(mecatol, defense.groundToKeep(tile, planet, List.of()));
        };
    }

    public static int groundKeptHomeWhileTransportsLeave(Game game, Player seat) {
        Tile home = seat.getHomeSystemTile();
        if (home == null) return 0;
        UnitHolder space = BoardView.space(home);
        List<UnitMove> transports = new ArrayList<>();
        for (UnitType type : BoardView.MOVING_SHIPS) {
            int count = BoardView.count(space, seat, type);
            if (count > 0 && BoardView.capacity(seat, type) > 0) {
                transports.add(new UnitMove(home.getPosition(), BoardView.SPACE, type, count));
            }
        }
        int present = home.getUnitHolders().values().stream()
                .mapToInt(holder -> BoardView.groundForces(holder, seat))
                .sum();
        DefenseOutlook defense = new DefenseOutlook(game, seat);
        return present - unitCount(availableGroundForces(game, seat, home, defense, transports));
    }

    private static int unitCount(List<UnitMove> moves) {
        return moves.stream().mapToInt(UnitMove::count).sum();
    }

    private static List<UnitMove> take(List<UnitMove> available, int wanted) {
        List<UnitMove> taken = new ArrayList<>();
        int remaining = wanted;
        for (UnitMove move : available) {
            if (remaining <= 0) break;
            int count = Math.min(remaining, move.count());
            taken.add(new UnitMove(move.origin(), move.holder(), move.type(), count));
            remaining -= count;
        }
        return taken;
    }

    private static List<UnitMove> skip(List<UnitMove> available, int skipped) {
        List<UnitMove> rest = new ArrayList<>();
        int toSkip = skipped;
        for (UnitMove move : available) {
            int skippedHere = Math.min(toSkip, move.count());
            toSkip -= skippedHere;
            addMove(rest, move.origin(), move.holder(), move.type(), move.count() - skippedHere);
        }
        return rest;
    }

    static double fleetCost(Player seat, List<UnitMove> moves) {
        return moves.stream()
                .mapToDouble(move -> BoardView.model(seat, move.type())
                                .map(UnitModel::getCost)
                                .orElse(0f)
                        * move.count())
                .sum();
    }

    static final class Context {
        final Game game;
        final Player seat;
        private final Set<String> freed;
        private final List<SetupHint> hints;
        private final Map<String, Map<String, Integer>> reachCache = new HashMap<>();
        private final Map<String, Map<String, Integer>> riftingReachCache = new HashMap<>();
        private final Map<String, Map<String, Integer>> laterReachCache = new HashMap<>();
        private final Map<Candidate, Double> pricedQuickScores = new IdentityHashMap<>();
        private final Map<String, List<Double>> cannonChances = new HashMap<>();
        private final Map<String, Integer> forwardNeeds = new HashMap<>();
        private List<Tile> origins;
        private Set<String> offered;
        private ObjectiveValue objectives;
        private Boolean canPayCustodians;
        private Boolean expectsGravityDrive;
        private Double mecatolCash;
        private Boolean winAwarePoints;
        private Boolean cannonRisk;
        private Double custodiansPrice;
        private final Map<String, Integer> pointsReturned = new HashMap<>();
        private DefenseOutlook defense;
        private OffenseOutlook offense;
        private Exposure exposure;
        private final Map<String, List<CommanderReach.Pull>> commanderPulls = new HashMap<>();
        private final Map<String, Optional<TacticalPlan>> attacks = new HashMap<>();
        private final Map<String, Boolean> unreachable = new HashMap<>();
        private final Map<String, ProductionPlanner.BuildPlan> builds = new HashMap<>();
        private final Map<String, Double> futureScores = new HashMap<>();
        private final Map<String, Double> marchValues = new HashMap<>();
        private final Map<String, Integer> laterCapacities = new HashMap<>();
        final Map<String, Double> breachProgress = new HashMap<>();
        final Map<String, Double> weakWallOdds = new HashMap<>();
        private final Map<String, Map<String, Integer>> clearedReachCache = new HashMap<>();
        final Map<String, Map<String, Map<UnitType, Integer>>> marchWithin = new HashMap<>();
        private Map<String, Integer> breaches;
        private Boolean canFetch;
        private Double routeShare;
        private Double lastRoundChance;
        private final Map<TacticalPlan, Double> strikeGoneChances = new HashMap<>();
        private Optional<FractureMarch> march;
        private ExploreOutlook exploreOutlook;
        private final Map<String, Double> exploreValues = new HashMap<>();
        private Territory territory;
        private FractureScreen screen;
        private CustodiansRace.Snapshot race;
        private final Map<String, Optional<TacticalPlan>> expansions = new HashMap<>();
        private final Map<String, Double> approachGains = new HashMap<>();
        private final Map<String, List<UnitMove>> stageGroups = new HashMap<>();
        private boolean tokenFree;
        private RoundGoals goals;
        private List<Tile> iconTiles;
        private final Map<String, Integer> iconDistances = new HashMap<>();

        Context(Game game, Player seat) {
            this(game, seat, Set.of());
        }

        Context(Game game, Player seat, Set<String> freed) {
            this(game, seat, freed, List.of());
        }

        Context(Game game, Player seat, Set<String> freed, List<SetupHint> hints) {
            this.game = game;
            this.seat = seat;
            this.freed = freed;
            this.hints = hints;
        }

        static Context tokenFree(Game game, Player seat) {
            Context context = new Context(game, seat);
            context.tokenFree = true;
            return context;
        }

        double lockShare() {
            return tokenFree ? 1 : LOCKED_FORWARD_SHARE;
        }

        RoundGoals goals() {
            if (goals == null) goals = RoundGoals.of(game, seat, territory());
            return goals;
        }

        double exploreValue(Tile tile, Planet planet, int infantry, int mechs) {
            if (exploreOutlook == null) exploreOutlook = new ExploreOutlook(game, seat);
            return exploreValues.computeIfAbsent(
                    planet.getName() + "#" + infantry + "#" + mechs,
                    key -> ExploreDeck.expectedValueOfPlanet(
                            ExploreSite.landing(game, seat, tile, planet, infantry, mechs, exploreOutlook)));
        }

        List<UnitMove> stageGroup(Tile origin) {
            List<UnitMove> known = stageGroups.get(origin.getPosition());
            if (known != null) return known;
            double release = marchRelease(this, origin);
            String position = origin.getPosition();
            UnitHolder space = BoardView.space(origin);
            List<UnitMove> ships = new ArrayList<>();
            for (UnitType type : BoardView.MOVING_SHIPS) {
                int count = BoardView.count(space, seat, type);
                if (count > 0) ships.add(new UnitMove(position, BoardView.SPACE, type, count));
            }
            List<UnitMove> group = release > 0
                    ? defense().holdBack(origin, List.of(), ships, null, release)
                    : defense().holdBack(origin, List.of(), ships);
            stageGroups.put(position, group);
            return group;
        }

        CustodiansRace.Snapshot race() {
            if (race == null) race = CustodiansRace.of(game, seat);
            return race;
        }

        boolean approaches(Tile tile) {
            return !tile.isMecatol(game) && race().isOpen();
        }

        double approachGain(Tile destination) {
            return approachGains.computeIfAbsent(destination.getPosition(), position -> {
                OptionalInt idle = race().idleArrival(seat);
                OptionalInt moved = race().arrivalFrom(seat, destination);
                OptionalInt best = idle.isEmpty() ? moved : earlier(idle, moved);
                return race().raceValue(seat, best, CustodiansRace.Order.UNKNOWN)
                        - race().raceValue(seat, idle, CustodiansRace.Order.UNKNOWN);
            });
        }

        double approachGain(Tile destination, List<UnitMove> moves) {
            if (!cannonRisk()) return approachGain(destination);
            int hitPoints = stagedHitPoints(destination, moves);
            return approachGains.computeIfAbsent(destination.getPosition() + "|" + hitPoints, key -> {
                OptionalInt idle = race().idleArrival(seat);
                OptionalInt moved = race().arrivalFrom(seat, destination);
                if (moved.isEmpty() || idle.isPresent() && idle.getAsInt() <= moved.getAsInt()) return 0.0;
                double staged = race().coverSurvival(seat, hitPoints);
                return race().raceValue(seat, moved, CustodiansRace.Order.UNKNOWN, staged)
                        - race().raceValue(seat, idle, CustodiansRace.Order.UNKNOWN);
            });
        }

        private int stagedHitPoints(Tile destination, List<UnitMove> moves) {
            UnitHolder space = BoardView.space(destination);
            Map<UnitType, Integer> ships = new EnumMap<>(BoardView.ships(space, seat));
            Map<UnitType, Integer> damaged = new EnumMap<>(UnitType.class);
            ships.keySet().forEach(type -> damaged.put(type, BoardView.damaged(space, seat, type)));
            int groundForces = BoardView.groundForces(space, seat);
            for (UnitMove move : moves) {
                if (BoardView.GROUND_FORCES.contains(move.type())) groundForces += move.count();
                else ships.merge(move.type(), move.count(), Integer::sum);
            }
            return CannonDice.landingHitPoints(seat, ships, damaged, groundForces);
        }

        private static OptionalInt earlier(OptionalInt first, OptionalInt second) {
            if (second.isEmpty()) return first;
            return OptionalInt.of(Math.min(first.getAsInt(), second.getAsInt()));
        }

        Optional<TacticalPlan> expansionPlan(Tile tile) {
            Optional<TacticalPlan> known = expansions.get(tile.getPosition());
            if (known != null) return known;
            Optional<TacticalPlan> computed = expand(this, tile);
            expansions.put(tile.getPosition(), computed);
            return computed;
        }

        boolean marchesFrom(String position) {
            if (march == null) march = FractureMarch.of(game, seat);
            return march.filter(found -> found.position().equals(position)).isPresent();
        }

        FractureScreen screen() {
            if (screen == null)
                screen = new FractureScreen(game, seat, defense().standings());
            return screen;
        }

        Territory territory() {
            if (territory == null) territory = Territory.of(game, seat);
            return territory;
        }

        double expansionZoneBonus(Tile tile) {
            return zoneBonus(game, territory().zone(tile));
        }

        GroundCampaign campaign() {
            return defense().campaign();
        }

        DefenseOutlook defense() {
            if (defense == null) defense = new DefenseOutlook(game, seat);
            return defense;
        }

        OffenseOutlook offense() {
            if (offense == null) offense = new OffenseOutlook(game, seat, defense());
            return offense;
        }

        double exposure(Tile tile, List<UnitMove> arriving, List<UnitMove> landed) {
            if (exposure == null) exposure = new Exposure(game, seat, defense());
            Defenders after = defense().defendersAt(tile).arriving(arriving).minus(landed);
            return exposure.added(tile, after, arriving);
        }

        Optional<TacticalPlan> attackPlan(Tile tile) {
            Optional<TacticalPlan> known = attacks.get(tile.getPosition());
            if (known != null) return known;
            Optional<TacticalPlan> computed = sharedAttack(tile);
            attacks.put(tile.getPosition(), computed);
            return computed;
        }

        private Optional<TacticalPlan> sharedAttack(Tile tile) {
            if (!Reentry.holdsNone()) return bestAttack(this, tile);
            return DecisionMemo.remember(
                    () -> bestAttack(this, tile),
                    SHARED_ATTACKS,
                    game,
                    game.getLastModifiedDate(),
                    unsavedState(game),
                    Objects.toString(PromiseBook.stored(game), ""),
                    seat,
                    tile.getPosition(),
                    freed,
                    tokenFree,
                    FleetLimit.ships(seat),
                    MoveBoost.extra(seat),
                    ShipSpeed.flankSpeedPlayed(game, seat, activeSystem(game)),
                    MoveEnablers.key(game, seat),
                    MovementAssumptions.key(),
                    SkippedSpaceCombat.assumedFaction(),
                    DecidingSeat.currentUserId(),
                    ImaginedTurn.cacheMark(seat),
                    ImaginedTurn.seatFaction(),
                    TokenPurchase.estimatingPlans(),
                    WinOdds.pricingMecatolTake());
        }

        ObjectiveValue objectives() {
            if (objectives == null) objectives = new ObjectiveValue(game, seat);
            return objectives;
        }

        Footprint footprintAfter(Tile target, List<UnitMove> moves, Collection<String> gainedPlanets) {
            List<Footprint.Move> footprintMoves = moves.stream()
                    .map(move -> new Footprint.Move(move.origin(), move.holder(), move.type(), move.count()))
                    .toList();
            return objectives().before().after(target.getPosition(), footprintMoves, gainedPlanets);
        }

        double objectiveGain(Tile target, List<UnitMove> moves, Collection<String> gainedPlanets) {
            double entering =
                    moves.isEmpty() && gainedPlanets.isEmpty() ? 0 : CommanderGoals.enteringValue(game, seat, target);
            return entering + objectives().gain(footprintAfter(target, moves, gainedPlanets), pointsReturned(target));
        }

        boolean winAwarePoints() {
            if (winAwarePoints == null)
                winAwarePoints = AiExperiments.enabled(seat, AiExperiments.Experiment.WIN_AWARE_POINTS);
            return winAwarePoints;
        }

        boolean cannonRisk() {
            if (cannonRisk == null)
                cannonRisk = AiExperiments.enabled(seat, AiExperiments.Experiment.CANNON_COVER_RISK);
            return cannonRisk;
        }

        int pointsReturned(Tile target) {
            if (!winAwarePoints()) return 0;
            return pointsReturned.computeIfAbsent(
                    target.getPosition(), position -> PlayAreaNotes.pointsReturnedOnActivating(game, seat, target));
        }

        double custodiansValue(Tile target) {
            if (!winAwarePoints()) return CUSTODIANS_VALUE;
            if (pointsReturned(target) >= CUSTODIANS_POINTS) return 0;
            if (custodiansPrice == null) {
                custodiansPrice = Math.max(CUSTODIANS_VALUE, ScoringStakes.scoreValue(game, seat, CUSTODIANS_POINTS));
            }
            return custodiansPrice;
        }

        double departureLoss(Tile target, List<UnitMove> base, List<UnitMove> extra, Collection<String> landings) {
            if (extra.isEmpty()) return 0;
            double with = objectiveGain(target, concat(base, extra), landings);
            return Math.min(0, with - objectiveGain(target, base, landings));
        }

        double departureLoss(Tile target, List<UnitMove> moves) {
            return departureLoss(target, List.of(), moves, List.of());
        }

        double seatAdjustment(Tile target, List<UnitMove> moves, StrikeEstimate estimate) {
            if (!SeatStrike.isSeat(game, seat, target)) return 0;
            Footprint departing =
                    footprintAfter(target, moves, estimate.landings().keySet());
            double departingGain = objectives().gainOf(SeatCover.OCCUPY_THE_SEAT, departing);
            return SeatStrike.survivorAdjustment(game, seat, objectives(), target, departingGain, estimate);
        }

        ContextTerms seatTerms(Tile target, StrikeEstimate estimate) {
            if (!SeatStrike.isSeat(game, seat, target)) return ContextTerms.none();
            boolean takes = SeatStrike.takesMecatol(game, seat, estimate);
            double gain = SeatStrike.gain(game, seat, objectives(), target, estimate.survivors(), takes);
            return new ContextTerms(gain, Map.of(), 0, 0, 0, 0, 0, Map.of(), 0, seatStake(target, estimate));
        }

        double seatStake(Tile target, StrikeEstimate estimate) {
            return SeatStrike.immediateStake(game, seat, objectives(), target, estimate);
        }

        double builtGain(Tile tile, ProductionPlanner.BuildPlan build) {
            Map<UnitType, Integer> built = new EnumMap<>(UnitType.class);
            for (ProductionPlanner.BuildOrder order : build.orders())
                built.merge(order.type(), order.units(), Integer::sum);
            ObjectiveValue value = objectives();
            return value.gain(value.before().withBuilt(tile.getPosition(), built), pointsReturned(tile));
        }

        boolean expectsGravityDrive() {
            if (expectsGravityDrive == null) expectsGravityDrive = OpeningHold.awaitsGravityDrive(game, seat);
            return expectsGravityDrive;
        }

        private boolean reachesForAnotherAction(Tile origin, Tile target, UnitType transport) {
            int range = MoveEnablers.laterActivation(
                    () -> nextActionRange(origin, target, transport, expectsGravityDrive()));
            return range > 0 && laterReach(origin, range).containsKey(target.getPosition());
        }

        private int nextActionRange(Tile from, @Nullable Tile to, UnitType type, boolean assumeGravityDrive) {
            int leg = MoveBudget.legBudget(game, seat, type, from, null, false);
            if (leg == 0) return 0;
            return leg
                    + ShipSpeed.arrivalBonus(game, seat, to)
                    + MoveBudget.oneShip(game, seat, to, assumeGravityDrive);
        }

        boolean canPayCustodians() {
            if (canPayCustodians == null) {
                SpendCost cost = SpendCost.influence(CustodiansRace.cost(seat));
                canPayCustodians = ScoringReserve.planForCustodians(game, seat).isPresent()
                        || IconStake.behindCustodians(game, seat)
                                && Wallet.of(game, seat).plan(cost).isPresent();
            }
            return canPayCustodians;
        }

        List<Tile> iconTiles() {
            if (iconTiles == null) iconTiles = IconStake.freeTiles(game, seat);
            return iconTiles;
        }

        int iconDistance(Tile tile) {
            return iconDistances.computeIfAbsent(tile.getPosition(), position -> {
                Map<String, Integer> around = reach(tile, ICON_MARCH_RANGE);
                return iconTiles().stream()
                        .map(prize -> around.get(prize.getPosition()))
                        .filter(Objects::nonNull)
                        .mapToInt(Integer::intValue)
                        .min()
                        .orElse(Integer.MAX_VALUE);
            });
        }

        double mecatolTakeValue() {
            double hold = MecatolCash.points(game, seat) > 0
                    ? MecatolStake.ownHoldValue(game, seat)
                    : MecatolStake.redrawValue(game, seat);
            return hold + Reclamation.captureBonus(game, seat);
        }

        double mecatolCash() {
            if (mecatolCash == null) {
                mecatolCash = MECATOL_CASH_SHARE * ScoringStakes.scoreValue(game, seat, MecatolCash.points(game, seat));
            }
            return mecatolCash;
        }

        boolean offers(Tile tile) {
            if (tokenFree || !freed.isEmpty() || FlagshipRelease.isAssumed(seat)) return true;
            if (offered == null) {
                offered = CheckDistanceHelper.getTileDistancesRelativeToAllYourUnlockedTiles(game, seat)
                        .keySet();
            }
            return offered.contains(tile.getPosition());
        }

        List<Tile> origins() {
            if (origins == null) {
                origins = game.getTileMap().values().stream()
                        .filter(tile -> !tile.hasPlayerCC(seat)
                                || freed.contains(tile.getPosition())
                                || FlagshipRelease.frees(seat, tile))
                        .filter(tile -> BoardView.hasOwnShips(seat, tile))
                        .toList();
            }
            return origins;
        }

        boolean unreachable(Tile tile) {
            return unreachable.computeIfAbsent(tile.getPosition(), position -> noShipCanReach(tile));
        }

        private boolean noShipCanReach(Tile tile) {
            if (BoardView.hasOwnShips(seat, tile) || !commanderPulls(tile).isEmpty()) return false;
            for (Tile origin : origins()) {
                if (origin == tile) continue;
                for (UnitType type : ShipSpeed.paceSetters(game, seat)) {
                    if (BoardView.count(BoardView.space(origin), seat, type) > 0
                            && (canJoin(origin, tile, type) || reachesWithGravityDrive(origin, tile, type))) {
                        return false;
                    }
                }
            }
            return true;
        }

        String rankingKey() {
            return seat.getFaction() + " freed " + freed + " hints " + hints.size() + (tokenFree ? " token-free" : "")
                    + " ships " + FleetLimit.ships(seat);
        }

        ProductionPlanner.BuildPlan buildPlan(Tile tile) {
            return builds.computeIfAbsent(
                    tile.getPosition(), position -> ProductionPlanner.plan(game, seat, tile, 0, defense()));
        }

        boolean linkedReaches(Tile origin, Tile target, UnitType type) {
            return MoveBudget.hasGravleash(seat) ? canJoin(origin, target, type) : reaches(origin, target, type);
        }

        boolean carriesItsOwnSpeed(Tile origin, Tile target, List<UnitMove> moves) {
            if (!MoveBudget.hasGravleash(seat)) return true;
            Set<UnitType> paceSetters = ShipSpeed.paceSetters(game, seat);
            return moves.stream()
                    .filter(move -> move.origin().equals(origin.getPosition()))
                    .filter(move -> paceSetters.contains(move.type()))
                    .anyMatch(move -> reachesWithGravityDrive(origin, target, move.type()));
        }

        boolean canJoin(Tile origin, Tile target, UnitType type) {
            return MoveBudget.canJoin(game, seat, origin, target, type);
        }

        boolean reaches(Tile origin, Tile target, UnitType type) {
            int speed = ShipSpeed.of(game, seat, type, origin, target);
            return speed > 0 && distance(origin, target, type) <= speed;
        }

        boolean reachesWithGravityDrive(Tile origin, Tile target, UnitType type) {
            int speed = ShipSpeed.of(game, seat, type, origin, target);
            return speed > 0 && distance(origin, target, type) <= speed + MoveBudget.oneShip(game, seat, target);
        }

        boolean reachesWithEveryActionBoosts(Tile origin, Tile target, UnitType type) {
            int speed = ShipSpeed.of(game, seat, type, origin, target);
            return speed > 0 && distance(origin, target, type) <= speed + MoveBudget.everyActionOneShip(seat, target);
        }

        boolean withinMoveBoosts(Tile target, List<UnitMove> moves) {
            return MoveBudget.feasible(game, seat, target, departuresOf(moves));
        }

        int moveBoostsNeeded(Tile target, List<UnitMove> moves) {
            return MoveBudget.boostsNeeded(game, seat, target, departuresOf(moves));
        }

        Map<UnitType, Integer> arrivals(
                Tile origin, Tile destination, Map<UnitType, Integer> available, ToDoubleFunction<UnitType> value) {
            if (available.isEmpty()) return Map.of();
            int ships = available.values().stream().mapToInt(Integer::intValue).sum();
            Map<String, Map<UnitType, Integer>> from = Map.of(origin.getPosition(), available);
            return MoveBudget.allocate(game, seat, destination, from, value, ships)
                    .getOrDefault(origin.getPosition(), Map.of());
        }

        Map<String, Map<UnitType, Integer>> arriving(
                Tile destination, Map<String, Map<UnitType, Integer>> available, int supplySlots) {
            return arriving(destination, available, supplySlots, type -> cost(seat, type));
        }

        Map<String, Map<UnitType, Integer>> arriving(
                Tile destination,
                Map<String, Map<UnitType, Integer>> available,
                int supplySlots,
                ToDoubleFunction<UnitType> value) {
            if (available.isEmpty() || supplySlots <= 0) return Map.of();
            return MoveBudget.allocate(game, seat, destination, available, value, supplySlots);
        }

        int laterCapacity(Tile target, List<Tile> excluded, int occupied) {
            String key = target.getPosition() + "#"
                    + excluded.stream().map(Tile::getPosition).toList() + "#" + occupied;
            return laterCapacities.computeIfAbsent(key, ignored -> {
                int room = FleetLimit.ships(seat) - occupied;
                if (room <= 0) return 0;
                Map<String, Map<UnitType, Integer>> within = MoveBudget.shipsWithin(
                        game,
                        seat,
                        target,
                        Journey.nextRound(),
                        origin -> !excluded.contains(origin),
                        type -> BoardView.capacity(seat, type),
                        room);
                int capacity = 0;
                for (Map<UnitType, Integer> ships : within.values()) capacity += capacityOf(seat, ships);
                return capacity;
            });
        }

        int laterGround(Tile target, List<UnitMove> departing, int occupied) {
            String key = "ground#" + target.getPosition() + "#" + departing + "#" + occupied;
            return laterCapacities.computeIfAbsent(key, ignored -> {
                int room = FleetLimit.ships(seat) - occupied;
                if (room <= 0) return 0;
                Map<String, Map<UnitType, Integer>> within = MoveBudget.shipsWithin(
                        game,
                        seat,
                        target,
                        Journey.nextRound(),
                        origin -> true,
                        type -> BoardView.capacity(seat, type),
                        room);
                int ground = 0;
                for (Map.Entry<String, Map<UnitType, Integer>> entry : within.entrySet()) {
                    Tile origin = game.getTileByPosition(entry.getKey());
                    if (origin != null) ground += groundFetchedFrom(origin, entry.getValue(), departing);
                }
                return ground;
            });
        }

        private int groundFetchedFrom(Tile origin, Map<UnitType, Integer> reaching, List<UnitMove> departing) {
            List<UnitMove> left = movesFrom(origin, departing);
            Map<UnitType, Integer> board = BoardView.ships(BoardView.space(origin), seat);
            Map<UnitType, Integer> staying = new EnumMap<>(UnitType.class);
            reaching.forEach((type, count) -> {
                int remaining = board.getOrDefault(type, 0) - countOf(left, type);
                staying.put(type, Math.max(0, Math.min(count, remaining)));
            });
            int loadable = unitCount(availableGroundForces(game, seat, origin, defense(), List.of()))
                    - unitCount(groundIn(left));
            return Math.min(capacityOf(seat, staying), Math.max(0, loadable));
        }

        Map<String, Integer> reach(Tile from, int budget) {
            return reachCache.computeIfAbsent(
                    from.getPosition() + "#" + budget,
                    key -> MovementGraph.distances(game, seat, from.getPosition(), budget));
        }

        Map<String, Integer> breaches() {
            if (breaches == null) breaches = StyxBreach.find(this);
            return breaches;
        }

        Map<String, Integer> clearedReach(Tile from, Tile wall) {
            return clearedReachCache.computeIfAbsent(
                    from.getPosition() + "#" + wall.getPosition(),
                    key -> MoveEnablers.laterActivation(() -> MovementGraph.distancesClearing(
                            game, seat, from.getPosition(), STYX_MARCH_HORIZON, Set.of(wall.getPosition()))));
        }

        Map<String, Integer> laterReach(Tile from, int budget) {
            return laterReachCache.computeIfAbsent(
                    from.getPosition() + "#" + budget,
                    key -> MoveEnablers.laterActivation(
                            () -> MovementGraph.distances(game, seat, from.getPosition(), budget)));
        }

        int distance(Tile origin, Tile target, UnitType type) {
            return riftingReach(origin, searchBudget(origin, type))
                    .getOrDefault(target.getPosition(), Integer.MAX_VALUE);
        }

        private Map<String, Integer> riftingReach(Tile from, int budget) {
            return riftingReachCache.computeIfAbsent(
                    from.getPosition() + "#" + budget,
                    key -> MovementGraph.riftingDistances(game, seat, from.getPosition(), budget));
        }

        double pricedQuick(Tile target, Candidate candidate) {
            return pricedQuickScores.computeIfAbsent(
                    candidate,
                    found -> riftPricedScore(
                            this, target, found.moves(), found.quick().score()));
        }

        private int searchBudget(Tile origin, UnitType type) {
            int base = ShipSpeed.base(game, seat, type, origin);
            int ceiling = base == 0
                    ? 0
                    : base + ShipSpeed.fleetBonusCeiling(game, seat, origin) + MoveBudget.oneShipCeiling(game, seat);
            return Math.max(ceiling, MoveBudget.searchBudget(game, seat, origin));
        }

        int rangeNow(Tile origin, Tile target, UnitType type) {
            int leg = MoveBudget.legBudget(game, seat, type, origin, target, true);
            return leg == 0 ? 0 : leg + MoveBudget.oneShip(game, seat, target);
        }

        int onwardRange(Tile staging, Tile target, UnitType type, int legs) {
            return MoveEnablers.laterActivation(
                    () -> MoveBudget.laterRoundBudget(game, seat, type, staging, target, legs));
        }

        boolean reachesOnward(Tile staging, Tile target, UnitType type, int legs) {
            int range = onwardRange(staging, target, type, legs);
            return range > 0 && laterReach(staging, range).containsKey(target.getPosition());
        }

        int unboostedRangeNow(Tile origin, Tile target, UnitType type) {
            return MoveBudget.legBudget(game, seat, type, origin, target, true);
        }

        int unboostedOnwardRange(Tile staging, Tile target, UnitType type, int legs) {
            return MoveEnablers.laterActivation(
                    () -> MoveBudget.unboostedLaterRoundBudget(game, seat, type, staging, target, legs));
        }

        boolean reachesOnwardUnboosted(Tile staging, Tile target, UnitType type, int legs) {
            int range = unboostedOnwardRange(staging, target, type, legs);
            return range > 0 && laterReach(staging, range).containsKey(target.getPosition());
        }

        boolean boostsOneShip() {
            return marchProgress(seat) && !MoveBudget.hasGravleash(seat);
        }

        double laterRoundsShare(int laterRounds) {
            if (laterRounds <= 0) return 1;
            return GameHorizon.laterRoundsShare(game, laterRounds, lastRoundChance());
        }

        double lastRoundChance() {
            if (lastRoundChance == null) lastRoundChance = GameHorizon.lastRoundChance(game, seat);
            return lastRoundChance;
        }

        double routeShare() {
            if (routeShare == null) routeShare = FractureCampaign.routeShare(game, seat, territory());
            return routeShare;
        }

        int forwardNeed(Tile tile, UnitType transport) {
            return forwardNeeds.computeIfAbsent(tile.getPosition() + "#" + transport, key -> {
                int range = MoveEnablers.laterActivation(() -> nextActionRange(tile, null, transport, false));
                if (range <= 0) return 0;
                return laterReach(tile, range).keySet().stream()
                        .filter(position -> !position.equals(tile.getPosition()))
                        .map(game::getTileByPosition)
                        .filter(Objects::nonNull)
                        .mapToInt(this::claimablePlanets)
                        .sum();
            });
        }

        int reservedForOtherTransports(Tile origin, Tile target, List<UnitMove> leaving) {
            Map<UnitType, Integer> staying = new EnumMap<>(UnitType.class);
            for (UnitType type : transportPreference(seat)) {
                int left = hullsAt(BoardView.space(origin), seat, type) - countOf(leaving, type);
                if (left > 0 && BoardView.capacity(seat, type) > 0) staying.put(type, left);
            }
            int reserved = 0;
            for (Map.Entry<UnitType, Integer> ships : staying.entrySet()) {
                int need = otherExpansionNeed(origin, target, ships.getKey());
                reserved += Math.min(need, ships.getValue() * BoardView.capacity(seat, ships.getKey()));
            }
            return reserved;
        }

        private int otherExpansionNeed(Tile origin, Tile target, UnitType transport) {
            return game.getTileMap().values().stream()
                    .filter(other -> other != target && other != origin)
                    .filter(other -> reachesForAnotherAction(origin, other, transport))
                    .mapToInt(this::claimablePlanets)
                    .max()
                    .orElse(0);
        }

        private int claimablePlanets(Tile tile) {
            if (BoardView.hasEnemyUnits(game, seat, tile)) return 0;
            return (int) tile.getPlanetUnitHolders().stream()
                    .filter(planet -> BoardView.controller(game, planet.getName()) == null)
                    .filter(planet -> !BoardView.hasCustodians(planet))
                    .count();
        }

        List<CommanderReach.Pull> commanderPulls(Tile tile) {
            return commanderPulls.computeIfAbsent(tile.getPosition(), position -> {
                boolean custodiansToPay = tile.getPlanetUnitHolders().stream().anyMatch(BoardView::hasCustodians);
                return custodiansToPay ? List.of() : CommanderReach.pulls(game, seat, tile, garrison());
            });
        }

        List<UnitMove> commanderMoves(Tile tile) {
            return commanderPulls(tile).stream()
                    .map(pull -> new UnitMove(pull.position(), pull.planet(), pull.type(), 1))
                    .toList();
        }

        Map<UnitType, Integer> commanderForces(Tile tile) {
            Map<UnitType, Integer> forces = new EnumMap<>(UnitType.class);
            commanderPulls(tile).forEach(pull -> forces.merge(pull.type(), 1, Integer::sum));
            return forces;
        }

        CommanderReach.Garrison garrison() {
            return garrisonOf(game, defense());
        }

        List<Double> cannonChances(Tile tile) {
            return cannonChances.computeIfAbsent(
                    tile.getPosition(), position -> CannonExposure.dieChances(game, seat, tile));
        }
    }
}
