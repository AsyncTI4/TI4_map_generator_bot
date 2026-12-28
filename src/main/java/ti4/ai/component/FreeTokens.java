package ti4.ai.component;

import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.nekro.CommandTokenPolicy;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;

@UtilityClass
public class FreeTokens {

    private static final String KEY = "freeTokens";
    private static final String FIELD = "~";
    private static final String GAIN = "increase_";
    private static final long WINDOW_MILLIS = 300_000L;
    private static final long CLOCK_SKEW_MILLIS = 5_000L;

    public static void expect(AiTurnContext context, int count) {
        expectSince(context, context.now(), count);
    }

    public static void expectSince(AiTurnContext context, long since, int count) {
        context.memory().put(KEY, since + FIELD + count);
    }

    public static Optional<AiDecision> next(AiTurnContext context) {
        Optional<String> request = context.memory().get(KEY);
        if (request.isEmpty()) return Optional.empty();
        long since = Long.parseLong(StringUtils.substringBefore(request.get(), FIELD));
        int wanted = Integer.parseInt(StringUtils.substringAfter(request.get(), FIELD));
        if (context.now() - since > WINDOW_MILLIS) {
            context.memory().remove(KEY);
            return Optional.empty();
        }
        for (AiPrompt prompt : Prompts.newestFirst(context.prompts())) {
            if (prompt.createdAtMillis() < since - CLOCK_SKEW_MILLIS || !prompt.hasHandlerPrefix(GAIN)) continue;
            if (CommandTokenPolicy.netGainSoFar(context.game(), context.seat()) < wanted) {
                Optional<PromptButton> grow =
                        prompt.enabledHandler(CommandTokenPolicy.poolToGrow(context.game(), context.seat()));
                if (grow.isPresent()) return Optional.of(AiDecision.press(prompt, grow.get(), "gain a command token"));
            }
            Optional<PromptButton> done =
                    prompt.firstEnabled(button -> button.handlerId().startsWith(ButtonChoice.DELETE)
                            && (button.isUnowned() || button.isOwnedBy(context.faction())));
            context.memory().remove(KEY);
            return done.map(button -> AiDecision.press(prompt, button, "finish gaining command tokens"));
        }
        return Optional.empty();
    }
}
