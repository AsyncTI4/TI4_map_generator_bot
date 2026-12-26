package ti4.ai.tactical;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.DoubleSupplier;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.FlagshipRating;
import ti4.ai.eval.FleetLimit;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.eval.FracturePrize;
import ti4.ai.eval.GameHorizon;
import ti4.ai.eval.ImaginedTurn;
import ti4.ai.eval.MoveBudget;
import ti4.ai.eval.MovementGraph;
import ti4.ai.eval.Threats;
import ti4.ai.eval.ValueScale;
import ti4.ai.letnev.GravleashPlan;
import ti4.ai.scoring.Footprint;
import ti4.ai.scoring.ObjectivePolicy;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.scoring.ScoringReserve;
import ti4.ai.scoring.SpendCost;
import ti4.ai.scoring.Wallet;
import ti4.ai.strategy.OpeningHold;
import ti4.ai.strategy.StrategyCardRules;
import ti4.ai.strategy.TechnologyFollowReserve;
import ti4.ai.strategy.TokenPurchase;
import ti4.ai.trace.Thinking;
import ti4.ai.winnu.WinnuProduction;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;
import ti4.model.UnitModel;

@UtilityClass
public class ProductionPlanner {

    public static final int MIN_UNITS = 4;
    public static final double MIN_BUILD_RESOURCES = 6;
    private static final String FREE_FLAGSHIP_COMMANDER = "nomadcommander";
    private static final Set<String> UNCAPPED_UNITS = Set.of("ff", "gf");
    private static final int OPENING_ROUND = 1;
    private static final int DEFENSE_FIELD = 7;
    private static final int BONUS_FIELD = 8;
    private static final String BELLUM_GLORIOSUM = "solbt";
    private static final String GENESIS = "sol_flagship";
    public static final String BELLUM_SOURCE = "solBtBuild";
    private static final int WANTED_DREADNOUGHTS = 4;
    private static final int EXPANSION_ROUNDS = 2;
    private static final double FRONTLINE_BONUS = 0.5;
    private static final int FRONTLINE_RANGE = 2;
    private static final int FRACTURE_RANGE = 2;
    private static final int FRACTURE_DREADNOUGHTS = 5;
    private static final double FRACTURE_FLEET_VALUE_PER_RESOURCE = 0.75;
    private static final int STYX_JUMP_SYSTEMS = 2;
    private static final int STYX_JUMP_SHIPS = 2;
    private static final List<UnitType> JUMP_SHIP_CHOICES = List.of(UnitType.Cruiser, UnitType.Destroyer);
    private static final String GRAVITY_DRIVE = "gd";
    private static final double MAX_HURT_WEIGHT = 1.5;
    private static final double OUTLYING_SHARE = 0.5;
    private static final int WANTED_UPGRADED_LIGHT_SHIPS = 4;
    private static final int WANTED_CRUISERS = 2;
    private static final int WANTED_MECHS = 2;
    static final int WANTED_SPARE_INFANTRY = 4;
    private static final int MIN_SPARE_INFANTRY = 2;
    private static final int INFANTRY_ROOM_PER_CARRIER = 2;
    private static final double GROUND_SHARE_OF_OPEN_ROOM = 0.5;
    private static final int MIN_EXPANSION_TRANSPORT_CAPACITY = 2;
    private static final int MIN_CARGO_LOAD = INFANTRY_ROOM_PER_CARRIER;
    private static final double BUILT_CARGO_SHARE = 0.5;
    private static final double PRESENCE_SCORE_TOLERANCE = 1e-9;
    private static final double SWAP_DEFENSE_TOLERANCE = 1e-9;
    private static final int ENABLING_SHIPS = 2;
    private static final int MIGHTY_FLEET_DREADNOUGHTS = 5;
    private static final int ARMADA_SHIPS = 8;
    private static final int RAISE_A_FLEET_SHIPS = 5;
    private static final double CHEAPEST_UNIT_COST = 0.5;
    private static final int INFANTRY_PER_RESOURCE = 2;
    private static final int RESEARCH_SAVINGS = 4;
    private static final double SUSTAINING_CARRIER_BONUS = 0.5;
    private static final double NEEDED_INFANTRY_VALUE = 0.5;
    private static final double SCORING_VALUE_PER_RESOURCE = 0.5;
    private static final double ENABLER_VALUE = 0.3 * ObjectiveValue.VICTORY_POINT_VALUE;
    private static final double FILLER_VALUE_PER_RESOURCE = 0.5;
    private static final double EARLY_FILLER_DISCOUNT = 0.3;
    private static final double UNUPGRADED_LIGHT_SHIP_SHARE = 0.6;
    private static final String MARVEL_OBJECTIVE = "engineer_marvel";
    private static final String RAISE_A_FLEET = "raise_fleet";
    private static final String COMMAND_AN_ARMADA = "command_armada";
    private static final String SUPREMACY = "supremacy";
    private static final String MIGHTY_FLEET = "gamf";
    private static final String UNVEIL_FLAGSHIP = "uf";
    private static final String MAKE_AN_EXAMPLE = "mew";
    private static final int MAX_DEFENSE_BUNDLES = 6;
    private static final int MAX_DEFENSE_BUNDLE_SIZE = 3;
    private static final int MAX_DEFENSE_MECHS = 2;
    private static final double DEFENSE_MIN_VALUE_PER_RESOURCE = 0.5;
    private static final double BLOCKADED_MIN_VALUE_PER_RESOURCE = ValueScale.RESOURCE;
    private static final double DEFENSE_FOCUS_BIAS = 1.2;
    private static final List<UnitType> DEFENSE_SHIPS =
            List.of(UnitType.Destroyer, UnitType.Cruiser, UnitType.Dreadnought);
    private static final String AI_DEVELOPMENT = "aida";
    private static final int AIDA_MIN_DISCOUNT = 2;
    private static final List<UnitType> VARIETY_SHIPS =
            List.of(UnitType.Destroyer, UnitType.Cruiser, UnitType.Carrier, UnitType.Dreadnought);
    private static final List<UnitType> HEAVY_SHIPS = List.of(UnitType.Flagship, UnitType.Warsun);
    private static final String HACAN_HERO = "hacanhero";
    private static final int FREE_BUILD_RESOURCES = 1000;
    private static final double HERO_MIN_SAVING = 10;
    private static final double LATE_HERO_MIN_SAVING = 6;
    private static final int LATE_HERO_ROUND = 5;
    private static final double HERO_VALUE_PER_RESOURCE = 0.5;
    private static final int HERO_FLEET_MAX = 6;
    private static final List<UnitType> HERO_BUILD_ORDER = List.of(
            UnitType.Warsun,
            UnitType.Flagship,
            UnitType.Dreadnought,
            UnitType.Carrier,
            UnitType.Mech,
            UnitType.Cruiser,
            UnitType.Destroyer);
    private static final int WAR_MACHINE_PRODUCTION = 4;
    private static final int WAR_MACHINE_DISCOUNT = 1;

    public record BuildOrder(
            String unitId,
            String location,
            UnitType type,
            int units,
            double cost,
            double value,
            boolean scoring,
            boolean defense,
            boolean bonus) {
        public BuildOrder(
                String unitId,
                String location,
                UnitType type,
                int units,
                double cost,
                double value,
                boolean scoring,
                boolean defense) {
            this(unitId, location, type, units, cost, value, scoring, defense, false);
        }

        public String handlerId() {
            return "place_" + unitId + "_" + location;
        }

        public String singleHandlerId() {
            return "place_" + type.name().toLowerCase() + "_" + location;
        }
    }

    public record BuildPlan(List<BuildOrder> orders) {
        public double totalCost() {
            return orders.stream().mapToDouble(BuildOrder::cost).sum();
        }

        public double value() {
            return orders.stream().mapToDouble(BuildOrder::value).sum();
        }

        public boolean scoring() {
            return orders.stream().anyMatch(BuildOrder::scoring);
        }

        public boolean defense() {
            return orders.stream().anyMatch(BuildOrder::defense);
        }

        public double nonDefenseValue() {
            return orders.stream()
                    .filter(order -> !order.defense())
                    .mapToDouble(BuildOrder::value)
                    .sum();
        }

        public boolean isEmpty() {
            return orders.isEmpty();
        }

        public BuildPlan withoutBonus() {
            return new BuildPlan(orders.stream().filter(order -> !order.bonus()).toList());
        }

        public int units() {
            return orders.stream().mapToInt(BuildOrder::units).sum();
        }

        public int ships() {
            return orders.stream()
                    .filter(order -> BoardView.MOVING_SHIPS.contains(order.type()))
                    .mapToInt(BuildOrder::units)
                    .sum();
        }

        public int units(UnitType type) {
            return orders.stream()
                    .filter(order -> order.type() == type)
                    .mapToInt(BuildOrder::units)
                    .sum();
        }

        public String encode() {
            return String.join(
                    ";",
                    orders.stream()
                            .map(order -> String.join(
                                    "~",
                                    order.unitId(),
                                    order.location(),
                                    order.type().name(),
                                    String.valueOf(order.units()),
                                    String.valueOf(order.cost()),
                                    String.valueOf(order.value()),
                                    String.valueOf(order.scoring()),
                                    String.valueOf(order.defense()),
                                    String.valueOf(order.bonus())))
                            .toList());
        }

        public static Optional<BuildPlan> decode(String encoded) {
            try {
                List<BuildOrder> orders = new ArrayList<>();
                for (String item : encoded.split(";")) {
                    if (item.isBlank()) continue;
                    String[] fields = item.split("~");
                    orders.add(new BuildOrder(
                            fields[0],
                            fields[1],
                            UnitType.valueOf(fields[2]),
                            Integer.parseInt(fields[3]),
                            Double.parseDouble(fields[4]),
                            Double.parseDouble(fields[5]),
                            Boolean.parseBoolean(fields[6]),
                            fields.length > DEFENSE_FIELD && Boolean.parseBoolean(fields[DEFENSE_FIELD]),
                            fields.length > BONUS_FIELD && Boolean.parseBoolean(fields[BONUS_FIELD])));
                }
                return Optional.of(new BuildPlan(orders));
            } catch (RuntimeException e) {
                return Optional.empty();
            }
        }
    }

    public static BuildPlan plan(Game game, Player seat, Tile tile) {
        return plan(game, seat, tile, 0);
    }

    public static BuildPlan plan(Game game, Player seat, Tile tile, int extraResources) {
        DefenseOutlook defense;
        try (Thinking.Span ignored = Thinking.enter("production.defenseOutlook")) {
            defense = new DefenseOutlook(game, seat);
        }
        return plan(game, seat, tile, extraResources, defense);
    }

    public static BuildPlan plan(Game game, Player seat, Tile tile, int extraResources, DefenseOutlook defense) {
        return plan(game, seat, tile, extraResources, defense, 0);
    }

    public static BuildPlan plan(
            Game game, Player seat, Tile tile, int extraResources, DefenseOutlook defense, int overSupplyCarriers) {
        return plan(game, seat, tile, extraResources, defense, overSupplyCarriers, 0);
    }

    public static BuildPlan plan(
            Game game,
            Player seat,
            Tile tile,
            int extraResources,
            DefenseOutlook defense,
            int overSupplyCarriers,
            int extraProduction) {
        try (Thinking.Span ignored = Thinking.enter("production.plan")) {
            List<ProductionTrigger> triggers = ProductionTrigger.held(game, seat);
            Planning planning =
                    new Planning(game, seat, tile, extraResources, defense, overSupplyCarriers, extraProduction);
            BuildPlan best = ProductionTrigger.credited(planning.build(null, false), triggers);
            for (ProductionTrigger trigger : triggers) {
                Optional<BuildPlan> aimed = planning.aimedAt(trigger, triggers);
                if (aimed.isPresent() && aimed.get().value() > best.value()) best = aimed.get();
            }
            return best;
        }
    }

    private record Planning(
            Game game,
            Player seat,
            Tile tile,
            int extraResources,
            DefenseOutlook defense,
            int overSupplyCarriers,
            int extraProduction) {

        BuildPlan build(@Nullable ProductionTrigger trigger, boolean seedFirst) {
            return buildPlan(
                    game, seat, tile, extraResources, defense, overSupplyCarriers, extraProduction, trigger, seedFirst);
        }

        Optional<BuildPlan> aimedAt(ProductionTrigger trigger, List<ProductionTrigger> triggers) {
            BuildPlan toppedUp = ProductionTrigger.credited(build(trigger, false), triggers);
            if (trigger.met(toppedUp)) return Optional.of(toppedUp);
            BuildPlan seeded = ProductionTrigger.credited(build(trigger, true), triggers);
            return trigger.met(seeded) ? Optional.of(seeded) : Optional.empty();
        }
    }

    public static Optional<BuildPlan> warMachinePlan(
            Game game, Player seat, Tile tile, BuildPlan base, DefenseOutlook defense) {
        int production = Helper.getProductionValue(seat, game, tile, false);
        if (production <= 0) return Optional.empty();
        BuildPlan boosted = plan(game, seat, tile, WAR_MACHINE_DISCOUNT, defense, 0, WAR_MACHINE_PRODUCTION);
        boolean usesExtraProduction = boosted.withoutBonus().units() > production;
        return usesExtraProduction && boosted.value() > base.value() ? Optional.of(boosted) : Optional.empty();
    }

    private static BuildPlan buildPlan(
            Game game,
            Player seat,
            Tile tile,
            int extraResources,
            DefenseOutlook defense,
            int overSupplyCarriers,
            int extraProduction,
            @Nullable ProductionTrigger trigger,
            boolean seedFirst) {
        if (BoardView.hasEnemyShips(game, seat, tile)) {
            return blockadedPlan(game, seat, tile, extraResources, defense, extraProduction);
        }
        int fleetRoomBonus = trigger == null ? 0 : trigger.fleetRoomGained();
        Budget budget;
        try (Thinking.Span ignored = Thinking.enter("production.budget")) {
            budget = new Budget(
                    Helper.getProductionValue(seat, game, tile, false) + extraProduction,
                    spendableResources(game, seat)
                            + extraResources
                            + (seat.hasTech("st") ? 1 : 0)
                            + aidaDiscount(seat)
                            + WinnuProduction.plannedDiscount(seat),
                    FleetLimit.ships(seat) - BoardView.nonFighterShips(BoardView.space(tile), seat) + fleetRoomBonus,
                    seat.hasUnlockedBreakthrough(BELLUM_GLORIOSUM));
        }
        budget.overSupply = Math.max(0, overSupplyCarriers);
        Builder builder = new Builder(game, seat, tile, budget, defense);
        if (seedFirst && trigger != null) phase("production.triggerSeed", () -> seedTrigger(builder, trigger));
        phase("production.scoringUnits", () -> planScoringUnits(builder));
        phase("production.defensiveUnits", () -> planDefensiveUnits(builder));
        phase("production.coreShips", () -> planCoreShips(builder));
        phase("production.shipVariety", () -> planShipVariety(builder));
        phase("production.fractureFleet", () -> planFractureFleet(builder));
        phase("production.surplusShips", () -> planSurplusShips(builder));
        phase("production.coreGround", () -> planCoreGround(builder));
        phase("production.fractureFighters", () -> planFractureFighters(builder));
        if (trigger != null) phase("production.triggerTopUp", () -> topUpTrigger(builder, trigger));
        phase("production.fill", () -> fillProduction(builder));
        return new BuildPlan(builder.orders);
    }

    private static BuildPlan blockadedPlan(
            Game game, Player seat, Tile tile, int extraResources, DefenseOutlook defense, int extraProduction) {
        if (!AiExperiments.enabled(seat, AiExperiments.Experiment.BLOCKADE_GROUND)) return new BuildPlan(List.of());
        Budget budget = new Budget(
                Helper.getProductionValue(seat, game, tile, false) + extraProduction,
                spendableResources(game, seat)
                        + extraResources
                        + (seat.hasTech("st") ? 1 : 0)
                        + aidaDiscount(seat)
                        + WinnuProduction.plannedDiscount(seat),
                0);
        Builder builder = new Builder(game, seat, tile, budget, null, defense, true);
        phase("production.blockadedGround", () -> planDefensiveUnits(builder));
        return new BuildPlan(builder.orders);
    }

    private static void phase(String span, Runnable step) {
        try (Thinking.Span ignored = Thinking.enter(span)) {
            step.run();
        }
    }

    public static BuildPlan bellumGloriosum(
            Game game, Player seat, Tile tile, int limit, @Nullable String groundPlanet, DefenseOutlook defense) {
        if (BoardView.hasEnemyShips(game, seat, tile)) return new BuildPlan(List.of());
        Budget budget = Budget.bonusOnly(
                limit,
                spendableResources(game, seat)
                        + (seat.hasTech("st") ? 1 : 0)
                        + aidaDiscount(seat)
                        + WinnuProduction.plannedDiscount(seat));
        Builder builder = new Builder(game, seat, tile, budget, groundPlanet, defense);
        planDefensiveUnits(builder);
        int spare = TacticalPlanner.movableGroundForces(game, seat, tile, defense);
        builder.infantry(builder.wantedSpareInfantry() - spare, NEEDED_INFANTRY_VALUE);
        builder.fighters(builder.fillerValue(UnitType.Fighter));
        if (builder.capacityUse) builder.infantry(builder.budget.slots(), builder.fillerValue(UnitType.Infantry));
        return new BuildPlan(builder.orders);
    }

    private static double sustainingCarrierBonus(Player seat) {
        boolean sustains = BoardView.model(seat, UnitType.Carrier)
                .map(UnitModel::getSustainDamage)
                .orElse(false);
        return sustains ? SUSTAINING_CARRIER_BONUS : 0;
    }

    public static boolean holdsHero(Player seat) {
        return seat.hasLeaderUnlocked(HACAN_HERO);
    }

    public static Optional<BuildPlan> freeBuild(Game game, Player seat, Tile tile, DefenseOutlook defense) {
        return freeBuild(game, seat, tile, defense, 0);
    }

    public static Optional<BuildPlan> freeBuild(
            Game game, Player seat, Tile tile, DefenseOutlook defense, int shipsMovedOut) {
        if (!holdsHero(seat) || BoardView.hasEnemyShips(game, seat, tile)) return Optional.empty();
        BuildPlan free = heroPlan(game, seat, tile, defense, shipsMovedOut);
        int capacity = Helper.getProductionValue(seat, game, tile, false);
        if (free.totalCost() < heroMinSaving(game) || free.units() < capacity) return Optional.empty();
        return Optional.of(free);
    }

    public static double heroGainFromRoom(
            Game game, Player seat, Tile tile, DefenseOutlook defense, int shipsMovedOut, double baseline) {
        if (shipsMovedOut <= 0) return 0;
        Optional<BuildPlan> cleared = freeBuild(game, seat, tile, defense, shipsMovedOut);
        if (cleared.isEmpty()) return 0;
        Optional<BuildPlan> now = freeBuild(game, seat, tile, defense);
        double current = now.map(BuildPlan::value).orElse(baseline);
        return Math.max(0, cleared.get().value() - current);
    }

    public static int heroFleetTarget(Game game, Player seat) {
        Tile home = seat.getHomeSystemTile();
        if (!holdsHero(seat) || home == null) return 0;
        int slots = Math.min(HERO_FLEET_MAX, Helper.getProductionValue(seat, game, home, false));
        int gained = ProductionTrigger.held(game, seat).stream()
                .mapToInt(ProductionTrigger::fleetRoomGained)
                .sum();
        return Math.max(0, slots - gained);
    }

    private static double heroMinSaving(Game game) {
        return game.getRound() >= LATE_HERO_ROUND ? LATE_HERO_MIN_SAVING : HERO_MIN_SAVING;
    }

    private static BuildPlan heroPlan(Game game, Player seat, Tile tile, DefenseOutlook defense, int shipsMovedOut) {
        BuildPlan plain = heroPlanWithRoom(game, seat, tile, defense, shipsMovedOut);
        BuildPlan best = plain;
        for (ProductionTrigger trigger : ProductionTrigger.held(game, seat)) {
            BuildPlan fed = heroPlanWithRoom(game, seat, tile, defense, shipsMovedOut + trigger.fleetRoomGained());
            if (trigger.met(fed) && fed.totalCost() > best.totalCost()) best = fed;
        }
        return best;
    }

    private static BuildPlan heroPlanWithRoom(
            Game game, Player seat, Tile tile, DefenseOutlook defense, int extraFleetRoom) {
        int fleetRoom =
                FleetLimit.ships(seat) - BoardView.nonFighterShips(BoardView.space(tile), seat) + extraFleetRoom;
        Budget budget = new Budget(Helper.getProductionValue(seat, game, tile, false), FREE_BUILD_RESOURCES, fleetRoom);
        Builder builder = new Builder(game, seat, tile, budget, defense);
        heroBuildOrder(builder).forEach(type -> planHeroUnits(builder, type));
        fillProduction(builder);
        return new BuildPlan(builder.orders);
    }

    private static List<UnitType> heroBuildOrder(Builder builder) {
        return HERO_BUILD_ORDER.stream()
                .sorted(Comparator.comparingDouble((UnitType type) -> builder.cost(type))
                        .reversed())
                .toList();
    }

    private static void planHeroUnits(Builder builder, UnitType type) {
        double value = HERO_VALUE_PER_RESOURCE * builder.cost(type);
        if (type == UnitType.Mech) {
            builder.groundUpTo(type, Integer.MAX_VALUE, value);
        } else {
            builder.shipsUpTo(type, Integer.MAX_VALUE, value, false);
        }
    }

    private static void seedTrigger(Builder builder, ProductionTrigger trigger) {
        addTriggerShips(builder, trigger, trigger.needed());
    }

    private static void topUpTrigger(Builder builder, ProductionTrigger trigger) {
        addTriggerShips(builder, trigger, trigger.missing(new BuildPlan(builder.orders)));
    }

    private static void addTriggerShips(Builder builder, ProductionTrigger trigger, int count) {
        if (count <= 0) return;
        Optional<UnitType> cheapest = trigger.counted().stream()
                .filter(type -> builder.seat.getUnitByType(type) != null)
                .min(Comparator.comparingDouble(builder::cost));
        if (cheapest.isEmpty()) return;
        UnitType type = cheapest.get();
        if (!builder.budget.allowsShips(count, builder.cost(type) * count)) return;
        for (int added = 0; added < count; added++) {
            if (!builder.ship(type, builder.fillerValue(type), false)) return;
        }
    }

    public static int aidaDiscount(Player seat) {
        if (!seat.hasTechReady(AI_DEVELOPMENT)) return 0;
        int upgrades = ButtonHelper.getNumberOfUnitUpgrades(seat);
        boolean worthTheExhaust = upgrades >= AIDA_MIN_DISCOUNT || StrategyCardRules.cannotResearch(seat);
        return worthTheExhaust ? upgrades : 0;
    }

    public static BuildPlan planIntegrated(Game game, Player seat, Tile tile, String planet) {
        int spendable = spendableResources(game, seat);
        int resources = Math.min(spendable, BoardView.planetResources(game, planet));
        if (resources <= 0) return new BuildPlan(List.of());
        int fleetRoom = FleetLimit.ships(seat) - BoardView.nonFighterShips(BoardView.space(tile), seat);
        Builder builder = new Builder(
                game, seat, tile, new Budget(resources * INFANTRY_PER_RESOURCE, resources, fleetRoom), planet);
        planScoringUnits(builder);
        if (builder.campaign().holdsMechanize()) {
            while (builder.count(UnitType.Mech) < builder.campaign().mechsWanted(WANTED_MECHS)) {
                if (!builder.ground(UnitType.Mech, 1, builder.scoringValue(UnitType.Mech))) break;
            }
        }
        if (Threats.anyEnemyCanReach(game, seat, tile) || spendable - otherUses(game, seat) >= resources) {
            builder.fighters(builder.fillerValue(UnitType.Fighter));
            builder.infantry(builder.budget.units, builder.fillerValue(UnitType.Infantry));
        }
        return new BuildPlan(builder.orders);
    }

    public static List<BuildOrder> oneShipOptions(Game game, Player seat, Tile tile, int resources) {
        if (resources <= 0 || BoardView.hasEnemyShips(game, seat, tile)) return List.of();
        Builder planned = oneShipBuilder(game, seat, tile, resources);
        planScoringUnits(planned);
        planned.expansionCarriers();
        planned.cargoCarriers();
        planSurplusShips(planned);
        Builder cheapest = oneShipBuilder(game, seat, tile, resources);
        cheapest.ship(UnitType.Destroyer, cheapest.fillerValue(UnitType.Destroyer), false);
        List<BuildOrder> options = new ArrayList<>(planned.orders);
        planned.displaced.stream()
                .filter(order -> options.stream().noneMatch(other -> other.type() == order.type()))
                .forEach(options::add);
        cheapest.orders.stream()
                .filter(order -> options.stream().noneMatch(other -> other.type() == order.type()))
                .forEach(options::add);
        return options;
    }

    private static Builder oneShipBuilder(Game game, Player seat, Tile tile, int resources) {
        int fleetRoom = FleetLimit.ships(seat) - BoardView.nonFighterShips(BoardView.space(tile), seat);
        return new Builder(game, seat, tile, new Budget(1, resources, fleetRoom));
    }

    private static int otherUses(Game game, Player seat) {
        return ButtonHelper.checkHighestProductionSystem(seat, game) + RESEARCH_SAVINGS;
    }

    public static SpendCost reserve(Game game, Player seat) {
        SpendCost scoring = ScoringReserve.of(game, seat);
        SpendCost kept = scoring.plus(TokenPurchase.custodiansToKeep(game, seat, scoring));
        SpendCost withDrive =
                kept.plus(OpeningHold.gravityDriveReserve(game, seat)).plus(TechnologyFollowReserve.of(game, seat));
        return Wallet.of(game, seat).canPay(withDrive) ? withDrive : kept;
    }

    public static int spendableResources(Game game, Player seat) {
        int available = BoardView.availableResources(game, seat);
        SpendCost reserve = reserve(game, seat);
        if (reserve.isNone()) return available;
        Wallet wallet = Wallet.of(game, seat);
        for (int spend = available; spend > 0; spend--) {
            if (ScoringReserve.planAfterReserve(wallet, reserve, SpendCost.resources(spend))
                    .isPresent()) return spend;
        }
        return 0;
    }

    private static void planScoringUnits(Builder builder) {
        Player seat = builder.seat;
        if (builder.campaign().haulerWanted(builder.tile)) {
            builder.ship(UnitType.Carrier, builder.scoringValue(UnitType.Carrier) + enablerValue(builder), true);
        }
        for (UnitType type : heavyShipsWanted(builder)) {
            double enabler = type == UnitType.Flagship && wantsFlagshipForSecret(builder) ? enablerValue(builder) : 0;
            if (builder.ship(type, builder.scoringValue(type) + enabler, true)) break;
        }
        int fleetShips = fleetShipsWanted(builder.game, seat, builder.tile, builder.budget.units);
        builder.fleetShipsUpTo(builder.count(UnitType.Destroyer) + fleetShips);
        if (ImaginedTurn.unscoredSecrets(seat).containsKey(MIGHTY_FLEET)) {
            builder.shipsUpTo(
                    UnitType.Dreadnought, MIGHTY_FLEET_DREADNOUGHTS, builder.scoringValue(UnitType.Dreadnought), true);
        }
        if (ImaginedTurn.unscoredSecrets(seat).containsKey(MAKE_AN_EXAMPLE)) {
            builder.enablingShips(model -> model.getBombardDieCount(seat) > 0);
        }
        if (PrecisionRules.held(seat)) builder.barrageShips();
        if (builder.campaign().holdsFringe()) planFringeInfantry(builder);
        planTraitRaidInfantry(builder);
        if (fleetShips > 0) return;
        for (PresenceReach.Opening opening : builder.presence().openings()) builder.presenceShip(opening);
    }

    private static void planTraitRaidInfantry(Builder builder) {
        int spare = TacticalPlanner.movableGroundForces(builder.game, builder.seat, builder.tile, builder.defense);
        int wanted = TraitRaid.infantryToBuild(builder.game, builder.seat, builder.tile, spare, builder.defense);
        builder.infantry(wanted, builder.scoringValue(UnitType.Infantry));
    }

    private static void planFringeInfantry(Builder builder) {
        int spare = TacticalPlanner.movableGroundForces(builder.game, builder.seat, builder.tile, builder.defense);
        builder.infantry(
                builder.campaign().infantryToBuild(builder.tile, spare), builder.scoringValue(UnitType.Infantry));
    }

    private record DefenseBundle(UnitType type, int count) {
        boolean ground() {
            return BoardView.GROUND_FORCES.contains(type);
        }
    }

    private static void planDefensiveUnits(Builder builder) {
        DefenseOutlook defense = builder.defense;
        Tile tile = builder.tile;
        if (!defense.isGuarded(tile)) return;
        for (int added = 0; added < MAX_DEFENSE_BUNDLES; added++) {
            Defenders planned = builder.plannedDefenders();
            double now = defense.cost(tile, planned);
            if (now <= 0) return;
            DefenseBundle best = null;
            double bestGain = 0;
            double bestPerResource = 0;
            double bestPaidPerResource = 0;
            for (DefenseBundle bundle : builder.defenseBundles()) {
                double gain = now - defense.cost(tile, builder.grown(planned, bundle));
                double bundleCost = Math.max(CHEAPEST_UNIT_COST, builder.cost(bundle.type()) * bundle.count());
                double perResource = gain / bundleCost * builder.defenseBias(bundle);
                if (perResource > bestPerResource) {
                    best = bundle;
                    bestGain = gain;
                    bestPerResource = perResource;
                    bestPaidPerResource = gain / bundleCost;
                }
            }
            if (best == null || !builder.defensePaysFor(bestPerResource, bestPaidPerResource)) return;
            builder.addDefense(best, bestGain);
        }
    }

    public static OptionalDouble cheapestShipToScrap(Player seat, Tile tile) {
        double carrier =
                BoardView.model(seat, UnitType.Carrier).map(UnitModel::getCost).orElse(Float.MAX_VALUE);
        return BoardView.ships(BoardView.space(tile), seat).keySet().stream()
                .filter(type -> type != UnitType.Fighter)
                .map(type -> BoardView.model(seat, type))
                .flatMap(Optional::stream)
                .mapToDouble(UnitModel::getCost)
                .filter(cost -> cost < carrier)
                .min();
    }

    private static void planCoreShips(Builder builder) {
        builder.expansionCarriers();
        builder.overSuppliedCarriers();
        builder.cargoCarriers();
        int spare = TacticalPlanner.movableGroundForces(builder.game, builder.seat, builder.tile, builder.defense);
        builder.infantry(builder.minSpareInfantry() - spare, NEEDED_INFANTRY_VALUE);
        int wantedMechs = builder.campaign().mechsWanted(WANTED_MECHS);
        if (firesFromAdjacentSystems(builder.seat) && frontlineInterest(builder) > 0) wantedMechs++;
        while (builder.count(UnitType.Mech) < wantedMechs && builder.leavesRoomToFill(builder.cost(UnitType.Mech))) {
            if (!builder.ground(UnitType.Mech, 1, builder.fillerValue(UnitType.Mech))) return;
        }
    }

    private static void planShipVariety(Builder builder) {
        if (!GravleashPlan.hasBreakthrough(builder.seat)) return;
        for (UnitType type : VARIETY_SHIPS) {
            if (builder.countHere(type) > 0 || !builder.leavesRoomToFill(builder.cost(type))) continue;
            double value = builder.fillerValue(type) + GravleashPlan.SHIP_TYPE_VALUE;
            builder.evictableShip(type, () -> value);
        }
    }

    private static void planCoreGround(Builder builder) {
        int spare = TacticalPlanner.movableGroundForces(builder.game, builder.seat, builder.tile, builder.defense);
        int wanted = Math.min(WANTED_SPARE_INFANTRY, builder.wantedSpareInfantry());
        builder.infantry(wanted - spare - builder.planned(UnitType.Infantry), NEEDED_INFANTRY_VALUE);
    }

    private static void fillCarriedInfantry(Builder builder) {
        if (!builder.capacityUse) return;
        int spare = TacticalPlanner.movableGroundForces(builder.game, builder.seat, builder.tile, builder.defense);
        builder.infantry(
                builder.wantedSpareInfantry() - spare - builder.planned(UnitType.Infantry),
                builder.fillerValue(UnitType.Infantry));
    }

    private static boolean firesFromAdjacentSystems(Player seat) {
        UnitModel mech = seat.getUnitByType(UnitType.Mech);
        return mech != null && mech.getSpaceCannonDieCount(seat) > 0 && mech.getDeepSpaceCannon(seat);
    }

    private static void planFractureFleet(Builder builder) {
        if (!FractureCampaign.isDock(builder.game, builder.seat, builder.tile)) return;
        fractureShipsUpTo(
                builder, UnitType.Carrier, FractureCampaign.carriers(builder.game, builder.seat), builder::lockedShip);
        fractureShipsUpTo(
                builder,
                UnitType.Dreadnought,
                FractureCampaign.dreadnoughts(builder.game, builder.seat),
                builder::evictableShip);
        int spare = TacticalPlanner.movableGroundForces(builder.game, builder.seat, builder.tile, builder.defense)
                + builder.planned(UnitType.Infantry);
        builder.infantry(
                FractureCampaign.infantry(builder.game, builder.seat) - spare,
                fractureValuePerResource(builder) * builder.cost(UnitType.Infantry));
        fractureJumpShips(builder);
    }

    private static void fractureJumpShips(Builder builder) {
        Player seat = builder.seat;
        if (!TacticalPlanner.reachFleet(seat) || jumpsToStyx(seat, UnitType.Dreadnought)) return;
        Optional<UnitType> jumper = JUMP_SHIP_CHOICES.stream()
                .filter(type -> jumpsToStyx(seat, type))
                .findFirst();
        if (jumper.isEmpty()) return;
        UnitType type = jumper.get();
        double value = fractureValuePerResource(builder) * builder.cost(type);
        while (styxJumpers(builder) < STYX_JUMP_SHIPS) {
            if (!builder.affords(type) || !builder.evictableShip(type, () -> value)) return;
        }
    }

    private static int styxJumpers(Builder builder) {
        Player seat = builder.seat;
        UnitHolder space = BoardView.space(builder.tile);
        int jumpers = 0;
        int others = 0;
        for (UnitType type : BoardView.MOVING_SHIPS) {
            if (type == UnitType.Fighter) continue;
            int count = BoardView.count(space, seat, type) + builder.planned(type);
            if (jumpsToStyx(seat, type)) {
                jumpers += count;
            } else {
                others += count;
            }
        }
        boolean boostsOne = seat.hasTech(GRAVITY_DRIVE) && others > 0;
        return jumpers + (boostsOne ? 1 : 0);
    }

    private static boolean jumpsToStyx(Player seat, UnitType type) {
        return BoardView.model(seat, type)
                .map(model -> model.getMoveValue() >= STYX_JUMP_SYSTEMS)
                .orElse(false);
    }

    private static void planFractureFighters(Builder builder) {
        if (!FractureCampaign.isDock(builder.game, builder.seat, builder.tile)) return;
        builder.fighters(fractureValuePerResource(builder) * builder.cost(UnitType.Fighter));
    }

    private static double fractureValuePerResource(Builder builder) {
        return GameHorizon.applyFutureBonus(
                builder.game,
                builder.seat,
                () -> FRACTURE_FLEET_VALUE_PER_RESOURCE * FractureCampaign.routeShare(builder.game, builder.seat));
    }

    private static void fractureShipsUpTo(
            Builder builder, UnitType type, int wanted, BiPredicate<UnitType, DoubleSupplier> add) {
        double value = fractureValuePerResource(builder) * builder.cost(type);
        while (BoardView.count(BoardView.space(builder.tile), builder.seat, type) + builder.planned(type) < wanted) {
            if (!add.test(type, () -> value)) return;
        }
    }

    private static void planSurplusShips(Builder builder) {
        Player seat = builder.seat;
        double fracture = fractureInterest(builder);
        double frontline = frontline(builder, fracture);
        int dreadnoughts = fracture > 0 ? FRACTURE_DREADNOUGHTS : WANTED_DREADNOUGHTS;
        builder.surplusShipsUpTo(UnitType.Flagship, 1, frontline, FlagshipRating.spareResourcesNeeded(seat));
        builder.surplusShipsUpTo(UnitType.Warsun, 1, frontline);
        builder.surplusShipsUpTo(UnitType.Dreadnought, dreadnoughts, frontline);
        for (UnitType light : List.of(UnitType.Cruiser, UnitType.Destroyer)) {
            if (isUpgraded(seat, light)) builder.surplusShipsUpTo(light, WANTED_UPGRADED_LIGHT_SHIPS, frontline);
        }
        if (!isUpgraded(seat, UnitType.Cruiser)) {
            builder.surplusShipsUpTo(UnitType.Cruiser, WANTED_CRUISERS, UNUPGRADED_LIGHT_SHIP_SHARE * frontline);
        }
    }

    private static double frontline(Builder builder) {
        return frontline(builder, fractureInterest(builder));
    }

    private static double frontline(Builder builder, double fracture) {
        return 1 + FRONTLINE_BONUS * Math.max(frontlineInterest(builder), fracture);
    }

    private static double fractureInterest(Builder builder) {
        return GameHorizon.applyFutureBonus(builder.game, builder.seat, () -> nearIngressInterest(builder));
    }

    private static double nearIngressInterest(Builder builder) {
        Game game = builder.game;
        double interest = FracturePrize.interest(game, builder.seat);
        if (interest == 0) return 0;
        boolean nearAnIngress =
                MovementGraph.distances(game, builder.seat, builder.tile.getPosition(), FRACTURE_RANGE)
                        .keySet()
                        .stream()
                        .map(game::getTileByPosition)
                        .anyMatch(tile -> tile != null && FracturePrize.hasIngress(tile));
        return nearAnIngress ? interest : 0;
    }

    private static double frontlineInterest(Builder builder) {
        Game game = builder.game;
        Standings standings = builder.defense.standings();
        double interest = 0;
        for (String position : MovementGraph.distances(game, builder.seat, builder.tile.getPosition(), FRONTLINE_RANGE)
                .keySet()) {
            Tile tile = game.getTileByPosition(position);
            if (tile == null) continue;
            for (Player rival : game.getRealPlayers()) {
                if (rival == builder.seat || !hasPresence(rival, tile)) continue;
                boolean decisive = tile == rival.getHomeSystemTile() || holdsMecatol(game, tile);
                double weight = standings.hurtWeight(rival) / MAX_HURT_WEIGHT * (decisive ? 1 : OUTLYING_SHARE)
                        + standings.winThreat(rival);
                interest = Math.max(interest, Math.clamp(weight, 0.0, 1.0));
            }
        }
        return interest;
    }

    private static boolean hasPresence(Player rival, Tile tile) {
        return tile.containsPlayersUnits(rival)
                || tile.getPlanetUnitHolders().stream()
                        .anyMatch(planet -> rival.getPlanets().contains(planet.getName()));
    }

    private static boolean holdsMecatol(Game game, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> game.mecatols().contains(planet.getName()));
    }

    private static void fillProduction(Builder builder) {
        if (builder.game.getRound() <= OPENING_ROUND) {
            builder.infantry(builder.budget.slots(), builder.fillerValue(UnitType.Infantry));
            builder.fighters(builder.fillerValue(UnitType.Fighter));
            return;
        }
        fillCarriedInfantry(builder);
        builder.fighters(builder.fillerValue(UnitType.Fighter));
        builder.infantry(builder.budget.slots(), builder.fillerValue(UnitType.Infantry));
    }

    private static boolean isUpgraded(Player seat, UnitType type) {
        return BoardView.model(seat, type).map(UnitModel::getIsUpgrade).orElse(false);
    }

    public static double fillerValuePerResource(Game game) {
        return FILLER_VALUE_PER_RESOURCE - EARLY_FILLER_DISCOUNT * TacticalPlanner.earlyGameWeight(game);
    }

    private static double enablerValue(Builder builder) {
        return GameHorizon.lastRoundScoring(builder.game, builder.seat) ? 0 : ENABLER_VALUE;
    }

    private static List<UnitType> heavyShipsWanted(Builder builder) {
        Game game = builder.game;
        Player seat = builder.seat;
        if (wantsFlagshipForSecret(builder)) return List.of(UnitType.Flagship);
        if (builder.onBoard(UnitType.Flagship) + builder.onBoard(UnitType.Warsun) > 0) return List.of();
        List<UnitType> byCost = HEAVY_SHIPS.stream()
                .filter(type -> seat.getUnitByType(type) != null)
                .sorted(Comparator.comparingDouble(builder::cost))
                .toList();
        if (wantsUnscored(game, seat, MARVEL_OBJECTIVE)) return byCost;
        if (!wantsUnscored(game, seat, SUPREMACY)) return List.of();
        return byCost.stream()
                .filter(type -> reachesSupremacy(game, seat, builder.tile, type))
                .toList();
    }

    private static boolean wantsFlagshipForSecret(Builder builder) {
        return ImaginedTurn.unscoredSecrets(builder.seat).containsKey(UNVEIL_FLAGSHIP)
                && builder.onBoard(UnitType.Flagship) == 0;
    }

    private static int fleetShipsWanted(Game game, Player seat, Tile tile, int production) {
        int largest = Footprint.of(game, seat).largestFleet();
        int wanted = 0;
        if (wantsUnscored(game, seat, COMMAND_AN_ARMADA) && largest < ARMADA_SHIPS) wanted = ARMADA_SHIPS;
        if (wantsUnscored(game, seat, RAISE_A_FLEET) && largest < RAISE_A_FLEET_SHIPS) wanted = RAISE_A_FLEET_SHIPS;
        wanted = Math.min(wanted, FleetLimit.ships(seat));
        if (wanted < RAISE_A_FLEET_SHIPS || wanted <= largest) return 0;
        int here = BoardView.nonFighterShips(BoardView.space(tile), seat);
        int missing = wanted - here;
        if (here < largest && missing > production) return 0;
        return Math.max(0, missing);
    }

    private static boolean wantsUnscored(Game game, Player seat, String objective) {
        return game.getRevealedPublicObjectives().containsKey(objective)
                && !ObjectivePolicy.hasScored(game, seat, objective);
    }

    private static boolean reachesSupremacy(Game game, Player seat, Tile dock, UnitType type) {
        for (String position : builtShipReach(game, seat, type, dock, 1).keySet()) {
            Tile tile = game.getTileByPosition(position);
            if (tile != null
                    && (tile.isMecatol(game) || (tile.isHomeSystem(game) && tile != seat.getHomeSystemTile()))) {
                return true;
            }
        }
        return false;
    }

    static Map<String, Integer> builtShipReach(Game game, Player seat, UnitType type, Tile dock, int rounds) {
        int ceiling = MoveBudget.laterRoundCeiling(game, seat, type, dock, rounds);
        if (ceiling == 0) return Map.of();
        Map<String, Integer> within = new LinkedHashMap<>();
        MovementGraph.distances(game, seat, dock.getPosition(), ceiling).forEach((position, distance) -> {
            Tile target = game.getTileByPosition(position);
            if (distance <= MoveBudget.laterRoundBudget(game, seat, type, dock, target, rounds)) {
                within.put(position, distance);
            }
        });
        return within;
    }

    private record Claim(
            DoubleSupplier value,
            boolean scoring,
            boolean forDefense,
            boolean evictable,
            @Nullable ToDoubleFunction<UnitType> role,
            double fillReserve) {
        private static final double NO_FILL_CHECK = -1;

        boolean checksFill() {
            return fillReserve >= 0;
        }
    }

    private static final class Budget {
        private int units;
        private double resources;
        private int fleetRoom;
        private int overSupply;
        private int bonus;
        private final boolean bonusEnabled;

        Budget(int units, double resources, int fleetRoom) {
            this(units, resources, fleetRoom, false);
        }

        Budget(int units, double resources, int fleetRoom, boolean bonusEnabled) {
            this.units = units;
            this.resources = resources;
            this.fleetRoom = fleetRoom;
            this.bonusEnabled = bonusEnabled;
        }

        static Budget bonusOnly(int limit, double resources) {
            Budget budget = new Budget(0, resources, 0, true);
            budget.bonus = limit;
            return budget;
        }

        int slots() {
            return units + bonus;
        }

        void gainBonus(int capacity) {
            if (bonusEnabled) bonus += capacity;
        }

        boolean allowsGroundOrFighters(int unitCount, double cost) {
            return (units >= unitCount || bonus >= unitCount) && resources >= cost;
        }

        boolean spendGroundOrFighters(int unitCount, double cost) {
            resources -= cost;
            if (bonus >= unitCount) {
                bonus -= unitCount;
                return true;
            }
            units -= unitCount;
            return false;
        }

        boolean allows(int unitCount, double cost, boolean usesFleet) {
            return units >= unitCount && resources >= cost && (!usesFleet || fleetRoom > 0);
        }

        boolean allowsShips(int unitCount, double cost) {
            return units >= unitCount && resources >= cost && fleetRoom >= unitCount;
        }

        void spend(int unitCount, double cost, boolean usesFleet) {
            units -= unitCount;
            resources -= cost;
            if (usesFleet) fleetRoom--;
        }
    }

    private static final class Builder {
        private final Game game;
        private final Player seat;
        private final Tile tile;
        private final Budget budget;
        private final List<BuildOrder> orders = new ArrayList<>();
        private final String groundPlanet;
        private final DefenseOutlook defense;
        private final boolean groundOnly;
        private final boolean capacityUse;
        private final Set<BuildOrder> evictable = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Map<BuildOrder, ToDoubleFunction<UnitType>> roles = new IdentityHashMap<>();
        private final List<BuildOrder> displaced = new ArrayList<>();
        private Integer spareGroundForces;
        private Integer groundToPickUp;
        private Integer claimableSystems;
        private Integer nearbyNetRoom;
        private Integer fractureInfantry;

        Builder(Game game, Player seat, Tile tile, Budget budget) {
            this(game, seat, tile, budget, null, new DefenseOutlook(game, seat));
        }

        Builder(Game game, Player seat, Tile tile, Budget budget, DefenseOutlook defense) {
            this(game, seat, tile, budget, null, defense);
        }

        Builder(Game game, Player seat, Tile tile, Budget budget, @Nullable String groundPlanet) {
            this(game, seat, tile, budget, groundPlanet, new DefenseOutlook(game, seat));
        }

        Builder(
                Game game,
                Player seat,
                Tile tile,
                Budget budget,
                @Nullable String groundPlanet,
                DefenseOutlook defense) {
            this(game, seat, tile, budget, groundPlanet, defense, false);
        }

        Builder(
                Game game,
                Player seat,
                Tile tile,
                Budget budget,
                @Nullable String groundPlanet,
                DefenseOutlook defense,
                boolean groundOnly) {
            this.game = game;
            this.seat = seat;
            this.tile = tile;
            this.budget = budget;
            this.groundPlanet = groundPlanet;
            this.defense = defense;
            this.groundOnly = groundOnly;
            this.capacityUse = AiExperiments.enabled(seat, AiExperiments.Experiment.CAPACITY_PRODUCTION);
        }

        GroundCampaign campaign() {
            return defense.campaign();
        }

        PresenceReach presence() {
            return defense.presenceReach(game, seat, tile);
        }

        boolean ship(UnitType type, double value, boolean scoring) {
            return ship(type, value, scoring, false);
        }

        boolean ship(UnitType type, double value, boolean scoring, boolean forDefense) {
            return ship(type, new Claim(() -> value, scoring, forDefense, false, null, Claim.NO_FILL_CHECK));
        }

        boolean evictableShip(UnitType type, DoubleSupplier value) {
            return ship(type, new Claim(value, false, false, true, null, Claim.NO_FILL_CHECK));
        }

        boolean rankedShip(UnitType type, DoubleSupplier value, double fillReserve) {
            return ship(type, new Claim(value, false, false, true, null, Math.max(0, fillReserve)));
        }

        boolean affords(UnitType type) {
            return budget.allows(1, cost(type), true);
        }

        boolean lockedShip(UnitType type, DoubleSupplier value) {
            return ship(type, new Claim(value, false, false, false, null, Claim.NO_FILL_CHECK));
        }

        boolean roleShip(UnitType type, DoubleSupplier value, ToDoubleFunction<UnitType> role) {
            return ship(type, new Claim(value, true, false, true, role, Claim.NO_FILL_CHECK));
        }

        private boolean ship(UnitType type, Claim claim) {
            UnitModel model = seat.getUnitByType(type);
            if (groundOnly || model == null || !underCap(model.getAsyncId(), planned(type) + 1)) return false;
            double cost = cost(type);
            if (fits(cost, claim)) {
                BuildOrder order = shipOrder(type, cost, claim.value().getAsDouble(), claim.scoring(), claim);
                placeShip(orders.size(), order, model, claim.evictable(), claim.role());
                return true;
            }
            boolean onlyCashShort = budget.units > 0 && budget.fleetRoom > 0;
            if (onlyCashShort && !claim.checksFill()) return false;
            return swapIn(type, model, claim);
        }

        private boolean fits(double cost, Claim claim) {
            return budget.allows(1, cost, true)
                    && (!claim.checksFill() || leavesRoomToFill(cost + claim.fillReserve()));
        }

        private BuildOrder shipOrder(UnitType type, double cost, double value, boolean scoring, Claim claim) {
            return new BuildOrder(
                    type.name().toLowerCase(), tile.getPosition(), type, 1, cost, value, scoring, claim.forDefense());
        }

        private void placeShip(
                int index,
                BuildOrder order,
                UnitModel model,
                boolean canBeEvicted,
                @Nullable ToDoubleFunction<UnitType> role) {
            budget.spend(1, order.cost(), true);
            budget.gainBonus(model.getCapacityValue());
            orders.add(index, order);
            if (canBeEvicted) evictable.add(order);
            if (role != null) roles.put(order, role);
        }

        private record Swap(
                BuildOrder victim,
                BuildOrder order,
                @Nullable ToDoubleFunction<UnitType> role,
                double gain) {}

        private record DockState(int fighterRoom, double defenseCost, int capacity) {}

        private boolean swapIn(UnitType type, UnitModel model, Claim claim) {
            List<BuildOrder> victims = evictable.stream()
                    .filter(order -> order.type() != type)
                    .filter(order -> !budget.bonusEnabled || budget.bonus >= BoardView.capacity(seat, order.type()))
                    .sorted(Comparator.comparingDouble(BuildOrder::value).thenComparing(order -> -indexOf(order)))
                    .toList();
            if (victims.isEmpty()) return false;
            List<Swap> priced = new ArrayList<>();
            for (BuildOrder victim : victims) {
                Swap swap = price(victim, type, model, claim);
                if (swap != null) priced.add(swap);
            }
            if (priced.isEmpty()) return false;
            priced.sort(Comparator.comparingDouble(Swap::gain).reversed());
            DockState before = new DockState(rawFighterRoom(), guardedDefenseCost(), capacityHere());
            for (Swap swap : priced) {
                if (keepsTheDock(swap, before)) return apply(swap, model, claim);
            }
            return false;
        }

        private boolean apply(Swap best, UnitModel model, Claim claim) {
            int index = indexOf(best.victim());
            orders.remove(index);
            refund(best.victim());
            evictable.remove(best.victim());
            roles.remove(best.victim());
            displaced.add(best.victim());
            placeShip(index, best.order(), model, claim.evictable(), best.role());
            return true;
        }

        @Nullable
        private Swap price(BuildOrder victim, UnitType type, UnitModel model, Claim claim) {
            int index = indexOf(victim);
            orders.remove(index);
            refund(victim);
            try {
                ToDoubleFunction<UnitType> victimRole = roles.get(victim);
                double carried = victimRole == null ? 0 : victimRole.applyAsDouble(type);
                ToDoubleFunction<UnitType> role = carried > 0 ? joined(claim.role(), victimRole) : claim.role();
                double value = claim.value().getAsDouble() + carried;
                BuildOrder order = shipOrder(type, cost(type), value, claim.scoring() || carried > 0, claim);
                double gain = swapGain(order, victim);
                if (gain <= 0 || !fitsTheBudget(order, claim)) return null;
                return new Swap(victim, order, role, gain);
            } finally {
                budget.spend(1, victim.cost(), true);
                budget.gainBonus(BoardView.capacity(seat, victim.type()));
                orders.add(index, victim);
            }
        }

        private static ToDoubleFunction<UnitType> joined(
                @Nullable ToDoubleFunction<UnitType> own, ToDoubleFunction<UnitType> carried) {
            if (own == null) return carried;
            return type -> own.applyAsDouble(type) + carried.applyAsDouble(type);
        }

        private double swapGain(BuildOrder order, BuildOrder victim) {
            double extraCash = Math.max(0, order.cost() - victim.cost());
            return order.value() - victim.value() - fillerValuePerResource(game) * extraCash;
        }

        private boolean fitsTheBudget(BuildOrder order, Claim claim) {
            return budget.allows(1, order.cost(), true)
                    && leavesRoomToFill(order.cost() + Math.max(0, claim.fillReserve()));
        }

        private boolean keepsTheDock(Swap swap, DockState before) {
            int index = indexOf(swap.victim());
            orders.set(index, swap.order());
            boolean keeps = rawFighterRoom() >= Math.min(0, before.fighterRoom())
                    && !strandsGroundForces(before.capacity())
                    && guardedDefenseCost() <= before.defenseCost() + SWAP_DEFENSE_TOLERANCE;
            orders.set(index, swap.victim());
            return keeps;
        }

        private boolean strandsGroundForces(int capacityBefore) {
            int ground = spareGroundForces() + planned(UnitType.Infantry) + planned(UnitType.Mech);
            return ground > 0 && capacityBefore > 0 && capacityHere() == 0;
        }

        private int capacityHere() {
            UnitHolder space = BoardView.space(tile);
            int capacity = 0;
            for (UnitType type : BoardView.MOVING_SHIPS) {
                capacity += (BoardView.count(space, seat, type) + planned(type)) * BoardView.capacity(seat, type);
            }
            return capacity;
        }

        private double guardedDefenseCost() {
            return defense.isGuarded(tile) ? defense.cost(tile, plannedDefenders()) : 0;
        }

        private int indexOf(BuildOrder wanted) {
            for (int index = 0; index < orders.size(); index++) {
                if (orders.get(index) == wanted) return index;
            }
            throw new IllegalStateException("evictable order is not planned");
        }

        private void refund(BuildOrder order) {
            budget.units++;
            budget.resources += order.cost();
            budget.fleetRoom++;
            if (budget.bonusEnabled) budget.bonus -= BoardView.capacity(seat, order.type());
        }

        void shipsUpTo(UnitType type, int target, double value, boolean scoring) {
            while (count(type) < target) {
                if (!ship(type, value, scoring)) return;
            }
        }

        void fleetShipsUpTo(int target) {
            double value = scoringValue(UnitType.Destroyer);
            while (count(UnitType.Destroyer) < target) {
                if (!roleShip(UnitType.Destroyer, () -> value, ignored -> value)) return;
            }
        }

        void expansionCarriers() {
            while (wantsAnExpansionCarrier()) {
                if (!evictableShip(UnitType.Carrier, this::carrierWorth)) return;
            }
        }

        private boolean wantsAnExpansionCarrier() {
            if (capacityUse) return expansionOutgrowsTheRoom();
            int carriers = count(UnitType.Carrier);
            if (carriers == 0) return true;
            return carriers < claimableSystemsInReach() && groundForExpansion() > carriers;
        }

        private boolean expansionOutgrowsTheRoom() {
            if (!hasCapacityShip()) return true;
            int transports = expansionTransports();
            if (transports >= claimableSystemsInReach()) return false;
            int ground = groundForExpansion();
            return ground > transports || ground > freeRoomHere();
        }

        private int expansionTransports() {
            return BoardView.MOVING_SHIPS.stream()
                    .filter(type -> BoardView.capacity(seat, type) >= MIN_EXPANSION_TRANSPORT_CAPACITY)
                    .mapToInt(this::count)
                    .sum();
        }

        private boolean hasCapacityShip() {
            return BoardView.MOVING_SHIPS.stream()
                    .filter(type -> BoardView.capacity(seat, type) > 0)
                    .anyMatch(type -> count(type) > 0);
        }

        private int freeRoomHere() {
            return Math.max(0, capacityHere() - fightersNeedingCapacity());
        }

        private int groundForExpansion() {
            int ground = spareGroundForces() + groundToPickUp() + planned(UnitType.Infantry) + planned(UnitType.Mech);
            return ground + cargoStillBuildable(cost(UnitType.Carrier));
        }

        private int claimableSystemsInReach() {
            if (claimableSystems == null)
                claimableSystems =
                        defense.dockCount("claimableSystems", game, seat, tile, this::countClaimableSystemsInReach);
            return claimableSystems;
        }

        private int countClaimableSystemsInReach() {
            int claimable = 0;
            for (String position : builtShipReach(game, seat, UnitType.Carrier, tile, EXPANSION_ROUNDS)
                    .keySet()) {
                Tile system = game.getTileByPosition(position);
                if (system != null && hasClaimablePlanet(system)) claimable++;
            }
            return claimable;
        }

        private boolean hasClaimablePlanet(Tile system) {
            if (BoardView.hasEnemyUnits(game, seat, system)) return false;
            return system.getPlanetUnitHolders().stream()
                    .anyMatch(planet ->
                            BoardView.controller(game, planet.getName()) == null && !BoardView.hasCustodians(planet));
        }

        void cargoCarriers() {
            while (wantsACargoCarrier()) {
                if (!rankedShip(UnitType.Carrier, this::carrierWorth, 0)) return;
            }
        }

        private boolean wantsACargoCarrier() {
            double cost = cost(UnitType.Carrier);
            return cargoOnHand() - capacityHere() >= MIN_CARGO_LOAD
                    || cargoWaiting(cost) >= BoardView.capacity(seat, UnitType.Carrier);
        }

        void presenceShip(PresenceReach.Opening opening) {
            PresenceReach presence = presence();
            UnitType best = null;
            double bestScore = Double.NEGATIVE_INFINITY;
            UnitType cheapest = null;
            for (UnitType type : BoardView.MOVING_SHIPS) {
                UnitModel model = seat.getUnitByType(type);
                if (model == null || !underCap(model.getAsyncId(), planned(type) + 1)) continue;
                double credit = presence.credit(opening, type);
                double cost = cost(type);
                if (credit <= 0 || budget.resources < cost) continue;
                if (cheapest == null || cost < cost(cheapest)) cheapest = type;
                double spare = type == UnitType.Flagship ? FlagshipRating.spareResourcesNeeded(seat) : 0;
                if (!leavesRoomToFill(cost + spare)) continue;
                double score = credit - fillerValuePerResource(game) * cost + bellumSlotWorth(type);
                if (best == null || outscores(score, cost, bestScore, cost(best))) {
                    best = type;
                    bestScore = score;
                }
            }
            UnitType chosen = best != null ? best : cheapest;
            if (chosen == null) return;
            double frontline = frontline(this);
            roleShip(
                    chosen,
                    () -> presence.credit(opening, chosen) + shipWorth(chosen, frontline),
                    type -> presence.credit(opening, type));
        }

        private static boolean outscores(double score, double cost, double bestScore, double bestCost) {
            if (score > bestScore + PRESENCE_SCORE_TOLERANCE) return true;
            return score > bestScore - PRESENCE_SCORE_TOLERANCE && cost < bestCost;
        }

        double shipWorth(UnitType type, double share) {
            double ability = type == UnitType.Flagship ? 1 + FlagshipRating.of(seat) : 1;
            return share * fillerValue(type) * ability + cargoWorth(type);
        }

        double cargoWorth(UnitType type) {
            int capacity = BoardView.capacity(seat, type);
            if (capacity == 0) return 0;
            int onHand = onHandCargo(capacity);
            int stillToBuild = cargoStillToBuild(type, capacity, onHand);
            int freeSlots = bellumFreeSlots(type, capacity - onHand - stillToBuild, stillToBuild);
            return CapacityUse.EMPTY_SLOT_VALUE * (onHand + BUILT_CARGO_SHARE * stillToBuild + freeSlots);
        }

        private int onHandCargo(int capacity) {
            return Math.min(capacity, Math.max(0, cargoOnHand() - capacityHere()));
        }

        private int cargoStillToBuild(UnitType type, int capacity, int onHand) {
            return Math.max(0, Math.min(capacity, cargoWaiting(cost(type))) - onHand);
        }

        private double bellumSlotWorth(UnitType type) {
            int capacity = BoardView.capacity(seat, type);
            if (!bellumCounted() || capacity == 0) return 0;
            int onHand = onHandCargo(capacity);
            int stillToBuild = cargoStillToBuild(type, capacity, onHand);
            return CapacityUse.EMPTY_SLOT_VALUE * bellumFreeSlots(type, capacity - onHand - stillToBuild, stillToBuild);
        }

        private boolean bellumCounted() {
            return capacityUse && budget.bonusEnabled;
        }

        private int bellumFreeSlots(UnitType type, int room, int stillToBuild) {
            if (!bellumCounted() || room <= 0) return 0;
            int affordable = (int) Math.floor((budget.resources - cost(type)) / CHEAPEST_UNIT_COST) - stillToBuild;
            return Math.clamp(affordable, 0, room);
        }

        double carrierWorth() {
            return fillerValue(UnitType.Carrier) + cargoWorth(UnitType.Carrier) + sustainingCarrierBonus(seat);
        }

        int cargoWaiting(double shipCost) {
            return Math.max(0, cargoOnHand() + cargoStillBuildable(shipCost) - capacityHere());
        }

        private int cargoOnHand() {
            int ground = spareGroundForces() + groundToPickUp() + planned(UnitType.Infantry) + planned(UnitType.Mech);
            return ground + fightersNeedingCapacity();
        }

        private int fightersNeedingCapacity() {
            int fighters = BoardView.count(BoardView.space(tile), seat, UnitType.Fighter) + planned(UnitType.Fighter);
            return Math.max(0, fighters - dockFighterAllowance());
        }

        private int dockFighterAllowance() {
            if (capacityUse) return BoardView.dockCapacity(seat, tile);
            return dockPlanet().isPresent() ? BoardView.DOCK_FIGHTER_ALLOWANCE : 0;
        }

        private int cargoStillBuildable(double shipCost) {
            int slots = budget.slots() - 1;
            int affordable = (int) Math.floor((budget.resources - shipCost) / CHEAPEST_UNIT_COST);
            return Math.max(0, Math.min(slots, affordable));
        }

        private int spareGroundForces() {
            if (spareGroundForces == null) {
                spareGroundForces = TacticalPlanner.movableGroundForces(game, seat, tile, defense);
            }
            return spareGroundForces;
        }

        int wantedSpareInfantry() {
            if (!capacityUse) return WANTED_SPARE_INFANTRY;
            int seats = groundSeats(freeRoomHere() + nearbyNetRoom() + groundToPickUp()) - groundToPickUp();
            return Math.max(0, Math.max(WANTED_SPARE_INFANTRY, seats) - genesisInfantry());
        }

        private int groundSeats(int room) {
            int open = Math.max(0, room);
            int known = Math.min(open, knownGroundNeed());
            return known + (int) Math.ceil((open - known) * GROUND_SHARE_OF_OPEN_ROOM);
        }

        private int knownGroundNeed() {
            return groundToPickUp() + claimableSystemsInReach() + fractureInfantry();
        }

        private int fractureInfantry() {
            if (fractureInfantry == null)
                fractureInfantry =
                        FractureCampaign.isDock(game, seat, tile) ? FractureCampaign.infantry(game, seat) : 0;
            return fractureInfantry;
        }

        int minSpareInfantry() {
            if (!capacityUse) return MIN_SPARE_INFANTRY;
            return Math.min(MIN_SPARE_INFANTRY, wantedSpareInfantry());
        }

        private int genesisInfantry() {
            UnitModel flagship = seat.getUnitByType(UnitType.Flagship);
            if (flagship == null || !GENESIS.equals(flagship.getId()) || countHere(UnitType.Flagship) == 0) return 0;
            return GameHorizon.roundsLeft(game);
        }

        private int nearbyNetRoom() {
            if (nearbyNetRoom == null)
                nearbyNetRoom = defense.dockCount("nearbyNetRoom", game, seat, tile, this::countNearbyNetRoom);
            return nearbyNetRoom;
        }

        private int countNearbyNetRoom() {
            int net = 0;
            for (String position :
                    builtShipReach(game, seat, UnitType.Carrier, tile, 1).keySet()) {
                Tile system = game.getTileByPosition(position);
                if (system == null || system == tile) continue;
                UnitHolder space = BoardView.space(system);
                int room = Math.max(0, shipRoom(space) - seatedFighters(system, space));
                int waiting = hasGroundForcesOnPlanets(system)
                        ? TacticalPlanner.movableGroundForces(game, seat, system, defense)
                        : BoardView.groundForces(space, seat);
                net += room - waiting;
            }
            return net;
        }

        private int seatedFighters(Tile system, UnitHolder space) {
            int fighters = BoardView.count(space, seat, UnitType.Fighter);
            return Math.max(0, fighters - (capacityUse ? BoardView.dockCapacity(seat, system) : 0));
        }

        private int shipRoom(UnitHolder space) {
            int room = 0;
            for (UnitType type : BoardView.MOVING_SHIPS) {
                room += BoardView.count(space, seat, type) * BoardView.capacity(seat, type);
            }
            return room;
        }

        private int groundToPickUp() {
            if (groundToPickUp == null)
                groundToPickUp = defense.dockCount("groundToPickUp", game, seat, tile, this::countGroundToPickUp);
            return groundToPickUp;
        }

        private int countGroundToPickUp() {
            int waiting = 0;
            for (String position :
                    builtShipReach(game, seat, UnitType.Carrier, tile, 1).keySet()) {
                Tile system = game.getTileByPosition(position);
                if (system == null || system == tile || !hasGroundForcesOnPlanets(system)) continue;
                UnitHolder space = BoardView.space(system);
                int room = Math.max(0, shipRoom(space) - seatedFighters(system, space));
                int spare = TacticalPlanner.movableGroundForces(game, seat, system, defense);
                waiting += Math.max(0, spare - room);
            }
            return waiting;
        }

        private boolean hasGroundForcesOnPlanets(Tile system) {
            return system.getPlanetUnitHolders().stream()
                    .anyMatch(planet ->
                            seat.getPlanets().contains(planet.getName()) && BoardView.groundForces(planet, seat) > 0);
        }

        void groundUpTo(UnitType type, int target, double value) {
            while (count(type) < target) {
                if (!ground(type, 1, value)) return;
            }
        }

        void overSuppliedCarriers() {
            OptionalDouble scrap = cheapestShipToScrap(seat, tile);
            if (scrap.isEmpty()) return;
            DoubleSupplier worth = () -> carrierWorth() - scrap.getAsDouble();
            while (budget.overSupply > 0 && budget.fleetRoom <= 0 && wantsAnExpansionCarrier()) {
                budget.overSupply--;
                budget.fleetRoom++;
                boolean fits = budget.allows(1, cost(UnitType.Carrier), true);
                if (!fits || !lockedShip(UnitType.Carrier, worth)) {
                    budget.fleetRoom--;
                    return;
                }
            }
        }

        void surplusShipsUpTo(UnitType type, int target, double share) {
            surplusShipsUpTo(type, target, share, 0);
        }

        void surplusShipsUpTo(UnitType type, int target, double share, double spareNeeded) {
            while (count(type) < target) {
                if (!rankedShip(type, () -> shipWorth(type, share), spareNeeded)) return;
            }
        }

        void infantry(int wanted, double valueEach) {
            for (int left = wanted; left > 0; ) {
                int added = pairOrSingle(left, count -> ground(UnitType.Infantry, count, valueEach));
                if (added == 0) return;
                left -= added;
            }
        }

        void fighters(double valueEach) {
            for (int room = fighterRoom(); room > 0; room = fighterRoom()) {
                if (pairOrSingle(room, count -> addFighters(count, valueEach)) == 0) return;
            }
        }

        private static int pairOrSingle(int wanted, IntPredicate add) {
            for (int count = Math.min(2, wanted); count > 0; count--) {
                if (add.test(count)) return count;
            }
            return 0;
        }

        void enablingShips(Predicate<UnitModel> ability) {
            enablingShips(ability, ENABLING_SHIPS, this::count);
        }

        void barrageShips() {
            Predicate<UnitModel> barrage = model -> model.getAfbDieCount(seat) > 0;
            if (!PrecisionRules.facesFighters(game, seat, tile)) {
                enablingShips(barrage);
                return;
            }
            enablingShips(barrage, PrecisionRules.FORWARD_SHIPS, this::countHere);
        }

        private void enablingShips(Predicate<UnitModel> ability, int wanted, ToIntFunction<UnitType> counted) {
            List<UnitType> types = BoardView.MOVING_SHIPS.stream()
                    .filter(type -> BoardView.model(seat, type).filter(ability).isPresent())
                    .sorted(Comparator.comparingDouble(this::cost))
                    .toList();
            int have = types.stream().mapToInt(counted).sum();
            for (UnitType type : types) {
                double value = scoringValue(type) + ENABLER_VALUE / wanted;
                while (have < wanted && ship(type, value, true)) have++;
            }
        }

        int countHere(UnitType type) {
            return BoardView.count(BoardView.space(tile), seat, type) + planned(type);
        }

        boolean ground(UnitType type, int count, double valueEach) {
            return ground(type, count, valueEach, false);
        }

        boolean ground(UnitType type, int count, double valueEach, boolean forDefense) {
            Optional<String> planet = groundTarget();
            UnitModel model = seat.getUnitByType(type);
            if (count <= 0 || planet.isEmpty() || model == null) return false;
            if (type == UnitType.Mech && game.isBaseGameMode()) return false;
            if (!underCap(model.getAsyncId(), planned(type) + count)) return false;
            double cost = model.getCost() * count;
            if (!budget.allowsGroundOrFighters(count, cost)) return false;
            boolean bonus = budget.spendGroundOrFighters(count, cost);
            String unitId = count == 2 ? "2" + type.getValue() : type.name().toLowerCase();
            orders.add(new BuildOrder(
                    unitId, planet.get(), type, count, cost, valueEach * count, false, forDefense, bonus));
            return true;
        }

        private boolean addFighters(int count, double valueEach) {
            return addFighters(count, valueEach, false);
        }

        private boolean addFighters(int count, double valueEach, boolean forDefense) {
            UnitModel model = seat.getUnitByType(UnitType.Fighter);
            if (groundOnly
                    || count <= 0
                    || model == null
                    || !underCap(model.getAsyncId(), planned(UnitType.Fighter) + count)) {
                return false;
            }
            double cost = model.getCost() * count;
            if (!budget.allowsGroundOrFighters(count, cost)) return false;
            boolean bonus = budget.spendGroundOrFighters(count, cost);
            String unitId = count == 2 ? "2" + UnitType.Fighter.getValue() : "fighter";
            orders.add(new BuildOrder(
                    unitId,
                    tile.getPosition(),
                    UnitType.Fighter,
                    count,
                    cost,
                    valueEach * count,
                    false,
                    forDefense,
                    bonus));
            return true;
        }

        int fighterRoom() {
            return Math.max(0, rawFighterRoom());
        }

        private int rawFighterRoom() {
            UnitHolder space = BoardView.space(tile);
            int shipCapacity = 0;
            int carriers = 0;
            for (UnitType type : BoardView.MOVING_SHIPS) {
                int ships = BoardView.count(space, seat, type) + planned(type);
                shipCapacity += ships * BoardView.capacity(seat, type);
                if (type == UnitType.Carrier) carriers = ships;
            }
            int planned = planned(UnitType.Infantry) + planned(UnitType.Mech);
            int boardable = (capacityUse ? groundForcesAwaitingSeats() : groundOnPlanets()) + planned;
            int groundRoom = capacityUse ? groundSeats(shipCapacity) : INFANTRY_ROOM_PER_CARRIER * carriers;
            int keptForGroundForces = Math.max(Math.min(groundRoom, boardable), BoardView.groundForces(space, seat));
            int fighters = BoardView.count(space, seat, UnitType.Fighter) + planned(UnitType.Fighter);
            return dockFighterAllowance() + Math.max(0, shipCapacity - keptForGroundForces) - fighters;
        }

        private int groundForcesAwaitingSeats() {
            return spareGroundForces() + groundToPickUp() + genesisInfantry();
        }

        private int groundOnPlanets() {
            return tile.getPlanetUnitHolders().stream()
                    .mapToInt(planet -> BoardView.groundForces(planet, seat))
                    .sum();
        }

        Defenders plannedDefenders() {
            Defenders defenders = Defenders.of(seat, tile);
            for (BuildOrder order : orders) defenders = grown(defenders, order.type(), order.units(), order.location());
            return defenders;
        }

        Defenders grown(Defenders defenders, DefenseBundle bundle) {
            return grown(
                    defenders, bundle.type(), bundle.count(), groundTarget().orElse(""));
        }

        private static Defenders grown(Defenders defenders, UnitType type, int count, String planet) {
            return BoardView.GROUND_FORCES.contains(type)
                    ? defenders.plusGround(planet, type, count)
                    : defenders.plusShips(type, count, 0);
        }

        List<DefenseBundle> defenseBundles() {
            List<DefenseBundle> bundles = new ArrayList<>();
            for (int count = 1; count <= MAX_DEFENSE_BUNDLE_SIZE; count++) {
                addIfAffordable(bundles, UnitType.Infantry, count);
                if (count <= MAX_DEFENSE_MECHS) addIfAffordable(bundles, UnitType.Mech, count);
                addIfAffordable(bundles, UnitType.Fighter, count);
                for (UnitType ship : DEFENSE_SHIPS) addIfAffordable(bundles, ship, count);
            }
            return bundles;
        }

        private void addIfAffordable(List<DefenseBundle> bundles, UnitType type, int count) {
            if (canAdd(type, count)) bundles.add(new DefenseBundle(type, count));
        }

        private boolean canAdd(UnitType type, int count) {
            UnitModel model = seat.getUnitByType(type);
            if (model == null || !underCap(model.getAsyncId(), planned(type) + count)) return false;
            if (groundOnly && !BoardView.GROUND_FORCES.contains(type)) return false;
            double cost = model.getCost() * count;
            if (BoardView.GROUND_FORCES.contains(type)) {
                boolean mechAllowed = type != UnitType.Mech || !game.isBaseGameMode();
                return mechAllowed && groundTarget().isPresent() && budget.allowsGroundOrFighters(count, cost);
            }
            if (type == UnitType.Fighter) return count <= fighterRoom() && budget.allowsGroundOrFighters(count, cost);
            return budget.allowsShips(count, cost);
        }

        double defenseBias(DefenseBundle bundle) {
            long planets = tile.getPlanetUnitHolders().stream()
                    .filter(planet -> seat.getPlanets().contains(planet.getName()))
                    .count();
            boolean focused = bundle.ground() ? planets == 1 : planets >= 2;
            return focused ? DEFENSE_FOCUS_BIAS : 1.0;
        }

        boolean defensePaysFor(double biasedPerResource, double paidPerResource) {
            if (groundOnly) return paidPerResource >= BLOCKADED_MIN_VALUE_PER_RESOURCE;
            return biasedPerResource >= DEFENSE_MIN_VALUE_PER_RESOURCE;
        }

        void addDefense(DefenseBundle bundle, double gain) {
            double each = gain / bundle.count();
            UnitType type = bundle.type();
            if (bundle.ground()) {
                addInPairs(bundle.count(), count -> ground(type, count, each, true));
            } else if (type == UnitType.Fighter) {
                addInPairs(bundle.count(), count -> addFighters(count, each, true));
            } else {
                for (int ship = 0; ship < bundle.count(); ship++) ship(type, each, false, true);
            }
        }

        private void addInPairs(int total, IntPredicate add) {
            for (int left = total; left > 0; ) {
                int added = pairOrSingle(left, add);
                if (added == 0) return;
                left -= added;
            }
        }

        private Optional<String> groundTarget() {
            return groundPlanet != null ? Optional.of(groundPlanet) : dockPlanet();
        }

        boolean leavesRoomToFill(double cost) {
            return budget.resources - cost >= CHEAPEST_UNIT_COST * (budget.slots() - 1);
        }

        double scoringValue(UnitType type) {
            return SCORING_VALUE_PER_RESOURCE * cost(type);
        }

        double fillerValue(UnitType type) {
            return fillerValuePerResource(game) * cost(type);
        }

        double cost(UnitType type) {
            if (type == UnitType.Flagship && seat.hasLeaderUnlocked(FREE_FLAGSHIP_COMMANDER)) return 0;
            return BoardView.model(seat, type).map(UnitModel::getCost).orElse(0f);
        }

        int count(UnitType type) {
            return onBoard(type) + planned(type);
        }

        int onBoard(UnitType type) {
            String asyncId =
                    BoardView.model(seat, type).map(UnitModel::getAsyncId).orElse(type.getValue());
            return ButtonHelper.getNumberOfUnitsOnTheBoard(game, seat, asyncId);
        }

        int planned(UnitType type) {
            return orders.stream()
                    .filter(order -> order.type() == type)
                    .mapToInt(BuildOrder::units)
                    .sum();
        }

        private Optional<String> dockPlanet() {
            return tile.getPlanetUnitHolders().stream()
                    .filter(planet -> seat.getPlanets().contains(planet.getName()))
                    .filter(planet -> BoardView.count(planet, seat, UnitType.Spacedock) > 0)
                    .map(Planet::getName)
                    .findFirst();
        }

        private boolean underCap(String asyncId, int adding) {
            if (UNCAPPED_UNITS.contains(asyncId)) return true;
            int cap = seat.getUnitCap(asyncId);
            return cap <= 0 || ButtonHelper.getNumberOfUnitsOnTheBoard(game, seat, asyncId) + adding <= cap;
        }
    }
}
