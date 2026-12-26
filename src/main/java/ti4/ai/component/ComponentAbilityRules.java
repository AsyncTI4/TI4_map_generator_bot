package ti4.ai.component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.perception.AiPrompt;
import ti4.ai.tactical.Stall;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlanner;
import ti4.ai.tactical.TacticalRules;
import ti4.ai.turn.ComponentChoice;

@UtilityClass
public class ComponentAbilityRules {

    static final String COMPONENT_ACTION = "componentAction";
    private static final String MENU_PREFIX = "componentActionRes_";
    private static final String TURN_END = "turnEnd";
    private static final String KEY = "componentAbility|";
    private static final String FIELD = "~";
    private static final long STEP_WAIT_MILLIS = 60_000L;
    private static final long CLOCK_SKEW_MILLIS = 5_000L;

    enum Stage {
        MENU,
        FOLLOW_UP,
        DONE
    }

    record Flow(Stage stage, long since, String menuButton) {

        String encode() {
            return String.join(FIELD, stage.name(), String.valueOf(since), menuButton);
        }

        Flow at(Stage next, long now) {
            return new Flow(next, now, menuButton);
        }

        static Optional<Flow> decode(String encoded) {
            String[] fields = StringUtils.splitPreserveAllTokens(encoded, FIELD);
            if (fields == null || fields.length != 3 || !StringUtils.isNumeric(fields[1])) return Optional.empty();
            try {
                return Optional.of(new Flow(Stage.valueOf(fields[0]), Long.parseLong(fields[1]), fields[2]));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }
    }

    private record Valued(ComponentAbility ability, Net net) {

        double worth() {
            return net.gain() - net.spend();
        }
    }

    public static List<ComponentChoice> options(
            AiTurnContext context, List<AiPrompt> thisTurn, List<ComponentAbility> abilities) {
        if (!canStart(context) || menu(context, thisTurn).isEmpty()) return List.of();
        return valued(context, abilities).stream()
                .map(option -> new ComponentChoice(
                        option.ability().name(),
                        option.net().gain(),
                        option.net().spend(),
                        false,
                        (turn, prompts) -> open(turn, prompts, option.ability(), "as its best-ranked turn action")))
                .toList();
    }

    public static Optional<AiDecision> insteadOfTacticalAction(
            AiTurnContext context, List<AiPrompt> thisTurn, List<ComponentAbility> abilities) {
        Optional<Valued> best = best(context, thisTurn, abilities);
        if (best.isEmpty()) return Optional.empty();
        Optional<TacticalPlan> plan = tacticalPlan(context);
        double worth = best.get().worth() + Stall.actionValue(context.game(), context.seat());
        if (plan.isPresent() && plan.get().score() >= worth) return Optional.empty();
        return open(context, thisTurn, best.get().ability(), "instead of a weaker tactical action");
    }

    public static Optional<AiDecision> beforePassing(
            AiTurnContext context, List<AiPrompt> thisTurn, List<ComponentAbility> abilities) {
        return best(context, thisTurn, abilities)
                .flatMap(option -> open(context, thisTurn, option.ability(), "instead of passing"));
    }

    public static Optional<AiDecision> next(AiTurnContext context) {
        Optional<Flow> current = current(context);
        if (current.isEmpty() || current.get().stage() == Stage.DONE) return Optional.empty();
        Flow flow = current.get();
        List<AiPrompt> fresh = Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> prompt.createdAtMillis() >= flow.since() - CLOCK_SKEW_MILLIS)
                .toList();
        if (flow.stage() == Stage.MENU) {
            Optional<Match> entry = menuEntry(context, fresh, flow);
            if (entry.isPresent()) {
                remember(context, flow.at(Stage.FOLLOW_UP, context.now()));
                return Optional.of(entry.get().press("use " + flow.menuButton()));
            }
        }
        long until = flow.since() + STEP_WAIT_MILLIS;
        if (!isOver(context, fresh, flow) && context.now() < until) {
            return Optional.of(new AiDecision.Wait(until, "its component action"));
        }
        remember(context, flow.at(Stage.DONE, context.now()));
        return Optional.empty();
    }

    private static boolean isOver(AiTurnContext context, List<AiPrompt> fresh, Flow flow) {
        if (flow.stage() == Stage.MENU) {
            return fresh.stream().anyMatch(prompt -> prompt.hasHandlerPrefix(MENU_PREFIX));
        }
        return Prompts.owned(fresh, context.faction(), TURN_END::equals).isPresent();
    }

    private static Optional<Match> menuEntry(AiTurnContext context, List<AiPrompt> fresh, Flow flow) {
        return Prompts.owned(fresh, context.faction(), flow.menuButton()::equals)
                .or(() -> Prompts.unowned(fresh, flow.menuButton()::equals))
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
    }

    private static Optional<Valued> best(
            AiTurnContext context, List<AiPrompt> thisTurn, List<ComponentAbility> abilities) {
        if (!canStart(context) || menu(context, thisTurn).isEmpty()) return Optional.empty();
        double stall = Stall.actionValue(context.game(), context.seat());
        return valued(context, abilities).stream()
                .filter(option -> option.worth() + stall > 0)
                .max(Comparator.comparingDouble(Valued::worth));
    }

    private static List<Valued> valued(AiTurnContext context, List<ComponentAbility> abilities) {
        return abilities.stream()
                .filter(ability -> ability.ready().test(context))
                .map(ability -> new Valued(ability, ability.value().apply(context)))
                .filter(option -> option.net().worthwhile())
                .toList();
    }

    private static boolean canStart(AiTurnContext context) {
        return context.isActivePlayer()
                && "action".equalsIgnoreCase(context.game().getPhaseOfGame())
                && !TacticalRules.inProgress(context.game(), context.seat())
                && !TacticalRules.actionTaken(context)
                && current(context).isEmpty();
    }

    private static Optional<TacticalPlan> tacticalPlan(AiTurnContext context) {
        return TacticalRules.rememberedPlan(context).or(() -> {
            Optional<TacticalPlan> computed = TacticalPlanner.best(context.game(), context.seat());
            computed.ifPresent(found -> TacticalRules.remember(context, found));
            return computed;
        });
    }

    private static Optional<Match> menu(AiTurnContext context, List<AiPrompt> thisTurn) {
        return Prompts.owned(thisTurn, context.faction(), COMPONENT_ACTION::equals)
                .filter(match -> !context.alreadyPressed(match.prompt(), match.button()));
    }

    private static Optional<AiDecision> open(
            AiTurnContext context, List<AiPrompt> thisTurn, ComponentAbility ability, String when) {
        Optional<Match> menu = menu(context, thisTurn);
        menu.ifPresent(ignored -> remember(context, new Flow(Stage.MENU, context.now(), ability.menuButton())));
        return menu.map(match -> match.press("use " + ability.name() + " " + when));
    }

    public static boolean isResolving(AiTurnContext context, String menuButton) {
        return current(context)
                .filter(flow -> flow.stage() != Stage.MENU)
                .filter(flow -> flow.menuButton().equals(menuButton))
                .isPresent();
    }

    static Optional<Flow> current(AiTurnContext context) {
        return context.memory().get(KEY + context.turnKey()).flatMap(Flow::decode);
    }

    private static void remember(AiTurnContext context, Flow flow) {
        context.memory().put(KEY + context.turnKey(), flow.encode());
    }
}
