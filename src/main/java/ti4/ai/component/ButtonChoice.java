package ti4.ai.component;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleBiFunction;
import javax.annotation.Nullable;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiTurnContext;

public record ButtonChoice(
        String reason,
        List<String> prefixes,
        Predicate<AiTurnContext> gate,
        ToDoubleBiFunction<AiTurnContext, String> score,
        @Nullable String decline,
        int presses,
        boolean open,
        boolean sameAgain,
        boolean lasting,
        BiConsumer<AiTurnContext, String> effect) {

    public static final String DELETE = "deleteButtons";
    private static final int UNLIMITED = 99;

    public static ButtonChoice of(String reason, String... prefixes) {
        return new ButtonChoice(
                reason,
                List.of(prefixes),
                context -> true,
                (context, argument) -> 1,
                null,
                1,
                false,
                false,
                false,
                (context, argument) -> {});
    }

    public ButtonChoice when(Predicate<AiTurnContext> condition) {
        return new ButtonChoice(
                reason, prefixes, gate.and(condition), score, decline, presses, open, sameAgain, lasting, effect);
    }

    public ButtonChoice scoredBy(ToDoubleBiFunction<AiTurnContext, String> value) {
        return new ButtonChoice(reason, prefixes, gate, value, decline, presses, open, sameAgain, lasting, effect);
    }

    public ButtonChoice otherwise(String declineHandler) {
        return new ButtonChoice(
                reason, prefixes, gate, score, declineHandler, presses, open, sameAgain, lasting, effect);
    }

    public ButtonChoice upTo(int count) {
        return new ButtonChoice(reason, prefixes, gate, score, decline, count, open, sameAgain, lasting, effect);
    }

    public ButtonChoice repeated() {
        return upTo(UNLIMITED);
    }

    public ButtonChoice openToAnyone() {
        return new ButtonChoice(reason, prefixes, gate, score, decline, presses, true, sameAgain, lasting, effect);
    }

    public ButtonChoice sameButtonAgain() {
        return new ButtonChoice(reason, prefixes, gate, score, decline, UNLIMITED, open, true, lasting, effect);
    }

    public ButtonChoice wholeTurn() {
        return new ButtonChoice(reason, prefixes, gate, score, decline, presses, open, sameAgain, true, effect);
    }

    public ButtonChoice then(BiConsumer<AiTurnContext, String> followUp) {
        return new ButtonChoice(reason, prefixes, gate, score, decline, presses, open, sameAgain, lasting, followUp);
    }

    boolean covers(String handler) {
        return prefixes.stream().anyMatch(handler::startsWith);
    }

    String argumentOf(String handler) {
        return prefixes.stream()
                .filter(handler::startsWith)
                .findFirst()
                .map(prefix -> StringUtils.removeStart(handler, prefix))
                .orElse("");
    }

    double scoreOf(AiTurnContext context, String handler) {
        return prefixes.stream()
                .filter(handler::startsWith)
                .findFirst()
                .map(prefix -> score.applyAsDouble(context, StringUtils.removeStart(handler, prefix)))
                .orElse(0.0);
    }
}
