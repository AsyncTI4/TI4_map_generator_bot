package ti4.ai.turn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.perception.AiPrompt;
import ti4.ai.tactical.Stall;
import ti4.ai.trace.ShadowCheck;

@UtilityClass
public class TurnShadow {

    private static final String CHECK = "turn action kind";
    private static final String TAIL = "TAIL";
    private static final int SAMPLES_KEPT = 300;
    private static final int RUNNERS_UP = 2;
    private static final Map<String, Long> TRANSITIONS = new TreeMap<>();
    private static final List<String> SAMPLES = new ArrayList<>();
    private static final Set<String> SEEN_TURNS = new HashSet<>();

    public record Ranked(List<TurnOption> options, Optional<TurnOption> pick) {}

    public static Optional<Ranked> rankBefore(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!ShadowCheck.enabled()) return Optional.empty();
        String turn = context.game().getName() + "|" + context.turnKey();
        synchronized (SEEN_TURNS) {
            if (!SEEN_TURNS.add(turn)) return Optional.empty();
        }
        Map<String, String> memory = context.memory().snapshot();
        List<TurnOption> options;
        try {
            options = TurnActionRanker.rank(context, thisTurn);
        } finally {
            context.memory().restore(memory);
        }
        double stall = Stall.actionValue(context.game(), context.seat());
        Optional<TurnOption> pick = options.stream()
                .filter(option -> TurnActionChooser.clearsTheBar(option, stall))
                .findFirst();
        return Optional.of(new Ranked(options, pick));
    }

    public static void record(AiTurnContext context, Ranked ranked, Optional<AiDecision> cascade) {
        String cascadeKind = kindOf(cascade);
        String rankedKind = ranked.pick().map(option -> option.kind().name()).orElse(TAIL);
        boolean differs = !cascadeKind.equals(rankedKind);
        ShadowCheck.choose(CHECK, false, () -> differs);
        record(cascadeKind + "->" + rankedKind);
        if (differs) sample(context, cascade, cascadeKind, ranked.pick(), ranked.options());
    }

    static String kindOf(Optional<AiDecision> decision) {
        if (decision.isEmpty() || !(decision.get() instanceof AiDecision.Press press)) return TAIL;
        String handler = press.button().handlerId();
        if ("tacticalAction".equals(handler)) return TurnKind.TACTICAL.name();
        if (handler.startsWith("strategicAction_")) return TurnKind.STRATEGIC.name();
        return TurnKind.COMPONENT.name();
    }

    private static void record(String transition) {
        synchronized (TRANSITIONS) {
            TRANSITIONS.merge(transition, 1L, Long::sum);
        }
    }

    private static void sample(
            AiTurnContext context,
            Optional<AiDecision> cascade,
            String cascadeKind,
            Optional<TurnOption> pick,
            List<TurnOption> ranked) {
        String cascadeReason = cascade.filter(AiDecision.Press.class::isInstance)
                .map(decision -> ((AiDecision.Press) decision).reason())
                .orElse("no first action: card fallback, before-passing, pass");
        String others = ranked.stream()
                .filter(option -> pick.map(chosen -> chosen != option).orElse(true))
                .limit(RUNNERS_UP)
                .map(TurnOption::describe)
                .collect(Collectors.joining("; "));
        String line = String.format(
                Locale.ROOT,
                "TURNSHADOW %s r%d %s: cascade %s (%s) | ranked %s | next %s",
                context.game().getName(),
                context.game().getRound(),
                context.faction(),
                cascadeKind,
                cascadeReason,
                pick.map(TurnOption::describe).orElse("nothing clears the bar: card fallback, before-passing, pass"),
                others.isEmpty() ? "-" : others);
        synchronized (SAMPLES) {
            if (SAMPLES.size() < SAMPLES_KEPT) SAMPLES.add(line);
        }
    }

    public static List<String> lines() {
        List<String> lines = new ArrayList<>();
        synchronized (TRANSITIONS) {
            long total =
                    TRANSITIONS.values().stream().mapToLong(Long::longValue).sum();
            lines.add("TURNSHADOW first actions compared: " + total + " (cascade kind -> ranked kind)");
            TRANSITIONS.forEach((transition, count) -> lines.add(String.format(
                    Locale.ROOT,
                    "TURNSHADOW   %-22s %5d (%.1f%%)",
                    transition,
                    count,
                    total == 0 ? 0 : 100.0 * count / total)));
        }
        synchronized (SAMPLES) {
            lines.addAll(SAMPLES);
        }
        return lines;
    }

    public static void reset() {
        synchronized (TRANSITIONS) {
            TRANSITIONS.clear();
        }
        synchronized (SAMPLES) {
            SAMPLES.clear();
        }
        synchronized (SEEN_TURNS) {
            SEEN_TURNS.clear();
        }
    }
}
