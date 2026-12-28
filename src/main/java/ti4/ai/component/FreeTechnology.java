package ti4.ai.component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.strategy.ResearchPolicy;
import ti4.game.Player;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;

@UtilityClass
public class FreeTechnology {

    private static final String KEY = "freeTechnology";
    private static final String FIELD = "~";
    private static final String GET_TECH = "getTech_";
    private static final String TECH_TYPE = "getAllTechOfType_";
    private static final long WINDOW_MILLIS = 600_000L;
    private static final long CLOCK_SKEW_MILLIS = 5_000L;

    private record Request(long since, int left, boolean basic) {

        String encode() {
            return since + FIELD + left + FIELD + basic;
        }

        static Request decode(String encoded) {
            String[] fields = StringUtils.split(encoded, FIELD);
            return new Request(Long.parseLong(fields[0]), Integer.parseInt(fields[1]), Boolean.parseBoolean(fields[2]));
        }
    }

    public static void expect(AiTurnContext context) {
        request(context, false);
    }

    public static void expectBasic(AiTurnContext context) {
        request(context, true);
    }

    private static void request(AiTurnContext context, boolean basic) {
        Optional<Request> waiting = context.memory()
                .get(KEY)
                .map(Request::decode)
                .filter(request -> context.now() - request.since() <= WINDOW_MILLIS);
        long since = waiting.map(Request::since).orElse(context.now());
        int left = waiting.map(Request::left).orElse(0) + 1;
        context.memory().put(KEY, new Request(since, left, basic).encode());
    }

    public static Optional<AiDecision> next(AiTurnContext context) {
        Optional<Request> pending = context.memory().get(KEY).map(Request::decode);
        if (pending.isEmpty()) return Optional.empty();
        Request request = pending.get();
        if (context.now() - request.since() > WINDOW_MILLIS) {
            context.memory().remove(KEY);
            return Optional.empty();
        }
        List<AiPrompt> fresh = Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.createdAtMillis() >= request.since() - CLOCK_SKEW_MILLIS)
                .toList();
        return take(context, fresh, request).or(() -> chooseType(context, fresh, request));
    }

    private static Optional<AiDecision> take(AiTurnContext context, List<AiPrompt> prompts, Request request) {
        Map<String, Match> offered = offered(
                context,
                prompts,
                GET_TECH,
                alias -> !context.seat().hasTech(alias) && (!request.basic() || isBasic(alias)));
        Optional<String> best = ResearchPolicy.best(context.game(), context.seat(), offered.keySet());
        if (best.isEmpty()) return Optional.empty();
        if (request.left() <= 1) {
            context.memory().remove(KEY);
        } else {
            context.memory().put(KEY, new Request(request.since(), request.left() - 1, request.basic()).encode());
        }
        return Optional.of(offered.get(best.get()).press("take " + best.get()));
    }

    private static Optional<AiDecision> chooseType(AiTurnContext context, List<AiPrompt> prompts, Request request) {
        Map<String, Match> types = offered(context, prompts, TECH_TYPE, type -> true);
        if (types.isEmpty()) return Optional.empty();
        Player seat = context.seat();
        List<String> candidates = context.game().getTechnologyDeck().stream()
                .filter(alias -> !seat.hasTech(alias))
                .filter(alias -> request.basic() ? isBasic(alias) : isCommon(alias))
                .filter(alias -> types.keySet().stream().anyMatch(type -> hasType(alias, type)))
                .toList();
        Optional<String> best = ResearchPolicy.best(context.game(), seat, candidates);
        Match chosen = best.flatMap(alias -> types.entrySet().stream()
                        .filter(type -> hasType(alias, type.getKey()))
                        .map(Map.Entry::getValue)
                        .findFirst())
                .orElseGet(() -> types.values().iterator().next());
        return Optional.of(chosen.press("choose the kind of technology to take"));
    }

    private static Map<String, Match> offered(
            AiTurnContext context, List<AiPrompt> prompts, String prefix, Predicate<String> wanted) {
        Map<String, Match> offered = new LinkedHashMap<>();
        for (AiPrompt prompt : prompts) {
            for (PromptButton button : prompt.enabledButtons()) {
                boolean mine = button.isOwnedBy(context.faction()) || button.isUnowned() && prompt.isHidden();
                if (!mine || !button.handlerId().startsWith(prefix) || context.alreadyPressed(prompt, button)) continue;
                String argument = StringUtils.substringBefore(StringUtils.removeStart(button.handlerId(), prefix), "_");
                if (wanted.test(argument)) offered.putIfAbsent(argument, new Match(prompt, button));
            }
        }
        return offered;
    }

    private static boolean hasType(String alias, String type) {
        TechnologyModel model = Mapper.getTech(alias);
        return model != null && model.isType(type);
    }

    private static boolean isCommon(String alias) {
        TechnologyModel model = Mapper.getTech(alias);
        return model != null && model.getFaction().isEmpty();
    }

    private static boolean isBasic(String alias) {
        return isCommon(alias)
                && StringUtils.isEmpty(Mapper.getTech(alias).getRequirements().orElse(""));
    }
}
