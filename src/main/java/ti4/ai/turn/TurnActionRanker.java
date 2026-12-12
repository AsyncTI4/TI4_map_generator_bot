package ti4.ai.turn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.ai.actioncards.ActionCardRules;
import ti4.ai.actioncards.ActionCardValue;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.perception.AiPrompt;
import ti4.ai.sardakk.SardakkHeroRules;
import ti4.ai.strategy.StrategyCardOptions;
import ti4.ai.tactical.SetupHint;
import ti4.ai.tactical.TacticalPlan;
import ti4.ai.tactical.TacticalPlanner;
import ti4.ai.tactical.TacticalRules;
import ti4.ai.trace.Thinking;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class TurnActionRanker {

    static final int TACTICAL_OPTIONS = 5;

    public static List<TurnOption> rank(AiTurnContext context, List<AiPrompt> thisTurn) {
        try (Thinking.Span ignored = Thinking.enter("turn.rank")) {
            List<TurnOption> options = new ArrayList<>(strategic(context));
            Map<String, String> memory = context.memory().snapshot();
            try {
                options.addAll(tactical(context));
                options.addAll(cards(context));
                options.addAll(ComponentOptions.at(context, thisTurn));
            } finally {
                context.memory().restore(memory);
            }
            options.sort(TurnOption.BEST_FIRST);
            return options;
        }
    }

    public static List<TurnOption> heldBackStrategic(AiTurnContext context) {
        return asOptions(StrategyCardOptions.heldBack(context));
    }

    static List<TurnOption> strategic(AiTurnContext context) {
        return asOptions(StrategyCardOptions.at(context));
    }

    private static List<TurnOption> asOptions(List<StrategyCardOptions.Option> cards) {
        return cards.stream()
                .map(option -> new TurnOption(
                        TurnKind.STRATEGIC,
                        option.name(),
                        option.value(),
                        0,
                        option.must(),
                        (turn, prompts) -> StrategyCardOptions.playNow(turn, prompts, option.initiative())))
                .toList();
    }

    static List<TurnOption> tactical(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        String encoded = context.memory().get(SetupHint.key(game)).orElse("");
        List<SetupHint> hints = SetupHint.decodeAll(encoded);
        Optional<TacticalPlan> head = TacticalPlanner.best(game, seat, hints);
        if (head.isEmpty()) return List.of();
        double token = StrategyCardOptions.tacticTokenCost(game, seat);
        List<TacticalPlan> plans = new ArrayList<>();
        plans.add(head.get());
        Set<String> targets = new HashSet<>(Set.of(head.get().target()));
        for (TacticalPlan plan : TacticalPlanner.affordable(game, seat, hints)) {
            if (plans.size() >= TACTICAL_OPTIONS) break;
            if (targets.add(plan.target())) plans.add(plan);
        }
        return plans.stream()
                .map(plan -> new TurnOption(
                        TurnKind.TACTICAL,
                        TacticalRules.describe(plan),
                        plan.score(),
                        token,
                        false,
                        (turn, prompts) -> startTactical(turn, plan)))
                .toList();
    }

    static List<TurnOption> cards(AiTurnContext context) {
        return ActionCardValue.turnOptions(context.game(), context.seat()).stream()
                .map(card -> new TurnOption(
                        TurnKind.COMPONENT,
                        "card " + card.alias(),
                        card.gain(),
                        card.keep(),
                        false,
                        (turn, prompts) -> ActionCardRules.playAsTurnAction(turn, card.alias())))
                .toList();
    }

    private static Optional<AiDecision> startTactical(AiTurnContext context, TacticalPlan plan) {
        TacticalRules.remember(context, plan);
        SardakkHeroRules.planTacticalAction(context);
        return TacticalRules.start(context);
    }
}
