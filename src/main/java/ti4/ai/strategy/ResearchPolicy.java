package ti4.ai.strategy;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.brain.SearchMemo;
import ti4.ai.endurance.Endurance;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.CustodiansRace;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.eval.GameHorizon;
import ti4.ai.eval.ImaginedTurn;
import ti4.ai.eval.Territory;
import ti4.ai.eval.ValueScale;
import ti4.ai.explore.ExploreValues;
import ti4.ai.letnev.GravleashPlan;
import ti4.ai.scoring.ObjectivePolicy;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.scoring.ScoringStakes;
import ti4.ai.tactical.GroundCampaign;
import ti4.ai.tactical.PrecisionRules;
import ti4.ai.trace.Thinking;
import ti4.ai.yin.BrotherOmar;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.tech.ListTechService;

@UtilityClass
public class ResearchPolicy {

    private static final String BEST_RESEARCHABLE_MEMO = "research.bestResearchable";
    public static final double WORTH_PAYING_FOR = 4.0;
    public static final double TECH_TEMPO = 1.4;
    public static final double WORTH_FOLLOWING_FOR =
            (ValueScale.RESOURCE * StrategyCardRules.FOLLOW_TECH_COST + CardValueScale.STRATEGY_TOKEN) / TECH_TEMPO;
    public static final double IDLE_WORTH_SHARE = 0.6;
    private static final String DARK_ENERGY_TAP = "det";
    private static final double FRONTIER_EXPLORES_PER_ROUND = 0.3;
    private static final Set<Territory.Zone> FRONTIER_ZONES =
            EnumSet.of(Territory.Zone.HOME, Territory.Zone.SLICE, Territory.Zone.LANE, Territory.Zone.BORDER);
    private static final double FACTION_TECH_VALUE = 2.0;
    private static final double DEFAULT_VALUE = 1.5;
    private static final Map<String, Double> FACTION_VALUE = Map.ofEntries(
            Map.entry("ac2", 4.5),
            Map.entry("sdn2", 4.0),
            Map.entry("nes", 4.0),
            Map.entry("exo2", 3.5),
            Map.entry("hcf2", 3.5),
            Map.entry("l4", 3.0),
            Map.entry("ers", 3.0),
            Map.entry("vpw", 3.0),
            Map.entry("ng", 3.0),
            Map.entry("mc", 3.0),
            Map.entry("pws2", 3.0),
            Map.entry("se2", 3.0),
            Map.entry("swa2", 3.0),
            Map.entry("helios2", 3.0),
            Map.entry("m2", 3.0),
            Map.entry("yso", 3.0),
            Map.entry("so2", 2.5),
            Map.entry("pfa", 2.5),
            Map.entry("lw2", 2.5),
            Map.entry("cl2", 2.5),
            Map.entry("ht2", 2.5),
            Map.entry("dt2", 2.5),
            Map.entry("exile2", 2.5),
            Map.entry("linkship2", 2.5),
            Map.entry("ic", 2.5),
            Map.entry("tp", 2.0),
            Map.entry("vw", 2.0),
            Map.entry("ah", 2.0),
            Map.entry("hydrothermal", 2.0),
            Map.entry("ffac2", 2.0),
            Map.entry("pm", 2.0),
            Map.entry("nf", 2.5),
            Map.entry("scc", 1.5),
            Map.entry("is", 1.5),
            Map.entry("it", 2.0),
            Map.entry("qdn", 1.0),
            Map.entry("vtx", 1.0),
            Map.entry("lgf", 1.0),
            Map.entry("tcs", 1.0),
            Map.entry("gr", 1.0),
            Map.entry("htp", 1.0),
            Map.entry("radical", 1.0),
            Map.entry("planesplitter-obs", 1.0),
            Map.entry("mr", 1.0),
            Map.entry("mi", 1.0),
            Map.entry("cm", 1.0),
            Map.entry("as", 1.0),
            Map.entry("wg", 1.0),
            Map.entry("nanomachines", 1.0),
            Map.entry("executiveorder", 1.0),
            Map.entry("asn", 1.0),
            Map.entry("ds", 1.0),
            Map.entry("so", 1.0),
            Map.entry("parasite-obs", 1.0),
            Map.entry("subatomic", 1.0),
            Map.entry("sc", 1.0));
    static final double OBJECTIVE_WEIGHT =
            ObjectiveValue.VICTORY_POINT_VALUE * WORTH_PAYING_FOR / StrategyCardRules.SECOND_TECH_COST;
    private static final double PARTIAL_PROGRESS_SHARE = 0.4;
    private static final Map<String, Double> GENERIC_VALUE = Map.ofEntries(
            Map.entry("gd", 5.0),
            Map.entry("cv2", 4.5),
            Map.entry("st", 4.0),
            Map.entry("hm", 5.5),
            Map.entry("amd", 3.0),
            Map.entry("fl", 3.0),
            Map.entry("nm", 3.0),
            Map.entry("dxa", 0.5),
            Map.entry("ps", 3.0),
            Map.entry("aida", 3.0),
            Map.entry("asc", 3.5),
            Map.entry("x89c4", 3.5),
            Map.entry("dn2", 3.5),
            Map.entry("lwd", 3.0),
            Map.entry("ie", 3.0),
            Map.entry("sd2", 2.5),
            Map.entry("sar", 2.5),
            Map.entry("da", 2.5),
            Map.entry("dd2", 2.5),
            Map.entry("ff2", 2.5),
            Map.entry("bs", 2.5),
            Map.entry("md", 2.5),
            Map.entry("ws", 2.5),
            Map.entry("sr", 2.5),
            Map.entry("inf2", 2.0),
            Map.entry("pa", 2.0),
            Map.entry("pi", 2.0),
            Map.entry("det", 1.5),
            Map.entry("pds2", 2.0),
            Map.entry("cr2", 2.0),
            Map.entry("sdn", 2.0),
            Map.entry("gls", 1.5),
            Map.entry("td", 1.0),
            Map.entry("x89", 1.0));
    static final Set<String> UNIT_UPGRADE_OBJECTIVES = Set.of("develop", "revolutionize");
    static final Set<String> COLOUR_PAIR_OBJECTIVES = Set.of("diversify", "master_science");
    private static final Set<String> STATUS_PHASE_INCOME = Set.of("hm", "nm");
    private static final double OPENING_STATUS_PHASES = 5;
    private static final String GRAVITY_DRIVE = "gd";
    private static final String CARRIER_II = "cv2";
    private static final double FRACTURE_MARCH_VALUE = 1.5;
    private static final int FRACTURE_MARCH_ROUNDS = 3;
    private static final double GRAVITY_DRIVE_RACE_SHARE = 0.5;
    private static final String PRODUCE_EN_MASSE = "pem";
    static final int PAIR = 2;
    private static final double RESEARCHES_PER_ROUND = 1.5;
    private static final String SPACE_DOCK_UPGRADE = "sd2";
    private static final double STEPPING_STONE_SHARE = 0.3;
    private static final Set<String> TRANSIT_DIODES = Set.of("td", "absol_td");
    private static final List<String> GROUND_SECRETS = List.of("mtm", "otf");
    private static final double GROUND_SECRET_SHARE = 0.4;
    private static final double GROUND_SPEED_UP_SHARE = 0.75;
    private static final Set<String> DESTROYER_UPGRADES = Set.of("dd2", "absol_dd2");
    private static final double BARRAGE_SECRET_SHARE = 0.3;

    public static Optional<String> best(Game game, Player seat, Collection<String> candidates) {
        List<String> valid = candidates.stream()
                .filter(alias -> Mapper.getTech(alias) != null)
                .distinct()
                .toList();
        if (valid.isEmpty()) return Optional.empty();
        Map<String, Double> bonuses = ResearchPlan.of(game, seat).bonuses(valid);
        Map<String, Double> scores = new HashMap<>();
        for (String alias : valid) {
            scores.put(alias, researchValue(game, seat, alias) + bonuses.getOrDefault(alias, 0.0));
        }
        return valid.stream()
                .max(Comparator.comparingDouble((String alias) -> scores.get(alias))
                        .thenComparing(Comparator.naturalOrder()));
    }

    public static double researchValue(Game game, Player seat, String alias) {
        TechnologyModel tech = Mapper.getTech(alias);
        if (tech == null || seat.hasTech(alias)) return 0;
        return value(game, seat, alias)
                - PrerequisiteSkips.of(game, seat, tech).valueLost()
                + ResearchPrior.nudge(seat, alias);
    }

    public static double freeResearchWorth(Game game, Player seat) {
        return bestResearchable(game, seat)
                .map(tech -> worthWithPoints(game, seat, tech, researchValue(game, seat, tech)))
                .orElse(0.0);
    }

    public static double freeResearchWorth(Game game, Player seat, boolean readsOwnHand) {
        return readsOwnHand ? freeResearchWorth(game, seat) : publicResearchWorth(game, seat);
    }

    public static double worthWithPoints(Game game, Player seat, String alias, double researchValue) {
        int points = publicPointsCompletedBy(game, seat, alias);
        return TECH_TEMPO * (researchValue - OBJECTIVE_WEIGHT * points) + ScoringStakes.scoreValue(game, seat, points);
    }

    public static Optional<String> bestResearchable(Game game, Player seat) {
        return SearchMemo.remember(() -> pickBestResearchable(game, seat), BEST_RESEARCHABLE_MEMO, seat);
    }

    private static Optional<String> pickBestResearchable(Game game, Player seat) {
        return best(game, seat, researchable(game, seat));
    }

    public static double publicResearchWorth(Game game, Player seat) {
        return publicBestResearchable(game, seat)
                .map(alias -> publicResearchWorth(game, seat, alias))
                .orElse(0.0);
    }

    public static Optional<String> publicBestResearchable(Game game, Player seat) {
        return researchable(game, seat).stream()
                .filter(alias -> Mapper.getTech(alias) != null && !seat.hasTech(alias))
                .max(Comparator.comparingDouble((String alias) -> publicResearchWorth(game, seat, alias))
                        .thenComparing(Comparator.naturalOrder()));
    }

    private static double publicResearchWorth(Game game, Player seat, String alias) {
        return TECH_TEMPO * baseValue(Mapper.getTech(alias))
                + ScoringStakes.scoreValue(game, seat, publicPointsCompletedBy(game, seat, alias));
    }

    public record FreeTech(String alias, double tempo, int points, double pointValue) {}

    public static Optional<FreeTech> bestFreeTech(
            Game game, Player seat, boolean readsOwnHand, ToDoubleFunction<FreeTech> worth) {
        return researchable(game, seat).stream()
                .filter(alias -> Mapper.getTech(alias) != null && !seat.hasTech(alias))
                .distinct()
                .map(alias -> freeTech(game, seat, alias, readsOwnHand))
                .max(Comparator.comparingDouble(worth).thenComparing(FreeTech::alias));
    }

    private static FreeTech freeTech(Game game, Player seat, String alias, boolean readsOwnHand) {
        TechnologyModel tech = Mapper.getTech(alias);
        double tempo = baseValue(tech);
        int points = publicPointsCompletedBy(game, seat, alias)
                + (readsOwnHand ? secretPointsCompletedBy(game, seat, tech) : 0);
        return new FreeTech(alias, TECH_TEMPO * tempo, points, ScoringStakes.scoreValue(game, seat, points));
    }

    static int secretPointsCompletedBy(Game game, Player seat, TechnologyModel tech) {
        return ImaginedTurn.unscoredSecrets(seat).keySet().stream()
                        .anyMatch(secret -> completes(game, seat, secret, tech))
                ? 1
                : 0;
    }

    private static boolean completes(Game game, Player seat, String objective, TechnologyModel tech) {
        if (TechPath.follows(objective)) {
            OptionalInt before = TechPath.researchesNeeded(game, seat, objective, null);
            OptionalInt after = TechPath.researchesNeeded(game, seat, objective, tech);
            return before.orElse(0) > 0 && after.isPresent() && after.getAsInt() == 0;
        }
        int threshold = ListPlayerInfoService.getObjectiveThreshold(objective, game);
        return threshold > 0
                && progress(game, objective, seat, null) < threshold
                && progress(game, objective, seat, tech) >= threshold;
    }

    private static List<String> researchable(Game game, Player seat) {
        List<String> researchable = new ArrayList<>();
        for (TechnologyType type : TechnologyType.values()) {
            for (TechnologyModel tech :
                    ListTechService.getAllTechOfAType(game, type.toString().toLowerCase(), seat, false, true)) {
                researchable.add(tech.getAlias());
            }
        }
        return researchable;
    }

    public static double value(Game game, Player seat, String alias) {
        try (Thinking.Span timing = Thinking.measure("research.value")) {
            TechnologyModel tech = Mapper.getTech(alias);
            if (tech == null || seat.hasTech(alias)) return 0;
            return baseValue(tech) * statusPhaseShare(game, alias)
                    + OBJECTIVE_WEIGHT * objectiveGain(game, seat, tech)
                    + steppingStoneValue(game, seat, tech)
                    + custodiansRaceValue(game, seat, alias)
                    + openingReachValue(game, seat, alias)
                    + fractureMarchValue(game, seat, alias)
                    + frontierTapValue(game, seat, alias)
                    + groundSecretValue(game, seat, tech)
                    + barrageSecretValue(game, seat, tech)
                    + Endurance.researchValue(seat, alias)
                    + GravleashPlan.driveBonus(seat, alias);
        }
    }

    static double frontierTapValue(Game game, Player seat, String alias) {
        if (!DARK_ENERGY_TAP.equals(alias)) return 0;
        double explores = Math.min(
                reachableFrontierTokens(game, seat), GameHorizon.roundsLeft(game) * FRONTIER_EXPLORES_PER_ROUND);
        return explores * ExploreValues.frontierCard(game, seat) / TECH_TEMPO;
    }

    private static long reachableFrontierTokens(Game game, Player seat) {
        Territory territory = Territory.of(game, seat);
        Set<String> visible = game.isFowMode() ? FoWHelper.getTilePositionsToShow(game, seat) : null;
        String frontier = Mapper.getTokenID(Constants.FRONTIER);
        return game.getTileMap().values().stream()
                .filter(tile -> visible == null || visible.contains(tile.getPosition()))
                .filter(tile -> FRONTIER_ZONES.contains(territory.zone(tile)))
                .filter(tile -> BoardView.space(tile).getTokenList().contains(frontier))
                .filter(tile -> !BoardView.hasEnemyUnits(game, seat, tile))
                .count();
    }

    static double fractureMarchValue(Game game, Player seat, String alias) {
        if (!carrierUpgrade(seat, alias) || GameHorizon.roundsLeft(game) < FRACTURE_MARCH_ROUNDS) return 0;
        if (FractureCampaign.dock(game, seat).isEmpty()) return 0;
        return GameHorizon.applyFutureBonus(
                game, seat, () -> FRACTURE_MARCH_VALUE * FractureCampaign.routeShare(game, seat));
    }

    static double barrageSecretValue(Game game, Player seat, TechnologyModel tech) {
        if (!DESTROYER_UPGRADES.contains(tech.getAlias())
                || !PrecisionRules.held(seat)
                || !ListTechService.isTechResearchable(tech, seat)) {
            return 0;
        }
        return BARRAGE_SECRET_SHARE * ScoringStakes.scoreValue(game, seat, 1);
    }

    static double groundSecretValue(Game game, Player seat, TechnologyModel tech) {
        boolean diodes = TRANSIT_DIODES.contains(tech.getAlias());
        if (!diodes && !carrierUpgrade(seat, tech.getAlias()) || !ListTechService.isTechResearchable(tech, seat))
            return 0;
        GroundCampaign campaign = GroundCampaign.of(game, seat);
        double speedUp = GROUND_SECRETS.stream()
                .filter(ImaginedTurn.unscoredSecrets(seat)::containsKey)
                .mapToDouble(secret -> groundSpeedUp(campaign, secret, diodes))
                .sum();
        return speedUp * GROUND_SECRET_SHARE * ScoringStakes.scoreValue(game, seat, 1);
    }

    static boolean carrierUpgrade(Player seat, String alias) {
        if (CARRIER_II.equals(alias)) return true;
        if (!AiExperiments.enabled(seat, AiExperiments.Experiment.CAPACITY_PRODUCTION)) return false;
        TechnologyModel tech = Mapper.getTech(alias);
        return tech != null && tech.getBaseUpgrade().filter(CARRIER_II::equals).isPresent();
    }

    private static double groundSpeedUp(GroundCampaign campaign, String secret, boolean diodes) {
        GroundCampaign.Eta now = campaign.eta(secret);
        GroundCampaign.Eta upgraded = campaign.eta(secret, !diodes, diodes);
        if (!now.feasible() && upgraded.feasible()) return 1.0;
        return now.rounds() - upgraded.rounds() >= 1 ? GROUND_SPEED_UP_SHARE : 0;
    }

    static double bestValueAsTechnologyHolder(Game game, Player seat) {
        double best = bestResearchable(game, seat)
                .map(alias -> value(game, seat, alias))
                .orElse(0.0);
        double holderReach = OpeningOutlook.gravityDriveGainAsTechnologyHolder(game, seat);
        if (holderReach <= openingReachValue(game, seat, GRAVITY_DRIVE)) return best;
        double drive = value(game, seat, GRAVITY_DRIVE) - openingReachValue(game, seat, GRAVITY_DRIVE) + holderReach;
        return Math.max(best, drive);
    }

    static double openingReachValue(Game game, Player seat, String alias) {
        if (!GRAVITY_DRIVE.equals(alias)) return 0;
        return OpeningOutlook.gain(game, seat, OpeningOutlook.Boost.GRAVITY_DRIVE);
    }

    static double custodiansRaceValue(Game game, Player seat, String alias) {
        if (!GRAVITY_DRIVE.equals(alias) || !CustodiansRace.open(game)) return 0;
        CustodiansRace.Snapshot race = CustodiansRace.of(game, seat);
        double withDrive =
                race.raceValue(seat, race.arrivalWith(seat, CustodiansRace.Drive.LIKELY), CustodiansRace.Order.UNKNOWN);
        double without =
                race.raceValue(seat, race.arrivalWith(seat, CustodiansRace.Drive.OWNED), CustodiansRace.Order.UNKNOWN);
        return GRAVITY_DRIVE_RACE_SHARE * Math.max(0, withDrive - without);
    }

    private static double statusPhaseShare(Game game, String alias) {
        if (!STATUS_PHASE_INCOME.contains(alias)) return 1;
        return Math.min(1, (double) GameHorizon.roundsLeft(game) / OPENING_STATUS_PHASES);
    }

    public static double heldValue(String alias) {
        TechnologyModel tech = Mapper.getTech(alias);
        return tech == null ? 0 : baseValue(tech);
    }

    public static int publicPointsCompletedBy(Game game, Player player, String alias) {
        TechnologyModel tech = Mapper.getTech(alias);
        if (tech == null) return 0;
        return unscoredPublicsWithAThreshold(game, player)
                .filter(id -> {
                    int threshold = ListPlayerInfoService.getObjectiveThreshold(id, game);
                    return progress(game, id, player, null) < threshold
                            && progress(game, id, player, tech) >= threshold;
                })
                .mapToInt(id -> Math.max(1, ObjectivePolicy.victoryPoints(id)))
                .max()
                .orElse(0);
    }

    public static int publicPointsOneTechShort(Game game, Player player) {
        return unscoredPublicsWithAThreshold(game, player)
                .filter(id -> {
                    int threshold = ListPlayerInfoService.getObjectiveThreshold(id, game);
                    return progress(game, id, player, null) < threshold
                            && techsStillNeeded(id, player, null, threshold) == 1;
                })
                .mapToInt(id -> Math.max(1, ObjectivePolicy.victoryPoints(id)))
                .max()
                .orElse(0);
    }

    private static Stream<String> unscoredPublicsWithAThreshold(Game game, Player player) {
        return game.getRevealedPublicObjectives().keySet().stream()
                .filter(id -> !ObjectivePolicy.hasScored(game, player, id))
                .filter(id -> ListPlayerInfoService.getObjectiveThreshold(id, game) > 0);
    }

    static double baseValue(TechnologyModel tech) {
        String alias = tech.getAlias();
        return isFactionTech(tech)
                ? FACTION_VALUE.getOrDefault(alias, FACTION_TECH_VALUE)
                : GENERIC_VALUE.getOrDefault(alias, DEFAULT_VALUE);
    }

    private static double steppingStoneValue(Game game, Player seat, TechnologyModel tech) {
        if (StrategyCardRules.cannotResearch(seat)) return 0;
        double best = 0;
        for (String alias : game.getTechnologyDeck()) {
            TechnologyModel next = Mapper.getTech(alias);
            if (next == null || next == tech || seat.hasTech(alias)) continue;
            if (isFactionTech(next) && !seat.getNotResearchedFactionTechs().contains(alias)) continue;
            if (missingPrerequisites(seat, next, null) != 1 || missingPrerequisites(seat, next, tech) != 0) continue;
            if (ListTechService.isTechResearchable(next, seat)) continue;
            best = Math.max(best, baseValue(next));
        }
        return STEPPING_STONE_SHARE * best;
    }

    static int missingPrerequisites(Player seat, TechnologyModel next, TechnologyModel adding) {
        return TechColours.missing(
                        seat,
                        next.getRequirements().orElse(""),
                        TechColours.owned(seat, adding),
                        BrotherOmar.skips(seat))
                .values()
                .stream()
                .mapToInt(Integer::intValue)
                .sum();
    }

    private static boolean isFactionTech(TechnologyModel tech) {
        return tech.getFaction().filter(faction -> !faction.isBlank()).isPresent();
    }

    private static double objectiveGain(Game game, Player seat, TechnologyModel tech) {
        double gain = 0;
        int laterResearches = researchesLeft(game) - 1;
        for (String objective : objectivesInPlay(game, seat)) {
            if (TechPath.follows(objective)) {
                gain += TechPath.gain(game, seat, objective, tech)
                        * Math.max(1, ObjectivePolicy.victoryPoints(objective));
                continue;
            }
            int threshold = ListPlayerInfoService.getObjectiveThreshold(objective, game);
            if (threshold <= 0) continue;
            int before = progress(game, objective, seat, null);
            if (before >= threshold) continue;
            int after = progress(game, objective, seat, tech);
            if (after <= before) continue;
            if (after < threshold && techsStillNeeded(objective, seat, tech, threshold) > laterResearches) continue;
            double points = Math.max(1, ObjectivePolicy.victoryPoints(objective));
            gain += after >= threshold ? points : points * PARTIAL_PROGRESS_SHARE * after / threshold;
        }
        return gain;
    }

    static int researchesLeft(Game game) {
        return Math.max(1, (int) Math.floor(GameHorizon.roundsLeft(game) * RESEARCHES_PER_ROUND));
    }

    static boolean withinReach(Game game, Player seat, String objective) {
        if (ObjectivePolicy.hasScored(game, seat, objective)) return false;
        int threshold = ListPlayerInfoService.getObjectiveThreshold(objective, game);
        return threshold <= 0 || techsStillNeeded(objective, seat, null, threshold) <= researchesLeft(game);
    }

    private static int techsStillNeeded(
            String objective, Player seat, @Nullable TechnologyModel adding, int threshold) {
        if (UNIT_UPGRADE_OBJECTIVES.contains(objective)) {
            boolean upgrade = adding != null && adding.isUnitUpgrade();
            return threshold - ButtonHelper.getNumberOfUnitUpgrades(seat) - (upgrade ? 1 : 0);
        }
        List<Integer> colours = TechnologyType.mainFour.stream()
                .map(type -> colourCount(seat, type, adding))
                .sorted(Comparator.reverseOrder())
                .toList();
        if (COLOUR_PAIR_OBJECTIVES.contains(objective)) {
            return colours.stream()
                    .limit(threshold)
                    .mapToInt(count -> Math.max(0, PAIR - count))
                    .sum();
        }
        return 0;
    }

    static List<String> objectivesInPlay(Game game, Player seat) {
        List<String> objectives = new ArrayList<>();
        for (String id : game.getRevealedPublicObjectives().keySet()) {
            if (!ObjectivePolicy.hasScored(game, seat, id)) objectives.add(id);
        }
        objectives.addAll(ImaginedTurn.unscoredSecrets(seat).keySet());
        return objectives;
    }

    private static int progress(Game game, String objective, Player seat, TechnologyModel adding) {
        if (PRODUCE_EN_MASSE.equals(objective)) {
            return adding != null && SPACE_DOCK_UPGRADE.equals(adding.getAlias())
                    ? MassProduction.bestWithDockUpgrade(game, seat)
                    : ButtonHelper.checkHighestProductionSystem(seat, game);
        }
        if (UNIT_UPGRADE_OBJECTIVES.contains(objective)) {
            return ButtonHelper.getNumberOfUnitUpgrades(seat) + (adding != null && adding.isUnitUpgrade() ? 1 : 0);
        }
        if (COLOUR_PAIR_OBJECTIVES.contains(objective)) {
            int pairs = 0;
            for (TechnologyType type : TechnologyType.mainFour) {
                if (colourCount(seat, type, adding) >= 2) pairs++;
            }
            return pairs;
        }
        return 0;
    }

    private static int colourCount(Player seat, TechnologyType type, TechnologyModel adding) {
        int count = ButtonHelper.getNumberOfCertainTypeOfTech(seat, type);
        return adding != null && adding.getTypes().contains(type) ? count + 1 : count;
    }
}
