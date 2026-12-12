package ti4.ai.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import ti4.ai.AiExperiments;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.scoring.ScoringWindowsShadow;

// How often SCORING_WINDOWS matters in self-play (-Dai.selfplay.windowsflips=true).
//
// While a seat decides, every WinRace finish and WinOdds public-scoring grid is also worked out under the other rule
// (the window search vs only the best spend objective). A decision where any of them differed is decided again under
// the other rule on a copy of the game, as it stood before the played decision (ShadowReplay), so the game played on is
// the one without the log. A flip is a different button; a plan change is the same button with different
// AI memory afterwards.
final class ScoringWindowsLog {

    static final String PROPERTY = "ai.selfplay.windowsflips";

    private record Flip(
            String game,
            int round,
            String faction,
            boolean playedWindows,
            Set<String> sites,
            boolean button,
            String playedAction,
            String otherAction,
            Set<String> memoryKeys) {}

    private static final List<Flip> FLIPS = new ArrayList<>();
    private static final Map<String, Integer> DIVERGED_BY_SITE = new TreeMap<>();
    private static long decisions;
    private static long comparingDecisions;
    private static long comparisons;
    private static long divergedDecisions;
    private static long failedReplays;

    private ScoringWindowsLog() {}

    static boolean enabled() {
        return Boolean.getBoolean(PROPERTY);
    }

    static synchronized void reset() {
        FLIPS.clear();
        DIVERGED_BY_SITE.clear();
        decisions = 0;
        comparingDecisions = 0;
        comparisons = 0;
        divergedDecisions = 0;
        failedReplays = 0;
    }

    static AiDecision decide(AiTurnContext context, Function<AiTurnContext, AiDecision> brain) {
        if (!enabled()) return brain.apply(context);
        ShadowReplay.Before before = ShadowReplay.before(context);
        ScoringWindowsShadow.Watch watch = ScoringWindowsShadow.watch();
        AiDecision decision;
        try {
            decision = brain.apply(context);
        } finally {
            ScoringWindowsShadow.stopWatching();
        }
        count(watch);
        if (watch.diverged()) replayUnderTheOtherRule(context, brain, before, watch, decision);
        return decision;
    }

    private static synchronized void count(ScoringWindowsShadow.Watch watch) {
        decisions++;
        comparisons += watch.calls();
        if (watch.calls() > 0) comparingDecisions++;
        if (!watch.diverged()) return;
        divergedDecisions++;
        watch.sites().forEach(site -> DIVERGED_BY_SITE.merge(site, 1, Integer::sum));
    }

    private static void replayUnderTheOtherRule(
            AiTurnContext context,
            Function<AiTurnContext, AiDecision> brain,
            ShadowReplay.Before before,
            ScoringWindowsShadow.Watch watch,
            AiDecision decision) {
        boolean playedWindows = AiExperiments.enabled(context.seat(), AiExperiments.Experiment.SCORING_WINDOWS);
        Map<String, String> memoryAfter = context.memory().snapshot();
        Optional<ShadowReplay.Outcome> other = Optional.empty();
        try {
            other = ShadowReplay.replay(
                    context, before, decide -> ScoringWindowsShadow.forced(!playedWindows, decide), brain);
        } catch (RuntimeException | StackOverflowError e) {
            noteFailedReplay();
        }
        other.ifPresent(outcome ->
                record(context, playedWindows, watch, decision, outcome.decision(), memoryAfter, outcome.memory()));
    }

    private static synchronized void noteFailedReplay() {
        failedReplays++;
    }

    private static synchronized void record(
            AiTurnContext context,
            boolean playedWindows,
            ScoringWindowsShadow.Watch watch,
            AiDecision decision,
            AiDecision other,
            Map<String, String> memoryAfter,
            Map<String, String> otherMemory) {
        String playedAction = action(decision);
        String otherAction = action(other);
        Set<String> memoryKeys = changedKeys(memoryAfter, otherMemory);
        boolean button = !playedAction.equals(otherAction);
        if (!button && memoryKeys.isEmpty()) return;
        Flip flip = new Flip(
                context.game().getName(),
                context.game().getRound(),
                context.faction(),
                playedWindows,
                Set.copyOf(watch.sites()),
                button,
                playedAction,
                otherAction,
                memoryKeys);
        FLIPS.add(flip);
        System.out.println(describe(flip));
    }

    private static String describe(Flip flip) {
        return String.format(
                Locale.ROOT,
                "WINDOWSFLIP %s round %d %s played %s via %s: %s | %s would %s%s",
                flip.game(),
                flip.round(),
                flip.faction(),
                rule(flip.playedWindows()),
                flip.sites(),
                flip.playedAction(),
                rule(!flip.playedWindows()),
                flip.button() ? flip.otherAction() : "press the same, with a different plan",
                flip.memoryKeys().isEmpty() ? "" : " (memory " + flip.memoryKeys() + ")");
    }

    private static String rule(boolean windows) {
        return windows ? "windows" : "best-spend";
    }

    private static Set<String> changedKeys(Map<String, String> played, Map<String, String> other) {
        Set<String> keys = new TreeSet<>(played.keySet());
        keys.addAll(other.keySet());
        keys.removeIf(key -> Objects.equals(played.get(key), other.get(key)));
        return keys;
    }

    private static String action(AiDecision decision) {
        return switch (decision) {
            case AiDecision.Press press -> "press " + press.button().customId();
            case AiDecision.Unsure unsure -> "unsure";
            case AiDecision.Wait wait -> "wait";
            case AiDecision.Idle idle -> "idle";
            case AiDecision.Announce announce -> "announce " + announce.text();
            case AiDecision.Propose propose -> "propose " + propose.deal().purpose();
            case AiDecision.Post post -> "post " + post.text();
        };
    }

    static synchronized List<String> lines() {
        List<String> lines = new ArrayList<>();
        if (!enabled()) return lines;
        long buttons = FLIPS.stream().filter(Flip::button).count();
        lines.add(String.format(
                Locale.ROOT,
                "WINDOWSFLIP %d decisions; %d compared a forecast (%d comparisons); %d had a forecast change under"
                        + " the other rule; %d pressed another button, %d kept the button with another plan;"
                        + " %d replays failed",
                decisions,
                comparingDecisions,
                comparisons,
                divergedDecisions,
                buttons,
                FLIPS.size() - buttons,
                failedReplays));
        DIVERGED_BY_SITE.forEach((site, count) -> {
            long changed =
                    FLIPS.stream().filter(flip -> flip.sites().contains(site)).count();
            lines.add(String.format(
                    Locale.ROOT,
                    "WINDOWSFLIP   %s: %d decisions with a changed forecast, %d changed the decision",
                    site,
                    count,
                    changed));
        });
        Map<String, Integer> byFaction = new TreeMap<>();
        FLIPS.forEach(flip -> byFaction.merge(flip.faction(), 1, Integer::sum));
        if (!byFaction.isEmpty()) lines.add("WINDOWSFLIP   changed decisions by faction: " + byFaction);
        return lines;
    }
}
