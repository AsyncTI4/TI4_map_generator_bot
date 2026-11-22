package ti4.ai.turn;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.perception.AiPrompt;
import ti4.ai.tactical.Stall;
import ti4.game.Player;

@UtilityClass
public class TurnActionChooser {

    private static final int RUNNERS_UP_SHOWN = 2;

    public static boolean ranks(Player seat) {
        return AiExperiments.enabled(seat, Experiment.TURN_RANKING);
    }

    public static boolean skipsSecondActions(Player seat) {
        return AiExperiments.enabled(seat, Experiment.NO_SECOND_ACTIONS);
    }

    public static Optional<AiDecision> first(AiTurnContext context, List<AiPrompt> thisTurn) {
        List<TurnOption> ranked = TurnActionRanker.rank(context, thisTurn);
        double stall = Stall.actionValue(context.game(), context.seat());
        for (TurnOption option : ranked) {
            if (!clearsTheBar(option, stall)) return Optional.empty();
            Optional<AiDecision> decision = option.take().apply(context, thisTurn);
            if (decision.isPresent()) return decision.map(made -> explained(made, option, ranked));
        }
        return Optional.empty();
    }

    static boolean clearsTheBar(TurnOption option, double stall) {
        return option.must() || option.key() + stall > 0;
    }

    private static AiDecision explained(AiDecision decision, TurnOption chosen, List<TurnOption> ranked) {
        if (!(decision instanceof AiDecision.Press press)) return decision;
        String runnersUp = ranked.stream()
                .filter(option -> option != chosen)
                .limit(RUNNERS_UP_SHOWN)
                .map(TurnOption::describe)
                .collect(Collectors.joining("; "));
        String reason = press.reason() + " [ranked turn: " + chosen.describe()
                + (runnersUp.isEmpty() ? "" : "; next " + runnersUp) + "]";
        return new AiDecision.Press(press.prompt(), press.button(), reason);
    }
}
