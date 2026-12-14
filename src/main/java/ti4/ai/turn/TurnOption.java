package ti4.ai.turn;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.perception.AiPrompt;

public record TurnOption(
        TurnKind kind,
        String name,
        double gain,
        double spend,
        boolean must,
        BiFunction<AiTurnContext, List<AiPrompt>, Optional<AiDecision>> take) {

    public static final Comparator<TurnOption> BEST_FIRST = Comparator.comparing(TurnOption::must)
            .reversed()
            .thenComparing(Comparator.comparingDouble(TurnOption::key).reversed())
            .thenComparing(TurnOption::kind)
            .thenComparing(TurnOption::name);

    public double key() {
        return gain - spend;
    }

    public String describe() {
        return String.format("%s %s %.1f (%.1f - %.1f)", kind.name().toLowerCase(), name, key(), gain, spend);
    }
}
