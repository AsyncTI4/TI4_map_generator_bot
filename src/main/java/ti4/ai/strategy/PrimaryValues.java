package ti4.ai.strategy;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class PrimaryValues {

    public static Map<Integer, Double> now(Game game, Player seat, Collection<Integer> initiatives) {
        PlanInputs in = PlanInputs.of(game, seat, PlanMoment.ACTION);
        Map<Integer, Double> values = new LinkedHashMap<>();
        for (int initiative : initiatives) {
            values.put(initiative, StrategyCardPlanner.plan(in, initiative).value());
        }
        return values;
    }
}
