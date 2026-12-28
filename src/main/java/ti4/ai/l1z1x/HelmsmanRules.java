package ti4.ai.l1z1x;

import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.AiExperiments;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.perception.AiPrompt;
import ti4.ai.scoring.ObjectiveValue;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalRules;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class HelmsmanRules {

    static final double MIN_AFTER = 0.5 * ObjectiveValue.VICTORY_POINT_VALUE;
    static final double MIN_GAIN = 2.0;
    static final int LAST_ROUND_TO_KEEP = 5;
    static final double KEEP_PER_ROUND = 1.0;
    private static final String KEY = "l1z1xHero|";
    private static final String PLAN_KEY = "l1z1xHeroPlan|";
    private static final String CHECKED = "checked";
    private static final String CHECKED_BEFORE_PASSING = "checkedBeforePassing";
    private static final String COMPONENT_ACTION = "componentAction";
    private static final String HERO_BUTTON = "componentActionRes_leader_" + HelmsmanPlan.HERO;
    private static final String FIELD = "~";
    private static final String MENU = "menu";
    private static final String HERO = "hero";
    private static final String PICK = "pick";
    private static final String DONE = "done";
    private static final long STEP_WAIT_MILLIS = 60_000L;
    private static final long CLOCK_SKEW_MILLIS = 5_000L;

    public static boolean ready(Player seat) {
        return seat.hasLeaderUnlocked(HelmsmanPlan.HERO) && AiExperiments.auditFixes(seat);
    }

    public static Optional<AiDecision> insteadOfTacticalAction(AiTurnContext context, List<AiPrompt> thisTurn) {
        return start(context, thisTurn, CHECKED, false);
    }

    public static Optional<AiDecision> beforePassing(AiTurnContext context, List<AiPrompt> thisTurn) {
        return start(context, thisTurn, CHECKED_BEFORE_PASSING, true);
    }

    static boolean worthIt(HelmsmanPlan.Choice choice, int round, boolean nextRound) {
        double keep = nextRound ? 0 : KEEP_PER_ROUND * Math.max(0, LAST_ROUND_TO_KEEP - round);
        return choice.after() >= MIN_AFTER && choice.gain() >= Math.max(MIN_GAIN, keep);
    }

    private static Optional<AiDecision> start(
            AiTurnContext context, List<AiPrompt> thisTurn, String checkedKey, boolean nextRound) {
        if (!canAct(context) || context.memory().has(checkedKey + FIELD + context.turnKey())) return Optional.empty();
        Optional<Match> menu = Prompts.owned(thisTurn, context.faction(), COMPONENT_ACTION::equals)
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
        if (menu.isEmpty()) return Optional.empty();
        context.memory().put(checkedKey + FIELD + context.turnKey(), DONE);
        Game game = context.game();
        Optional<HelmsmanPlan.Choice> choice = HelmsmanPlan.best(game, context.seat(), nextRound)
                .filter(found -> worthIt(found, game.getRound(), nextRound));
        if (choice.isEmpty()) return Optional.empty();
        context.memory().put(PLAN_KEY + context.turnKey(), choice.get().move().encode());
        remember(context, MENU);
        return Optional.of(menu.get()
                .press("play The Helmsman to send its flagship and dreadnoughts to "
                        + choice.get().move().target() + " (next action worth "
                        + Math.round(choice.get().after()) + ")"));
    }

    public static Optional<AiDecision> next(AiTurnContext context) {
        Optional<String> stage = current(context);
        if (stage.isEmpty()) return Optional.empty();
        String[] fields = stage.get().split(FIELD);
        if (DONE.equals(fields[0])) return Optional.empty();
        long since = fields.length > 1 && StringUtils.isNumeric(fields[1]) ? Long.parseLong(fields[1]) : context.now();
        if (PICK.equals(fields[0])) return pickSystem(context, since);
        List<AiPrompt> fresh = Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.createdAtMillis() >= since - CLOCK_SKEW_MILLIS)
                .toList();
        if (MENU.equals(fields[0])) {
            Optional<Match> hero = Prompts.owned(fresh, context.faction(), HERO_BUTTON::equals)
                    .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
            if (hero.isPresent()) {
                remember(context, HERO);
                return Optional.of(hero.get().press("play The Helmsman"));
            }
        } else if (fresh.stream().anyMatch(TacticalRules::isSystemPicker)) {
            plan(context).ifPresent(plan -> TacticalRules.remember(context, plan));
            remember(context, PICK);
            return TacticalRules.start(context);
        }
        return waitOrGiveUp(context, since);
    }

    private static Optional<AiDecision> pickSystem(AiTurnContext context, long since) {
        if (TacticalRules.activatedThisTurn(context)) {
            remember(context, DONE);
            return Optional.empty();
        }
        if (TacticalRules.pickingSystem(context)) return TacticalRules.start(context);
        return waitOrGiveUp(context, since);
    }

    private static Optional<AiDecision> waitOrGiveUp(AiTurnContext context, long since) {
        long until = since + STEP_WAIT_MILLIS;
        if (context.now() < until) return Optional.of(new AiDecision.Wait(until, "The Helmsman"));
        remember(context, DONE);
        return Optional.empty();
    }

    static Optional<TacticalPlan> plan(AiTurnContext context) {
        return context.memory().get(PLAN_KEY + context.turnKey()).flatMap(TacticalPlan::decode);
    }

    private static boolean canAct(AiTurnContext context) {
        Player seat = context.seat();
        Game game = context.game();
        return ready(seat)
                && context.isActivePlayer()
                && "action".equalsIgnoreCase(game.getPhaseOfGame())
                && !TacticalRules.inProgress(game, seat)
                && !TacticalRules.actionTaken(context)
                && current(context).isEmpty();
    }

    private static Optional<String> current(AiTurnContext context) {
        return context.memory().get(KEY + context.turnKey());
    }

    private static void remember(AiTurnContext context, String stage) {
        context.memory().put(KEY + context.turnKey(), stage + FIELD + context.now());
    }
}
