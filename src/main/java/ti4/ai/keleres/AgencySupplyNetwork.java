package ti4.ai.keleres;

import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.ProductionPrompts;
import ti4.ai.component.Worth;
import ti4.ai.eval.CommanderGoals;
import ti4.ai.tactical.ProductionPlanner;

@UtilityClass
public class AgencySupplyNetwork {

    private static final String TECHNOLOGY = "asn";
    private static final String KEY = "agencySupplyNetwork|";

    static List<ButtonChoice> choices() {
        return List.of(ButtonChoice.of("produce elsewhere with Agency Supply Network", "asnStep2_")
                .when(context -> context.seat().hasTech(TECHNOLOGY))
                .scoredBy(AgencySupplyNetwork::productionValue)
                .otherwise(ButtonChoice.DELETE)
                .then((context, argument) -> context.memory().put(key(context), argument)));
    }

    public static Optional<AiDecision> produce(AiTurnContext context) {
        Optional<String> chosen = context.memory().get(key(context));
        if (chosen.isEmpty()) return Optional.empty();
        List<String> placeAndSource = Worth.tokens(chosen.get());
        String position = placeAndSource.getFirst();
        if (position.equals(context.game().getActiveSystem())) return Optional.empty();
        return ProductionPrompts.nextAt(context, placeAndSource.getLast(), position);
    }

    private static double productionValue(AiTurnContext context, String argument) {
        String position = Worth.tokens(argument).getFirst();
        if (!CommanderGoals.on(context.seat()) || position.equals(context.game().getActiveSystem())) return 0;
        return Worth.tile(context.game(), position)
                .map(tile -> ProductionPlanner.plan(context.game(), context.seat(), tile)
                        .value())
                .orElse(0.0);
    }

    private static String key(AiTurnContext context) {
        return KEY + context.turnKey();
    }
}
