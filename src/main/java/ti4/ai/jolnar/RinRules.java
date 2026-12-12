package ti4.ai.jolnar;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.AiExperiments;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.eval.GameHorizon;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.strategy.ResearchPolicy;
import ti4.ai.tactical.TacticalRules;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class RinRules {

    static final String HERO = "jolnarhero";
    static final String HERO_BUTTON = "componentActionRes_leader_" + HERO;
    static final String SWAP_OUT_PREFIX = "jnHeroSwapOut_";
    static final String SWAP_IN_PREFIX = "swapTechs__";
    static final String DONE = "deleteButtons";
    static final int LATE_ROUNDS = 2;
    static final double LATE_GAIN = 2.0;
    static final double EARLY_GAIN = 6.0;
    private static final String COMPONENT_ACTION = "componentAction";
    private static final String KEY = "rinHero|";
    private static final String MENU = "menu";
    private static final String SWAPPING = "swapping";
    private static final String FINISHED = "done";
    private static final String FIELD = "~";
    private static final String ITEM = ";";
    private static final String PAIR = ">";
    private static final long STEP_WAIT_MILLIS = 60_000L;
    private static final long CLOCK_SKEW_MILLIS = 5_000L;

    private record State(String stage, long since, List<String[]> swaps) {

        String encode() {
            List<String> pairs =
                    swaps.stream().map(pair -> pair[0] + PAIR + pair[1]).toList();
            return String.join(FIELD, stage, String.valueOf(since), String.join(ITEM, pairs));
        }

        static Optional<State> decode(String encoded) {
            String[] fields = StringUtils.splitPreserveAllTokens(encoded, FIELD);
            if (fields == null || fields.length != 3 || !StringUtils.isNumeric(fields[1])) return Optional.empty();
            List<String[]> swaps = new ArrayList<>();
            for (String pair : StringUtils.split(fields[2], ITEM)) {
                String[] parts = StringUtils.split(pair, PAIR);
                if (parts.length == 2) swaps.add(parts);
            }
            return Optional.of(new State(fields[0], Long.parseLong(fields[1]), swaps));
        }
    }

    public static Optional<AiDecision> beforePassing(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!canStart(context)) return Optional.empty();
        RinPlan.Plan plan = RinPlan.best(context.game(), context.seat());
        if (!worthPlaying(context.game(), plan)) return Optional.empty();
        Optional<Match> menu = Prompts.owned(thisTurn, context.faction(), COMPONENT_ACTION::equals)
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
        if (menu.isEmpty()) return Optional.empty();
        List<String[]> swaps = plan.swaps().stream()
                .map(swap -> new String[] {swap.out(), swap.in()})
                .toList();
        remember(context, new State(MENU, context.now(), swaps));
        return Optional.of(menu.get()
                .press("play Rin, the Master's Legacy to trade " + swaps.size()
                        + " early technologies for stronger ones before passing"));
    }

    static boolean worthPlaying(Game game, RinPlan.Plan plan) {
        if (plan.isEmpty()) return false;
        double needed = GameHorizon.roundsLeft(game) <= LATE_ROUNDS ? LATE_GAIN : EARLY_GAIN;
        return plan.gain() >= needed;
    }

    public static Optional<AiDecision> next(AiTurnContext context) {
        Optional<State> state = state(context);
        if (state.isEmpty() || FINISHED.equals(state.get().stage())) return Optional.empty();
        long since = state.get().since();
        List<AiPrompt> fresh = Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.createdAtMillis() >= since - CLOCK_SKEW_MILLIS)
                .toList();
        Optional<AiDecision> step = MENU.equals(state.get().stage())
                ? playHero(context, state.get(), fresh)
                : swap(context, state.get(), fresh);
        if (step.isPresent()) return step;
        if (context.now() >= since + STEP_WAIT_MILLIS) {
            remember(context, new State(FINISHED, since, state.get().swaps()));
            return Optional.empty();
        }
        return Optional.of(new AiDecision.Wait(since + STEP_WAIT_MILLIS, "Rin, the Master's Legacy"));
    }

    private static Optional<AiDecision> playHero(AiTurnContext context, State state, List<AiPrompt> fresh) {
        Optional<Match> hero = Prompts.owned(fresh, context.faction(), HERO_BUTTON::equals)
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
        if (hero.isEmpty()) return Optional.empty();
        remember(context, new State(SWAPPING, context.now(), state.swaps()));
        return Optional.of(hero.get().press("play Rin, the Master's Legacy"));
    }

    private static Optional<AiDecision> swap(AiTurnContext context, State state, List<AiPrompt> fresh) {
        Player seat = context.seat();
        Optional<AiDecision> swapIn = swapIn(context, state, fresh);
        if (swapIn.isPresent()) return swapIn;
        for (String[] pair : state.swaps()) {
            if (!seat.hasTech(pair[0])) continue;
            Optional<Match> out = Prompts.owned(fresh, context.faction(), (SWAP_OUT_PREFIX + pair[0])::equals)
                    .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
            if (out.isPresent()) return Optional.of(out.get().press("swap out " + pair[0] + " with Rin"));
        }
        if (state.swaps().stream().anyMatch(pair -> seat.hasTech(pair[0]))) return Optional.empty();
        Optional<AiPrompt> menu = Prompts.newestWith(
                fresh,
                button -> button.isOwnedBy(context.faction())
                        && button.handlerId().startsWith(SWAP_OUT_PREFIX));
        remember(context, new State(FINISHED, state.since(), state.swaps()));
        if (menu.isEmpty()) return Optional.empty();
        return menu.get()
                .firstEnabled(button -> DONE.equals(button.handlerId()))
                .map(done -> AiDecision.press(menu.get(), done, "finish Rin's technology swaps"));
    }

    private static Optional<AiDecision> swapIn(AiTurnContext context, State state, List<AiPrompt> fresh) {
        Player seat = context.seat();
        for (AiPrompt prompt : fresh) {
            List<PromptButton> offers = prompt.enabledButtons().stream()
                    .filter(button -> button.isOwnedBy(context.faction())
                            && button.handlerId().startsWith(SWAP_IN_PREFIX))
                    .toList();
            if (offers.isEmpty()) continue;
            String out = swappedOut(offers.getFirst());
            if (!seat.hasTech(out)) continue;
            Optional<String> planned = state.swaps().stream()
                    .filter(pair -> pair[0].equals(out))
                    .map(pair -> pair[1])
                    .findFirst();
            Optional<PromptButton> chosen = planned.flatMap(in -> offers.stream()
                            .filter(button -> swappedIn(button).equals(in))
                            .findFirst())
                    .or(() -> bestOffer(context, state, offers));
            if (chosen.isEmpty()) continue;
            return Optional.of(AiDecision.press(
                    prompt, chosen.get(), "swap " + out + " for " + swappedIn(chosen.get()) + " with Rin"));
        }
        return Optional.empty();
    }

    private static Optional<PromptButton> bestOffer(AiTurnContext context, State state, List<PromptButton> offers) {
        return offers.stream()
                .filter(button -> state.swaps().stream().noneMatch(pair -> pair[0].equals(swappedIn(button))))
                .max(Comparator.comparingDouble(button -> ResearchPolicy.heldValue(swappedIn(button))));
    }

    private static String swappedOut(PromptButton button) {
        return StringUtils.substringBefore(StringUtils.removeStart(button.handlerId(), SWAP_IN_PREFIX), "__");
    }

    private static String swappedIn(PromptButton button) {
        return StringUtils.substringAfter(StringUtils.removeStart(button.handlerId(), SWAP_IN_PREFIX), "__");
    }

    private static boolean canStart(AiTurnContext context) {
        Player seat = context.seat();
        return seat.hasLeaderUnlocked(HERO)
                && AiExperiments.auditFixes(seat)
                && context.isActivePlayer()
                && "action".equalsIgnoreCase(context.game().getPhaseOfGame())
                && !TacticalRules.inProgress(context.game(), seat)
                && !TacticalRules.actionTaken(context)
                && state(context).isEmpty();
    }

    private static Optional<State> state(AiTurnContext context) {
        return context.memory().get(KEY + context.turnKey()).flatMap(State::decode);
    }

    private static void remember(AiTurnContext context, State state) {
        context.memory().put(KEY + context.turnKey(), state.encode());
    }
}
