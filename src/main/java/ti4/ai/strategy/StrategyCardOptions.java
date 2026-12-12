package ti4.ai.strategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.StrategyCard;
import ti4.ai.perception.AiPrompt;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class StrategyCardOptions {

    public record Option(int initiative, String name, double value, boolean must) {}

    public static List<Option> heldBack(AiTurnContext context) {
        Game game = context.game();
        PlanInputs in = PlanInputs.of(game, context.seat(), PlanMoment.ACTION);
        List<Option> held = new ArrayList<>();
        for (int initiative : StrategyCardReplanner.heldUnplayed(game, context.seat())) {
            CardPlan plan = StrategyCardPlanner.plan(in, initiative);
            if (heldBack(context, in, plan)) {
                held.add(new Option(initiative, plan.describe(), CardTiming.valueNow(in, plan), false));
            }
        }
        return held;
    }

    public static List<Option> at(AiTurnContext context) {
        Game game = context.game();
        PlanInputs in = PlanInputs.of(game, context.seat(), PlanMoment.ACTION);
        boolean technologyRequested = context.memory().has(OpeningNeeds.technologyRequestedKey(game));
        List<Option> options = new ArrayList<>();
        for (CardPlan plan : StrategyCardReplanner.refresh(context)) {
            if (heldBack(context, in, plan)) continue;
            boolean must =
                    (technologyRequested && plan.card() == StrategyCard.TECHNOLOGY) || CardTiming.winsNow(in, plan);
            options.add(new Option(plan.initiative(), plan.describe(), CardTiming.valueNow(in, plan), must));
        }
        return options;
    }

    public static double tacticTokenCost(Game game, Player seat) {
        return TokenValue.savedTacticToken(PlanInputs.of(game, seat, PlanMoment.ACTION));
    }

    public static Optional<AiDecision> playNow(AiTurnContext context, List<AiPrompt> thisTurn, int initiative) {
        return StrategyCardTurn.play(context, thisTurn, initiative);
    }

    private static boolean heldBack(AiTurnContext context, PlanInputs in, CardPlan plan) {
        if (plan.card() == StrategyCard.TECHNOLOGY
                && TechnologyTiming.heldBack(context.game(), context.seat(), context.memory())) {
            return true;
        }
        if (plan.card() == StrategyCard.IMPERIAL
                && OverruleChoice.overrulesOwnImperialFirst(context.game(), context.seat())) {
            return true;
        }
        return CardTiming.movesOutBeforeConstruction(in, plan);
    }
}
