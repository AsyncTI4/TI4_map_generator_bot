package ti4.ai.nomad;

import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;

@UtilityClass
class FieldMarshalMercer {

    static final double MIN_GAIN = 0.4;
    private static final String AGENT = "nomadagentmercer";
    private static final int MOST_MOVED = 2;

    static List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("reinforce the planet with Field Marshal Mercer", "exhaustAgent_nomadagentmercer_")
                        .when(Common.leader(AGENT))
                        .scoredBy(FieldMarshalMercer::bestArrival),
                ButtonChoice.of("move a spare ground force", "mercerMove_")
                        .scoredBy(FieldMarshalMercer::moveValue)
                        .sameButtonAgain()
                        .upTo(MOST_MOVED)
                        .otherwise(ButtonChoice.DELETE));
    }

    private static double bestArrival(AiTurnContext context, String argument) {
        String destination = argument.split("_", 2)[1];
        return Worth.ownTiles(context.game(), context.seat()).stream()
                .flatMap(tile -> tile.getPlanetUnitHolders().stream())
                .filter(planet -> !planet.getName().equals(destination))
                .mapToDouble(planet -> Math.max(
                        gain(context, destination, planet, UnitType.Infantry),
                        gain(context, destination, planet, UnitType.Mech)))
                .max()
                .orElse(0);
    }

    private static double moveValue(AiTurnContext context, String argument) {
        String[] parts = argument.split("_");
        Tile origin = context.game().getTileByPosition(parts[1]);
        UnitHolder holder = origin == null ? null : origin.getUnitHolders().get(parts[2]);
        if (holder == null) return 0;
        Optional<UnitType> type = Worth.unitType(parts[3]);
        return type.map(moved -> gain(context, parts[0], holder, moved)).orElse(0.0);
    }

    static double gain(AiTurnContext context, String destination, UnitHolder origin, UnitType type) {
        if (BoardView.SPACE.equals(origin.getName())
                || BoardView.count(origin, context.seat(), type) == 0
                || BoardView.groundForces(origin, context.seat()) < 2) {
            return 0;
        }
        String unit = type == UnitType.Mech ? "mech_" : "infantry_";
        double gain =
                Common.groundDrop(context, unit + destination) - Common.groundDrop(context, unit + origin.getName());
        return gain >= MIN_GAIN ? gain : 0;
    }
}
