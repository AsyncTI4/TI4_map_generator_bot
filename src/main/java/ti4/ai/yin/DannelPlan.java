package ti4.ai.yin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.brain.StrategyCard;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.FracturePrize;
import ti4.ai.eval.GameHorizon;
import ti4.ai.eval.MecatolStake;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.scoring.ScoringReserve;
import ti4.ai.scoring.ScoringStakes;
import ti4.ai.scoring.WinOdds;
import ti4.ai.tactical.CombatForecast;
import ti4.ai.turn.TurnActionChooser;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitType;
import ti4.service.combat.StartCombatService;

@UtilityClass
public class DannelPlan {

    static final String HERO = "yinhero";
    static final String UNOWNED = "unowned";
    static final int MAX_INFANTRY = 3;
    static final double VP = ObjectiveValue.VICTORY_POINT_VALUE;
    static final double HERO_VALUE = 0.25 * VP;
    static final double POINT_PLAY = VP;
    static final double FLEET_LOGISTICS_BONUS = 0.25 * VP;
    static final String FLEET_LOGISTICS = "fl";
    static final String OVERRULE = "overrule";
    private static final String DMZ = "dmz";
    private static final String MALLICE = "mallice";

    public record Landing(String planet, String owner, int infantry, double value) {}

    public record Plan(List<Landing> landings, double gain, double hold) {

        public double net() {
            return gain - hold;
        }
    }

    private record Candidate(Planet planet, Tile tile, String owner, double stake) {

        boolean pointPlay() {
            return stake >= POINT_PLAY;
        }
    }

    public static Optional<Plan> best(Game game, Player seat) {
        if (!seat.hasLeaderUnlocked(HERO)) return Optional.empty();
        if (!AiExperiments.auditFixes(seat)) return bestBeforeAudit(game, seat);
        int slots = Math.min(MAX_INFANTRY, landingSlots(game, seat));
        if (slots == 0) return Optional.empty();
        int budget = MAX_INFANTRY;
        double[][] value = new double[budget + 1][slots + 1];
        List<List<List<Landing>>> picks = new ArrayList<>();
        for (int room = 0; room <= budget; room++) {
            List<List<Landing>> row = new ArrayList<>();
            for (int used = 0; used <= slots; used++) row.add(List.of());
            picks.add(row);
        }
        List<Candidate> candidates = candidates(game, seat);
        List<Candidate> converted = converted(game, seat, candidates);
        for (Candidate candidate : candidates) {
            Optional<UnitType> conversion = converted.contains(candidate)
                    ? Optional.of(IndoctrinationBudget.replacement(game, seat))
                    : Optional.empty();
            List<Landing> options = landingOptions(game, seat, candidate, conversion, budget);
            for (int room = budget; room >= 1; room--) {
                for (int used = slots; used >= 1; used--) {
                    for (Landing option : options) {
                        if (option.infantry() > room) continue;
                        double total = value[room - option.infantry()][used - 1] + option.value();
                        if (total <= value[room][used]) continue;
                        value[room][used] = total;
                        List<Landing> chosen = new ArrayList<>(
                                picks.get(room - option.infantry()).get(used - 1));
                        chosen.add(option);
                        picks.get(room).set(used, chosen);
                    }
                }
            }
        }
        List<Landing> chosen = picks.get(budget).get(slots);
        if (chosen.isEmpty()) return Optional.empty();
        boolean pointPlay = chosen.stream().anyMatch(landing -> landing.value() >= POINT_PLAY * WinOdds.MAJORITY);
        return Optional.of(new Plan(chosen, value[budget][slots], holdValue(game, pointPlay)));
    }

    public static double styxLandingWin(Game game, Player seat) {
        if (!seat.hasLeaderUnlocked(HERO) || seat.getPlanets().contains(FracturePrize.STYX)) return 0;
        Tile tile = game.getTileFromPlanet(FracturePrize.STYX);
        if (tile == null || !(tile.getUnitHolders().get(FracturePrize.STYX) instanceof Planet styx)) return 0;
        if (!invadable(game, seat, styx)) return 0;
        int infantry = styxInfantry(game, seat);
        if (infantry == 0) return 0;
        Optional<UnitType> conversion =
                DannelReserve.enemyInfantryOn(game, seat, styx) && IndoctrinationBudget.conversions(game, seat) > 0
                        ? Optional.of(IndoctrinationBudget.replacement(game, seat))
                        : Optional.empty();
        return CombatForecast.landingWinWithConversion(
                game,
                seat,
                tile.getPosition(),
                FracturePrize.STYX,
                Map.of(UnitType.Infantry, infantry),
                false,
                conversion);
    }

    private static int styxInfantry(Game game, Player seat) {
        if (!AiExperiments.auditFixes(seat)) return Math.min(MAX_INFANTRY, infantryInReinforcements(game, seat));
        return landingSlots(game, seat) == 0 ? 0 : MAX_INFANTRY;
    }

    private static Optional<Plan> bestBeforeAudit(Game game, Player seat) {
        int budget = Math.min(MAX_INFANTRY, infantryInReinforcements(game, seat));
        if (budget == 0) return Optional.empty();
        double[] value = new double[budget + 1];
        List<List<Landing>> picks = new ArrayList<>();
        for (int i = 0; i <= budget; i++) picks.add(List.of());
        List<Candidate> candidates = candidates(game, seat);
        List<Candidate> converted = candidates.stream()
                .filter(Candidate::pointPlay)
                .sorted(Comparator.comparingDouble(Candidate::stake).reversed())
                .limit(IndoctrinationBudget.conversions(game, seat))
                .toList();
        for (Candidate candidate : candidates) {
            Optional<UnitType> conversion = converted.contains(candidate)
                    ? Optional.of(IndoctrinationBudget.replacement(game, seat))
                    : Optional.empty();
            List<Landing> options = landingOptions(game, seat, candidate, conversion, budget);
            for (int room = budget; room >= 1; room--) {
                for (Landing option : options) {
                    if (option.infantry() > room) continue;
                    double total = value[room - option.infantry()] + option.value();
                    if (total <= value[room]) continue;
                    value[room] = total;
                    List<Landing> chosen = new ArrayList<>(picks.get(room - option.infantry()));
                    chosen.add(option);
                    picks.set(room, chosen);
                }
            }
        }
        List<Landing> chosen = picks.get(budget);
        if (chosen.isEmpty()) return Optional.empty();
        boolean pointPlay = chosen.stream().anyMatch(landing -> landing.value() >= POINT_PLAY * WinOdds.MAJORITY);
        return Optional.of(new Plan(chosen, value[budget], holdValueBeforeAudit(game, pointPlay)));
    }

    private static List<Landing> landingOptions(
            Game game, Player seat, Candidate candidate, Optional<UnitType> conversion, int budget) {
        List<Landing> options = new ArrayList<>();
        for (int infantry = 1; infantry <= budget; infantry++) {
            double win = CombatForecast.landingWinWithConversion(
                    game,
                    seat,
                    candidate.tile().getPosition(),
                    candidate.planet().getName(),
                    Map.of(UnitType.Infantry, infantry),
                    false,
                    conversion);
            options.add(
                    new Landing(candidate.planet().getName(), candidate.owner(), infantry, win * candidate.stake()));
            if (win >= 1) break;
        }
        return options;
    }

    static double holdValueBeforeAudit(Game game, boolean pointPlay) {
        return GameHorizon.roundsLeft(game) > 1 && !pointPlay ? HERO_VALUE : 0;
    }

    static int infantryInReinforcements(Game game, Player seat) {
        int cap = seat.getUnitCap(UnitType.Infantry.getValue());
        if (cap <= 0) return MAX_INFANTRY;
        return Math.max(0, cap - ButtonHelper.getNumberOfUnitsOnTheBoard(game, seat, UnitType.Infantry.getValue()));
    }

    private static List<Candidate> converted(Game game, Player seat, List<Candidate> candidates) {
        return candidates.stream()
                .filter(Candidate::pointPlay)
                .filter(candidate -> DannelReserve.enemyInfantryOn(game, seat, candidate.planet()))
                .sorted(Comparator.comparingDouble(Candidate::stake).reversed())
                .limit(IndoctrinationBudget.conversions(game, seat))
                .toList();
    }

    static double holdValue(Game game, boolean pointPlay) {
        if (pointPlay || GameHorizon.endInSight(game)) return 0;
        return GameHorizon.roundsLeft(game) > 1 ? HERO_VALUE : 0;
    }

    static int landingSlots(Game game, Player seat) {
        int cap = seat.getUnitCap(UnitType.Infantry.getValue());
        if (cap <= 0) return MAX_INFANTRY;
        long occupied = game.getTileMap().values().stream()
                .flatMap(tile -> tile.getUnitHolders().values().stream())
                .filter(holder -> BoardView.count(holder, seat, UnitType.Infantry) > 0)
                .count();
        return (int) Math.max(0, cap - occupied);
    }

    private static List<Candidate> candidates(Game game, Player seat) {
        ObjectiveValue own = new ObjectiveValue(game, seat);
        Map<Player, ObjectiveValue> rivals = new HashMap<>();
        boolean custodiansPayable = ScoringReserve.planForCustodians(game, seat).isPresent();
        List<Candidate> candidates = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.isHomeSystem(game)) continue;
            for (Planet planet : tile.getPlanetUnitHolders()) {
                String name = planet.getName();
                if (!invadable(game, seat, planet)) continue;
                if (BoardView.hasCustodians(planet) && !custodiansPayable) continue;
                Optional<Player> holder = holder(game, name);
                if (holder.filter(found -> found == seat).isPresent()) continue;
                double stake = BoardView.planetValue(planet)
                        + Math.max(0, own.gain(own.before().withPlanet(name)))
                        + holder.map(found -> denial(game, rivals, found, name)).orElse(0.0)
                        + fracture(game, seat, planet, holder)
                        + mecatol(game, seat, planet);
                String owner = holder.map(Player::getFaction).orElse(UNOWNED);
                candidates.add(new Candidate(planet, tile, owner, stake));
            }
        }
        return candidates;
    }

    private static boolean invadable(Game game, Player seat, Planet planet) {
        if (planet.isSpaceStation(game) || planet.getName().toLowerCase().contains(MALLICE)) return false;
        if (planet.getTokenList().stream().anyMatch(token -> token.toLowerCase().contains(DMZ))) return false;
        if (BoardView.enemyGroundForcesOn(game, seat, planet)) return true;
        if (!BoardView.enemyStructuresOn(game, seat, planet)) return true;
        return AiExperiments.enabled(seat, AiExperiments.Experiment.DANNEL_STRUCTURE_LANDINGS)
                && onlyIdleStructures(game, seat, planet);
    }

    private static boolean onlyIdleStructures(Game game, Player seat, Planet planet) {
        return game.getRealPlayersNNeutral().stream()
                .filter(other -> other != seat && hasStructures(planet, other))
                .allMatch(other -> StartCombatService.onlyStructuresLeft(other, planet));
    }

    private static boolean hasStructures(Planet planet, Player player) {
        return BoardView.count(planet, player, UnitType.Pds) > 0
                || BoardView.count(planet, player, UnitType.Spacedock) > 0;
    }

    private static Optional<Player> holder(Game game, String planet) {
        return game.getRealPlayersNNeutral().stream()
                .filter(player -> player.getPlanets().contains(planet))
                .findFirst();
    }

    private static double denial(Game game, Map<Player, ObjectiveValue> rivals, Player holder, String planet) {
        if (holder.isNeutral()) return 0;
        ObjectiveValue theirs = rivals.computeIfAbsent(holder, found -> ObjectiveValue.publicOnly(game, found));
        return Math.clamp(-theirs.gain(theirs.before().withoutPlanet(planet)), 0, VP);
    }

    private static double fracture(Game game, Player seat, Planet planet, Optional<Player> holder) {
        if (!FracturePrize.isFracturePlanet(planet)) return 0;
        Optional<Player> rival = holder.filter(found -> !found.isNeutral());
        double relic = rival.isPresent() ? 0 : FracturePrize.relic(game, seat, planet);
        if (!pointStakes(seat)) return relic + FracturePrize.point(planet);
        double rivalPoint = FracturePrize.isStyx(planet)
                ? rival.map(found -> ScoringStakes.rivalPointStake(game, found, 1))
                        .orElse(0.0)
                : 0;
        return relic + FracturePrize.point(game, seat, planet) + rivalPoint;
    }

    private static double mecatol(Game game, Player seat, Planet planet) {
        if (!game.mecatols().contains(planet.getName())) return 0;
        double custodians = BoardView.hasCustodians(planet) ? ownPoint(game, seat) : 0;
        double imperial = imperialPoint(game, seat);
        if (imperial > 0) imperial += ownPoint(game, seat) - VP;
        return MecatolStake.holdValue(game, seat) + custodians + imperial;
    }

    private static boolean pointStakes(Player seat) {
        return AiExperiments.enabled(seat, AiExperiments.Experiment.DANNEL_POINT_STAKES);
    }

    private static double ownPoint(Game game, Player seat) {
        if (!pointStakes(seat) || game.getVp() <= 0) return VP;
        boolean wins = seat.getTotalVictoryPoints() + 1 >= game.getVp();
        return wins ? ScoringStakes.scoreValue(game, seat, 1) : VP;
    }

    static double imperialPoint(Game game, Player seat) {
        boolean imperial = seat.getSCs().stream()
                .anyMatch(initiative -> StrategyCard.of(game, initiative) == StrategyCard.IMPERIAL
                        && !game.getPlayedSCs().contains(initiative));
        boolean overrule = seat.getActionCards().keySet().stream().anyMatch(id -> id.startsWith(OVERRULE));
        if (!imperial && !overrule) return 0;
        return VP
                + (seat.hasTech(FLEET_LOGISTICS) && !TurnActionChooser.skipsSecondActions(seat)
                        ? FLEET_LOGISTICS_BONUS
                        : 0);
    }
}
