package ti4.ai.nekro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.actioncards.ActionCardRules;
import ti4.ai.endurance.StallCount;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.FleetLimit;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.scoring.ObjectiveCatalog;
import ti4.ai.scoring.ObjectivePolicy;
import ti4.ai.scoring.Wallet;
import ti4.ai.strategy.TechPath;
import ti4.ai.strategy.TokenPlan;
import ti4.ai.tactical.ProductionPlanner;
import ti4.ai.tactical.StyxStageByStrike;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;

@UtilityClass
public class CommandTokenPolicy {

    private static final int STATUS_PHASE_GAIN = 2;
    private static final int BASE_FLEET = 3;
    private static final int EARLY_ROUNDS = 2;
    private static final int EARLY_FLEET = 3;
    private static final int SPARE_FLEET = 2;
    private static final int TACTIC_FIRST = 2;
    private static final int STRATEGY_TARGET = 2;
    private static final int TACTIC_PLENTY = 5;
    private static final int STRATEGY_MAX = 3;
    private static final int STACKING_FLEET_CAP = 5;
    private static final int BUILD_FLEET_MIN_CAPACITY = 4;
    private static final int BUILD_FLEET_MIN_RESOURCES = 6;
    private static final int AVERAGE_SHIP_COST = 3;
    private static final int TACTIC_BEFORE_BUILDING = 3;
    private static final String RAISE_A_FLEET = "raise_fleet";
    private static final int RAISE_A_FLEET_SHIPS = 5;
    private static final String COMMAND_AN_ARMADA = "command_armada";
    private static final int ARMADA_SHIPS = 8;
    private static final int SHIPS_BUILT_PER_ROUND = 2;
    private static final String FLEET_REGULATIONS = "regulations";
    private static final int REGULATED_FLEET = 4;
    private static final String ACTION_PHASE = "action";
    private static final int FIRST_ROUND_PULLED_TO_FLEET = 2;
    private static final int FULL_FLEET_ROUND = 3;
    private static final int FRACTURE_FLEET_SHIPS = 3;
    private static final int STYX_STRIKE_FLEET_MIN_TOKENS = 4;

    public enum Pool {
        TACTIC("tactic"),
        FLEET("fleet"),
        STRATEGY("strategy");

        private final String id;

        Pool(String id) {
            this.id = id;
        }

        public String grow() {
            return "increase_" + id + "_cc";
        }

        public String shrink() {
            return "decrease_" + id + "_cc";
        }

        int count(Player seat) {
            return switch (this) {
                case TACTIC -> seat.getTacticalCC();
                case FLEET -> seat.getFleetCC();
                case STRATEGY -> seat.getStrategicCC();
            };
        }
    }

    private record Level(Pool pool, int count) {}

    private static final List<Level> FOLLOWS_FIRST = List.of(
            new Level(Pool.STRATEGY, 1),
            new Level(Pool.STRATEGY, STRATEGY_TARGET),
            new Level(Pool.TACTIC, TACTIC_FIRST));
    private static final List<Level> TWO_TACTICS_PER_STRATEGY = List.of(
            new Level(Pool.TACTIC, 2),
            new Level(Pool.STRATEGY, 1),
            new Level(Pool.TACTIC, 4),
            new Level(Pool.STRATEGY, STRATEGY_TARGET));

    public static int statusPhaseGain(Player seat) {
        int gain = STATUS_PHASE_GAIN;
        if (seat.hasAbility("versatile")) gain++;
        if (seat.hasTech("hm")) gain++;
        if (seat.hasTech("tf-inheritancesystems")) gain++;
        if (holdsOthersNote(seat, "ce")) gain++;
        if (holdsOthersNote(seat, "malevolency") && seat.getMahactCC().isEmpty()) gain--;
        return gain;
    }

    private static boolean holdsOthersNote(Player seat, String note) {
        return seat.getPromissoryNotes().containsKey(note) && !seat.ownsPromissoryNote(note);
    }

    public static int statusPhaseGainWithinReinforcements(Game game, Player seat) {
        return Math.min(statusPhaseGain(seat), gainWithinReinforcements(game, seat));
    }

    public static int gainWithinReinforcements(Game game, Player seat) {
        int reinforcementsBeforeGain =
                seat.getCommandTokenLimit() - Helper.getCCCount(game, seat.getColor()) + netGainSoFar(game, seat);
        return Math.max(0, reinforcementsBeforeGain);
    }

    public static int netGainSoFar(Game game, Player seat) {
        String original = game.getStoredValue("originalCCsFor" + seat.getFaction());
        if (original.isBlank()) return 0;
        return ButtonHelper.checkNetGain(seat, original);
    }

    public static String poolToGrow(Game game, Player seat) {
        for (Level level : priorities(game, seat)) {
            if (level.pool().count(seat) < level.count()) return level.pool().grow();
        }
        return Pool.TACTIC.grow();
    }

    public static Optional<String> poolToRedistributeFrom(Game game, Player seat) {
        Map<Pool, Integer> ideal = ideal(game, seat, totalTokens(seat));
        for (Pool pool : List.of(Pool.FLEET, Pool.STRATEGY, Pool.TACTIC)) {
            if (pool.count(seat) > ideal.get(pool)) return Optional.of(pool.shrink());
        }
        return Optional.empty();
    }

    public static List<String> poolsToShrink(Game game, Player seat) {
        Map<Pool, Integer> ideal = ideal(game, seat, Math.max(0, totalTokens(seat) - 1));
        int fleetFloor = Math.max(
                Math.max(0, largestStack(game, seat) - fleetBonus(seat)),
                fleetKeptForBuilding(game, seat, fleetCap(game, seat)));
        List<Pool> order = new ArrayList<>(List.of(Pool.FLEET, Pool.STRATEGY, Pool.TACTIC));
        order.removeIf(pool -> pool.count(seat) <= 0);
        order.sort(Comparator.comparing((Pool pool) -> pool == Pool.FLEET && seat.getFleetCC() <= fleetFloor)
                .thenComparingInt(pool -> ideal.get(pool) - pool.count(seat)));
        return order.stream().map(Pool::shrink).toList();
    }

    public static Map<Pool, Integer> ideal(Game game, Player seat, int tokens) {
        Map<Pool, Integer> allocation = new EnumMap<>(Pool.class);
        for (Pool pool : Pool.values()) allocation.put(pool, 0);
        int remaining = tokens;
        for (Level level : priorities(game, seat)) {
            int take = Math.min(remaining, Math.max(0, level.count() - allocation.get(level.pool())));
            allocation.merge(level.pool(), take, Integer::sum);
            remaining -= take;
        }
        allocation.merge(Pool.TACTIC, remaining, Integer::sum);
        return allocation;
    }

    public static Map<Pool, Integer> idealKeepingFleet(Game game, Player seat, int tokens) {
        Map<Pool, Integer> allocation = new EnumMap<>(Pool.class);
        for (Pool pool : Pool.values()) allocation.put(pool, 0);
        allocation.put(Pool.FLEET, Math.min(tokens, seat.getFleetCC()));
        int remaining = tokens - allocation.get(Pool.FLEET);
        for (Level level : priorities(game, seat)) {
            if (level.pool() == Pool.FLEET) continue;
            int take = Math.min(remaining, Math.max(0, level.count() - allocation.get(level.pool())));
            allocation.merge(level.pool(), take, Integer::sum);
            remaining -= take;
        }
        allocation.merge(Pool.TACTIC, remaining, Integer::sum);
        return allocation;
    }

    public static Optional<String> midRoundSurplus(Game game, Player seat) {
        Map<Pool, Integer> ideal = idealKeepingFleet(game, seat, totalTokens(seat));
        for (Pool pool : List.of(Pool.STRATEGY, Pool.TACTIC)) {
            if (pool.count(seat) > ideal.get(pool)) return Optional.of(pool.shrink());
        }
        return Optional.empty();
    }

    public static String poolToRefill(Game game, Player seat) {
        Map<Pool, Integer> ideal = idealKeepingFleet(game, seat, totalTokens(seat) - netGainSoFar(game, seat));
        return List.of(Pool.TACTIC, Pool.STRATEGY).stream()
                .max(Comparator.comparingInt(pool -> ideal.get(pool) - pool.count(seat)))
                .orElse(Pool.TACTIC)
                .grow();
    }

    private static List<Level> priorities(Game game, Player seat) {
        int largest = largestStack(game, seat);
        int bonus = fleetBonus(seat);
        int cap = fleetCap(game, seat);
        int heroFleet = ProductionPlanner.heroFleetTarget(game, seat);
        if (ACTION_PHASE.equalsIgnoreCase(game.getPhaseOfGame())) {
            TokenPlan plan = TokenPlan.of(game, seat);
            int growth = Math.min(cap, plannedFleetCap(game.getRound()));
            return List.of(
                    new Level(Pool.FLEET, Math.min(cap, largest) - bonus),
                    new Level(Pool.TACTIC, 1),
                    new Level(Pool.FLEET, fleetKeptForBuilding(game, seat, cap)),
                    new Level(Pool.FLEET, Math.min(cap, heroFleet) - bonus),
                    new Level(Pool.FLEET, Math.min(cap, fleetForAnOpenSlot(game, seat, largest, cap)) - bonus),
                    new Level(Pool.FLEET, Math.min(cap, objectiveFleet(game, seat, largest, cap)) - bonus),
                    new Level(Pool.FLEET, Math.min(cap, fractureFleet(game, seat, largest)) - bonus),
                    new Level(Pool.FLEET, Math.min(cap, FractureCampaign.gatheringFleet(game, seat)) - bonus),
                    new Level(Pool.STRATEGY, plan.strategy()),
                    new Level(Pool.TACTIC, plan.tactic()),
                    new Level(Pool.FLEET, Math.min(cap, roundFleet(game.getRound()))),
                    new Level(Pool.FLEET, Math.min(cap, roundFleetStretch(game.getRound()))),
                    new Level(Pool.FLEET, Math.min(growth, stackingFleet(game, seat, largest)) - bonus));
        }
        int growth = Math.min(cap, plannedFleetCap(game.getRound() + 1));
        List<Level> levels = new ArrayList<>(List.of(
                new Level(Pool.FLEET, Math.min(cap, largest) - bonus),
                new Level(Pool.TACTIC, 1),
                new Level(Pool.FLEET, Math.min(cap, heroFleet) - bonus),
                new Level(Pool.FLEET, Math.min(cap, fleetForAnOpenSlot(game, seat, largest, cap)) - bonus)));
        levels.addAll(styxTakingFleet(game, seat, largest, cap, bonus));
        levels.addAll(styxStrikeFleet(game, seat, cap, bonus));
        levels.addAll(fearsAStall(game, seat) ? TWO_TACTICS_PER_STRATEGY : FOLLOWS_FIRST);
        levels.add(new Level(Pool.FLEET, Math.min(cap, FractureCampaign.gatheringFleet(game, seat)) - bonus));
        levels.add(new Level(Pool.FLEET, Math.min(cap, SPARE_FLEET)));
        levels.add(new Level(Pool.FLEET, Math.min(cap, fleetEnteringRound(game.getRound() + 1, false))));
        int toBuild = fleetToBuild(game, seat, true);
        if (toBuild > 0) {
            levels.add(new Level(Pool.TACTIC, TACTIC_BEFORE_BUILDING));
            levels.add(new Level(Pool.FLEET, Math.min(growth, toBuild) - bonus));
        }
        levels.addAll(List.of(
                new Level(Pool.FLEET, Math.min(cap, objectiveFleet(game, seat, largest, cap)) - bonus),
                new Level(Pool.STRATEGY, strategyTarget(game, seat)),
                new Level(Pool.FLEET, Math.min(cap, fleetEnteringRound(game.getRound() + 1, true))),
                new Level(Pool.FLEET, Math.min(cap, fractureFleet(game, seat, largest)) - bonus),
                new Level(Pool.FLEET, Math.min(growth, stackingFleet(game, seat, largest)) - bonus),
                new Level(Pool.TACTIC, TACTIC_PLENTY),
                new Level(Pool.STRATEGY, STRATEGY_MAX)));
        return levels;
    }

    static int roundFleet(int round) {
        if (round < FIRST_ROUND_PULLED_TO_FLEET) return 0;
        return round < FULL_FLEET_ROUND ? FIRST_ROUND_PULLED_TO_FLEET : FULL_FLEET_ROUND;
    }

    static int roundFleetStretch(int round) {
        return round < FIRST_ROUND_PULLED_TO_FLEET ? 0 : roundFleet(round) + 1;
    }

    static int fleetEnteringRound(int round, boolean stretch) {
        if (round <= FIRST_ROUND_PULLED_TO_FLEET) return 0;
        return stretch ? roundFleetStretch(round) : roundFleet(round);
    }

    private static int plannedFleetCap(int round) {
        return round <= EARLY_ROUNDS ? EARLY_FLEET : STACKING_FLEET_CAP;
    }

    private static boolean fearsAStall(Game game, Player seat) {
        double rivalStalls = game.getRealPlayers().stream()
                .filter(other -> other != seat)
                .mapToDouble(other -> StallCount.of(game, other, seat))
                .max()
                .orElse(0);
        return Math.round(rivalStalls - StallCount.besidesTokens(game, seat, seat)) > 1;
    }

    private static boolean strategizeHeld(Game game, Player seat) {
        return ActionCardRules.holdsPlayableStrategize(game, seat);
    }

    private static int strategyTarget(Game game, Player seat) {
        boolean onARoute = seat.getSecretsUnscored().containsKey(TechPath.ADAPT_NEW_STRATEGIES)
                && TechPath.researchesNeeded(game, seat, TechPath.ADAPT_NEW_STRATEGIES)
                                .orElse(0)
                        > 0
                && TechPath.reachable(game, seat, TechPath.ADAPT_NEW_STRATEGIES);
        int target = onARoute ? STRATEGY_TARGET + 1 : STRATEGY_TARGET;
        return strategizeHeld(game, seat) ? target + 1 : target;
    }

    private static int fleetForAnOpenSlot(Game game, Player seat, int largest, int cap) {
        return holdsAnotherFreePublic(game, seat) ? 0 : objectiveFleet(game, seat, largest, cap);
    }

    private static boolean holdsAnotherFreePublic(Game game, Player seat) {
        return ObjectivePolicy.scorablePublics(game, seat).stream()
                .filter(id -> !ObjectiveCatalog.isSpend(id))
                .anyMatch(id -> !RAISE_A_FLEET.equals(id) && !COMMAND_AN_ARMADA.equals(id));
    }

    private static int objectiveFleet(Game game, Player seat, int largest, int cap) {
        int target = 0;
        if (wantsUnscored(game, seat, RAISE_A_FLEET) && cap >= RAISE_A_FLEET_SHIPS) target = RAISE_A_FLEET_SHIPS;
        if (wantsUnscored(game, seat, COMMAND_AN_ARMADA)) {
            int fieldable = nonFighterShipsOnBoard(game, seat) + SHIPS_BUILT_PER_ROUND;
            target = Math.max(target, Math.min(ARMADA_SHIPS, Math.max(RAISE_A_FLEET_SHIPS, fieldable)));
        }
        return Math.min(target, largest + SHIPS_BUILT_PER_ROUND);
    }

    private static List<Level> styxTakingFleet(Game game, Player seat, int largest, int cap, int bonus) {
        if (!FractureCampaign.takesStyx(seat)) return List.of();
        int taking = Math.min(FractureCampaign.TAKING_SHIPS, fractureFleet(game, seat, largest));
        if (taking <= 0) return List.of();
        return List.of(
                new Level(Pool.STRATEGY, 1),
                new Level(Pool.TACTIC, TACTIC_FIRST),
                new Level(Pool.FLEET, Math.min(cap, taking) - bonus));
    }

    private static List<Level> styxStrikeFleet(Game game, Player seat, int cap, int bonus) {
        if (totalTokens(seat) < STYX_STRIKE_FLEET_MIN_TOKENS) return List.of();
        int wanted = StyxStageByStrike.fleetTokensWanted(game, seat);
        if (wanted <= 0) return List.of();
        return List.of(
                new Level(Pool.STRATEGY, 1),
                new Level(Pool.TACTIC, TACTIC_FIRST),
                new Level(Pool.FLEET, Math.min(cap, seat.getFleetCC() + bonus + wanted) - bonus));
    }

    private static int fractureFleet(Game game, Player seat, int largest) {
        boolean ownRoute = FractureCampaign.routeShare(game, seat) >= 1;
        if (!ownRoute || FractureCampaign.dock(game, seat).isEmpty()) return 0;
        if (FractureCampaign.takesStyx(seat)) return FractureCampaign.fleetShips(game, seat);
        return largest >= BASE_FLEET - 1 ? FRACTURE_FLEET_SHIPS : 0;
    }

    private static int fleetKeptForBuilding(Game game, Player seat, int cap) {
        return Math.min(seat.getFleetCC(), Math.min(cap, fleetToBuild(game, seat, false)) - fleetBonus(seat));
    }

    private static int fleetToBuild(Game game, Player seat, boolean nextRound) {
        Tile dock = null;
        int production = 0;
        for (Tile tile : game.getTileMap().values()) {
            if (!tile.containsPlayersUnits(seat)) continue;
            int here = Helper.getProductionValue(seat, game, tile, false);
            if (here > production) {
                dock = tile;
                production = here;
            }
        }
        int budget = buildBudget(game, seat, nextRound);
        if (dock == null || production < BUILD_FLEET_MIN_CAPACITY || budget < BUILD_FLEET_MIN_RESOURCES) return 0;
        int affordableShips = Math.min(production, budget / AVERAGE_SHIP_COST);
        return BoardView.nonFighterShips(BoardView.space(dock), seat) + affordableShips;
    }

    private static int buildBudget(Game game, Player seat, boolean nextRound) {
        Integer planets =
                nextRound ? Helper.getPlayerResourcesTotal(seat, game) : Helper.getPlayerResourcesAvailable(seat, game);
        return (planets == null ? 0 : planets) + seat.getTg() * Wallet.tradeGoodValue(seat);
    }

    private static int stackingFleet(Game game, Player seat, int largest) {
        boolean shipsCouldJoin = nonFighterShipsOnBoard(game, seat) > largest;
        return shipsCouldJoin && largest >= BASE_FLEET ? Math.min(STACKING_FLEET_CAP, largest + 1) : 0;
    }

    private static int fleetCap(Game game, Player seat) {
        return ButtonHelper.isLawInPlay(game, FLEET_REGULATIONS)
                ? REGULATED_FLEET + fleetBonus(seat)
                : Integer.MAX_VALUE;
    }

    private static int fleetBonus(Player seat) {
        return FleetLimit.bonus(seat);
    }

    private static int totalTokens(Player seat) {
        return seat.getTacticalCC() + seat.getFleetCC() + seat.getStrategicCC();
    }

    private static int nonFighterShipsOnBoard(Game game, Player seat) {
        int ships = 0;
        for (Tile tile : game.getTileMap().values()) ships += BoardView.nonFighterShips(BoardView.space(tile), seat);
        return ships;
    }

    private static int largestStack(Game game, Player seat) {
        int largest = 0;
        for (Tile tile : game.getTileMap().values()) {
            largest = Math.max(largest, BoardView.nonFighterShips(BoardView.space(tile), seat));
        }
        return largest;
    }

    private static boolean wantsUnscored(Game game, Player seat, String objective) {
        return game.getRevealedPublicObjectives().containsKey(objective)
                && !game.getScoredPublicObjectives()
                        .getOrDefault(objective, List.of())
                        .contains(seat.getUserID());
    }
}
