package ti4.ai.component;

import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.AiPrompt.PromptSource;
import ti4.ai.perception.PromptButton;

@UtilityClass
public class ChoiceRules {

    private static final long FRESH_MILLIS = 600_000L;
    private static final String KEY = "choice|";

    private record Scored(PromptButton button, double score) {}

    public static Optional<AiDecision> next(AiTurnContext context, List<ButtonChoice> choices) {
        List<ButtonChoice> open =
                choices.stream().filter(choice -> choice.gate().test(context)).toList();
        if (open.isEmpty()) return Optional.empty();
        for (AiPrompt prompt : Prompts.newestFirst(context.prompts())) {
            for (ButtonChoice choice : open) {
                if (!isFresh(context, prompt, choice)) continue;
                Optional<AiDecision> answer = answer(context, prompt, choice);
                if (answer.isPresent()) return answer;
            }
        }
        return Optional.empty();
    }

    private static boolean isFresh(AiTurnContext context, AiPrompt prompt, ButtonChoice choice) {
        if (context.now() - prompt.createdAtMillis() <= FRESH_MILLIS) return true;
        return (choice.lasting() || prompt.source() == PromptSource.COMBAT_THREAD)
                && prompt.createdAtMillis() >= Prompts.turnStart(context);
    }

    private static Optional<AiDecision> answer(AiTurnContext context, AiPrompt prompt, ButtonChoice choice) {
        List<PromptButton> candidates = prompt.enabledButtons().stream()
                .filter(button ->
                        choice.covers(button.handlerId()) && (choice.open() || isForSeat(context, prompt, button)))
                .filter(button -> choice.sameAgain() || !context.alreadyPressed(prompt, button))
                .toList();
        String key = KEY + choice.prefixes().getFirst() + "|" + prompt.key();
        int pressed = context.memory().get(key).map(Integer::parseInt).orElse(0);
        if (candidates.isEmpty() || pressed >= choice.presses()) return Optional.empty();
        Optional<Scored> best = best(context, choice, candidates);
        if (best.isPresent()) {
            context.memory().put(key, String.valueOf(pressed + 1));
            choice.effect()
                    .accept(context, choice.argumentOf(best.get().button().handlerId()));
            return Optional.of(AiDecision.press(prompt, best.get().button(), choice.reason()));
        }
        return decline(context, prompt, choice, key);
    }

    private static Optional<Scored> best(AiTurnContext context, ButtonChoice choice, List<PromptButton> candidates) {
        Scored best = null;
        for (PromptButton button : candidates) {
            double score = choice.scoreOf(context, button.handlerId());
            if (score > 0 && (best == null || score > best.score())) best = new Scored(button, score);
        }
        return Optional.ofNullable(best);
    }

    private static Optional<AiDecision> decline(
            AiTurnContext context, AiPrompt prompt, ButtonChoice choice, String key) {
        if (choice.decline() == null) return Optional.empty();
        Optional<PromptButton> decline =
                prompt.firstEnabled(button -> button.handlerId().startsWith(choice.decline())
                        && (button.isUnowned() || button.isOwnedBy(context.faction()))
                        && !context.alreadyPressed(prompt, button));
        decline.ifPresent(ignored -> context.memory().put(key, String.valueOf(choice.presses())));
        return decline.map(button -> AiDecision.press(prompt, button, "decline: " + choice.reason()));
    }

    private static boolean isForSeat(AiTurnContext context, AiPrompt prompt, PromptButton button) {
        if (button.isOwnedBy(context.faction())) return true;
        return button.isUnowned()
                && (prompt.isHidden() || context.isActivePlayer() || Prompts.mentions(prompt, context.seat()));
    }
}
