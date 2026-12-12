package ti4.ai.yin;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.brain.DecisionMemo;
import ti4.ai.eval.PlanetStake;
import ti4.ai.eval.ValueScale;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;
import ti4.model.UnitModel;

@UtilityClass
public class IndoctrinationOdds {

    public record Sides(Map<UnitType, Integer> attackers, Map<UnitType, Integer> defenders) {}

    public record Offer(UnitType replacement, double fixedNet, double planetStake) {

        public Optional<Sides> apply(
                Map<UnitType, Integer> attackers, Map<UnitType, Integer> defenders, int bombardmentHits) {
            if (defenders.getOrDefault(UnitType.Infantry, 0) <= bombardmentHits) return Optional.empty();
            Map<UnitType, Integer> left = new EnumMap<>(UnitType.class);
            left.putAll(defenders);
            left.merge(UnitType.Infantry, -1, Integer::sum);
            left.values().removeIf(count -> count <= 0);
            Map<UnitType, Integer> joined = new EnumMap<>(UnitType.class);
            joined.putAll(attackers);
            joined.merge(replacement, 1, Integer::sum);
            return Optional.of(new Sides(joined, left));
        }

        public boolean worth(double winSwing, double fightStake, double costSwing) {
            return winSwing * (fightStake + planetStake) + costSwing + fixedNet >= IndoctrinationRules.MIN_NET;
        }
    }

    public static Optional<Offer> offer(Game game, Player invader, Player defender, Planet planet) {
        if (!invader.hasAbility(IndoctrinationRules.ABILITY)) return Optional.empty();
        if (!AiExperiments.enabled(invader, Experiment.YIN_STYX)) return Optional.empty();
        return DecisionMemo.remember(
                () -> computeOffer(game, invader, defender, planet),
                "indoctrination.offer",
                game,
                invader,
                defender.getFaction(),
                planet.getName(),
                spendState(invader));
    }

    private static Optional<Offer> computeOffer(Game game, Player invader, Player defender, Planet planet) {
        UnitType replacement = IndoctrinationBudget.replacement(game, invader);
        int influence = IndoctrinationBudget.cost(game, invader);
        UnitModel unit = invader.getUnitByType(replacement);
        if (unit == null) return Optional.empty();
        if (IndoctrinationRules.payment(game, invader, planet.getName(), influence)
                .isEmpty()) return Optional.empty();
        double immediate = unit.getCost() + unitCost(defender, UnitType.Infantry);
        double fixedNet = immediate + BrotherOmar.unlockBonus(invader) - influence * ValueScale.INFLUENCE;
        return Optional.of(new Offer(replacement, fixedNet, PlanetStake.of(game, invader, planet)));
    }

    private static double unitCost(Player player, UnitType type) {
        UnitModel unit = player.getUnitByType(type);
        return unit == null ? 0 : unit.getCost();
    }

    private static List<Object> spendState(Player seat) {
        return List.of(seat.getTg(), List.copyOf(seat.getPlanets()), List.copyOf(seat.getExhaustedPlanets()));
    }
}
