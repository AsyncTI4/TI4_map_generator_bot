package ti4.ai.trace;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ThinkingAborted extends RuntimeException {

    private static final String SEPARATOR = " > ";
    private static final String AI_PACKAGE = "ti4.ai.";
    private static final Set<String> THINKING_CLASSES =
            Set.of(Thinking.class.getName(), ThinkingAborted.class.getName());
    private static final int OVERFLOW_FRAMES = 8;

    private final String reason;
    private final List<String> spans;
    private final List<String> keys;
    private final List<String> javaCycle;

    ThinkingAborted(String reason, List<String> spans) {
        this(reason, spans, List.of());
    }

    ThinkingAborted(String reason, List<String> spans, List<String> keys) {
        this(reason, spans, keys, List.of());
    }

    ThinkingAborted(String reason, List<String> spans, List<String> keys, List<String> javaCycle) {
        super(reason, null, false, false);
        this.reason = reason;
        this.spans = List.copyOf(spans);
        this.keys = List.copyOf(keys);
        this.javaCycle = List.copyOf(javaCycle);
    }

    public static ThinkingAborted stackOverflow(StackOverflowError overflow) {
        List<String> innermostFirst = new ArrayList<>();
        for (StackTraceElement element : overflow.getStackTrace()) {
            if (element.getClassName().startsWith(AI_PACKAGE)) innermostFirst.add(frameOf(element));
        }
        List<String> cycle = repeatingCycle(innermostFirst);
        if (!cycle.isEmpty()) return new ThinkingAborted("it ran out of stack", cycle.reversed(), List.of("cycle"));
        Set<String> frames = new LinkedHashSet<>();
        for (String frame : innermostFirst) {
            if (frames.size() == OVERFLOW_FRAMES) break;
            frames.add(frame);
        }
        return new ThinkingAborted("it ran out of stack", new ArrayList<>(frames).reversed());
    }

    static List<String> javaCycle() {
        List<String> innermostFirst = new ArrayList<>();
        for (StackTraceElement element : Thread.currentThread().getStackTrace()) {
            String className = element.getClassName();
            if (className.startsWith(AI_PACKAGE)
                    && !THINKING_CLASSES.contains(className.split("\\$")[0])) {
                innermostFirst.add(frameOf(element));
            }
        }
        return repeatingCycle(innermostFirst).reversed();
    }

    static List<String> repeatingCycle(List<String> innermostFirst) {
        int skip = innermostFirst.size() / 4;
        List<String> body = innermostFirst.subList(skip, innermostFirst.size());
        for (int period = 1; period <= body.size() / 3; period++) {
            if (repeatsWithPeriod(body, period)) return body.subList(0, period);
        }
        return List.of();
    }

    private static boolean repeatsWithPeriod(List<String> frames, int period) {
        int checked = Math.min(frames.size(), period * 3);
        for (int index = period; index < checked; index++) {
            if (!frames.get(index).equals(frames.get(index - period))) return false;
        }
        return true;
    }

    private static String frameOf(StackTraceElement element) {
        String className = element.getClassName();
        return className.substring(className.lastIndexOf('.') + 1) + "." + element.getMethodName();
    }

    public String reason() {
        return reason;
    }

    public List<String> spans() {
        return spans;
    }

    public List<String> keys() {
        return keys;
    }

    public String javaCycleTrail() {
        return String.join(SEPARATOR, javaCycle);
    }

    public String compactTrail() {
        int bestPeriod = 0;
        int bestRepeats = 1;
        for (int period = 1; period <= spans.size() / 2; period++) {
            int repeats = repeatsAtEnd(period);
            if (repeats > 1 && repeats * period > bestRepeats * bestPeriod) {
                bestPeriod = period;
                bestRepeats = repeats;
            }
        }
        if (bestPeriod == 0) return trail();
        int cycleStart = spans.size() - bestRepeats * bestPeriod;
        List<String> parts = new ArrayList<>(spans.subList(0, cycleStart));
        parts.add("(" + String.join(SEPARATOR, spans.subList(spans.size() - bestPeriod, spans.size())) + ") x"
                + bestRepeats);
        return String.join(SEPARATOR, parts);
    }

    private int repeatsAtEnd(int period) {
        List<String> unit = spans.subList(spans.size() - period, spans.size());
        int repeats = 1;
        while (spans.size() - (repeats + 1) * period >= 0
                && spans.subList(spans.size() - (repeats + 1) * period, spans.size() - repeats * period)
                        .equals(unit)) {
            repeats++;
        }
        return repeats;
    }

    public String trail() {
        return String.join(SEPARATOR, spans);
    }

    public String innermost(int count) {
        if (spans.size() <= count) return trail();
        return "..." + SEPARATOR + String.join(SEPARATOR, spans.subList(spans.size() - count, spans.size()));
    }
}
