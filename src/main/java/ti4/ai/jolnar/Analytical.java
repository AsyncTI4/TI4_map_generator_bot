package ti4.ai.jolnar;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.game.Player;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;

@UtilityClass
public class Analytical {

    static final String ABILITY = "analytical";

    public static boolean waivesOne(Player seat, TechnologyModel tech) {
        return seat.hasAbility(ABILITY) && AiExperiments.auditFixes(seat) && !tech.isUnitUpgrade();
    }

    public static Map<TechnologyType, Integer> afterWaiver(
            Player seat, TechnologyModel tech, Map<TechnologyType, Integer> missing) {
        if (missing.isEmpty() || !waivesOne(seat, tech)) return missing;
        Map<TechnologyType, Integer> left = new EnumMap<>(TechnologyType.class);
        left.putAll(missing);
        TechnologyType waived = left.entrySet().stream()
                .max(Comparator.comparingInt(Map.Entry<TechnologyType, Integer>::getValue))
                .map(Map.Entry::getKey)
                .orElseThrow();
        if (left.merge(waived, -1, Integer::sum) <= 0) left.remove(waived);
        return left;
    }
}
