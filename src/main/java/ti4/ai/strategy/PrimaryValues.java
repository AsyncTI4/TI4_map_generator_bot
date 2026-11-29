package ti4.ai.strategy;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.StrategyCard;
import ti4.ai.strategy.CardPlan.Benefit;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class PrimaryValues {

    public static Map<Integer, Double> now(Game game, Player seat, Collection<Integer> initiatives) {
        PlanInputs in = PlanInputs.of(game, seat, PlanMoment.ACTION);
        Map<Integer, Double> values = new LinkedHashMap<>();
        for (int initiative : initiatives) {
            values.put(initiative, resolvedNow(in, initiative));
        }
        return values;
    }

    private static double resolvedNow(PlanInputs in, int initiative) {
        if (StrategyCard.of(in.game(), initiative) != StrategyCard.WARFARE) {
            return StrategyCardPlanner.plan(in, initiative).value();
        }
        return WarfareUses.resolvedNow(in, initiative).stream()
                .mapToDouble(Benefit::value)
                .sum();
    }
}
