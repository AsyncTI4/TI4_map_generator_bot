package ti4.ai.component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.ai.eval.BoardView;
import ti4.game.Player;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;
import ti4.model.UnitModel;

@UtilityClass
public class HitCost {

    private static final double SUSTAINED = 0.3;

    public static double ofLast(Player owner, UnitHolder space, int hits) {
        List<Double> costs = ascending(owner, space);
        return hits <= 0 || hits > costs.size() ? 0 : costs.get(hits - 1);
    }

    public static double ofAll(Player owner, UnitHolder space, int hits) {
        return ascending(owner, space).stream()
                .limit(Math.max(0, hits))
                .mapToDouble(Double::doubleValue)
                .sum();
    }

    private static List<Double> ascending(Player owner, UnitHolder space) {
        List<Double> costs = new ArrayList<>();
        BoardView.ships(space, owner).forEach((type, count) -> {
            costs.addAll(Collections.nCopies(count, Worth.unit(owner, type)));
            costs.addAll(Collections.nCopies(undamagedSustainers(owner, space, type, count), SUSTAINED));
        });
        Collections.sort(costs);
        return costs;
    }

    private static int undamagedSustainers(Player owner, UnitHolder space, UnitType type, int count) {
        boolean sustains =
                BoardView.model(owner, type).filter(UnitModel::getSustainDamage).isPresent();
        return sustains ? Math.max(0, count - space.getDamagedUnitCount(type, owner.getColorID())) : 0;
    }
}
