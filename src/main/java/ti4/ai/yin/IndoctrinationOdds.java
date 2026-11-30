package ti4.ai.yin;

import java.util.EnumMap;
import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class IndoctrinationOdds {

    public record Sides(Map<UnitType, Integer> attackers, Map<UnitType, Integer> defenders) {}

    public static Sides beforeGroundCombat(
            Game game,
            Player invader,
            Planet planet,
            Map<UnitType, Integer> attackers,
            Map<UnitType, Integer> defenders,
            int bombardmentHits) {
        Sides unchanged = new Sides(attackers, defenders);
        if (defenders.getOrDefault(UnitType.Infantry, 0) <= bombardmentHits) return unchanged;
        if (!indoctrinates(game, invader, planet)) return unchanged;
        Map<UnitType, Integer> left = new EnumMap<>(UnitType.class);
        left.putAll(defenders);
        left.merge(UnitType.Infantry, -1, Integer::sum);
        left.values().removeIf(count -> count <= 0);
        Map<UnitType, Integer> joined = new EnumMap<>(UnitType.class);
        joined.putAll(attackers);
        joined.merge(IndoctrinationBudget.replacement(game, invader), 1, Integer::sum);
        return new Sides(joined, left);
    }

    private static boolean indoctrinates(Game game, Player invader, Planet planet) {
        if (!invader.hasAbility(IndoctrinationRules.ABILITY)) return false;
        if (!AiExperiments.enabled(invader, Experiment.YIN_STYX)) return false;
        int influence = IndoctrinationBudget.cost(game, invader);
        return IndoctrinationRules.payment(game, invader, planet.getName(), influence)
                .isPresent();
    }
}
