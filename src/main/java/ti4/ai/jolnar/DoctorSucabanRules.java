package ti4.ai.jolnar;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.scoring.PaymentRules;

@UtilityClass
public class DoctorSucabanRules {

    static final String USE_AGENT = "exhaustAgent_" + DoctorSucaban.AGENT;
    static final String REMOVAL_PREFIX = "jolNarAgentRemoval_";
    static final String DONE = "deleteButtons";
    private static final String KEY = "doctorSucaban|";
    private static final String FIELD = "~";
    private static final String ITEM = ";";
    private static final String PLANNED = "planned";
    private static final String OPENED = "opened";
    private static final long WINDOW_MILLIS = 10 * 60_000L;
    private static final long CLOCK_SKEW_MILLIS = 5_000L;

    private record State(String stage, long since, List<String> removals) {

        String encode() {
            return String.join(FIELD, stage, String.valueOf(since), String.join(ITEM, removals));
        }

        static Optional<State> decode(String encoded) {
            String[] fields = StringUtils.splitPreserveAllTokens(encoded, FIELD);
            if (fields == null || fields.length != 3 || !StringUtils.isNumeric(fields[1])) return Optional.empty();
            return Optional.of(
                    new State(fields[0], Long.parseLong(fields[1]), List.of(StringUtils.split(fields[2], ITEM))));
        }
    }

    public static void expect(AiTurnContext context, List<DoctorSucaban.Removal> removals) {
        if (removals.isEmpty()) {
            context.memory().remove(key(context));
            return;
        }
        List<String> suffixes =
                removals.stream().map(DoctorSucaban.Removal::handlerSuffix).toList();
        context.memory().put(key(context), new State(PLANNED, context.now(), suffixes).encode());
    }

    public static Optional<AiDecision> next(AiTurnContext context) {
        Optional<State> state = context.memory().get(key(context)).flatMap(State::decode);
        if (state.isEmpty()) return Optional.empty();
        if (context.now() - state.get().since() > WINDOW_MILLIS) {
            context.memory().remove(key(context));
            return Optional.empty();
        }
        List<AiPrompt> fresh = Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.createdAtMillis() >= state.get().since() - CLOCK_SKEW_MILLIS)
                .toList();
        return PLANNED.equals(state.get().stage())
                ? exhaust(context, state.get(), fresh)
                : remove(context, state.get(), fresh);
    }

    private static Optional<AiDecision> exhaust(AiTurnContext context, State state, List<AiPrompt> fresh) {
        if (!context.seat().hasUnexhaustedLeader(DoctorSucaban.AGENT)) {
            context.memory().remove(key(context));
            return Optional.empty();
        }
        for (AiPrompt prompt : fresh) {
            if (!isResearchPayment(prompt)) continue;
            Optional<PromptButton> use = prompt.firstEnabled(
                    button -> button.isOwnedBy(context.faction()) && USE_AGENT.equals(button.handlerId()));
            if (use.isEmpty()) continue;
            context.memory().put(key(context), new State(OPENED, state.since(), state.removals()).encode());
            return Optional.of(AiDecision.press(
                    prompt,
                    use.get(),
                    "exhaust Doctor Sucaban to pay " + state.removals().size()
                            + " of the research cost with spare infantry"));
        }
        return Optional.empty();
    }

    private static Optional<AiDecision> remove(AiTurnContext context, State state, List<AiPrompt> fresh) {
        for (AiPrompt prompt : fresh) {
            if (prompt.firstEnabled(button -> isRemoval(context, button)).isEmpty()) continue;
            List<String> left = new ArrayList<>(state.removals());
            while (!left.isEmpty()) {
                String suffix = left.removeFirst();
                Optional<PromptButton> removal = prompt.firstEnabled(
                        button -> isRemoval(context, button) && (REMOVAL_PREFIX + suffix).equals(button.handlerId()));
                if (removal.isEmpty()) continue;
                context.memory().put(key(context), new State(OPENED, state.since(), left).encode());
                return Optional.of(
                        AiDecision.press(prompt, removal.get(), "remove a spare infantry for Doctor Sucaban"));
            }
            context.memory().remove(key(context));
            return prompt.firstEnabled(button -> button.isOwnedBy(context.faction()) && DONE.equals(button.handlerId()))
                    .map(done -> AiDecision.press(prompt, done, "finish removing infantry for Doctor Sucaban"));
        }
        return Optional.empty();
    }

    private static boolean isRemoval(AiTurnContext context, PromptButton button) {
        return button.isOwnedBy(context.faction()) && button.handlerId().startsWith(REMOVAL_PREFIX);
    }

    private static boolean isResearchPayment(AiPrompt prompt) {
        return prompt.firstEnabled(
                        button -> button.isUnowned() && PaymentRules.TECHNOLOGY_DONE.equals(button.handlerId()))
                .isPresent();
    }

    private static String key(AiTurnContext context) {
        return KEY + context.game().getRound();
    }
}
