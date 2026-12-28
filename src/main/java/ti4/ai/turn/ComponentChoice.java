package ti4.ai.turn;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.perception.AiPrompt;
import ti4.ai.scoring.ObjectiveValue;
import ti4.game.Game;
import ti4.game.Player;

public record ComponentChoice(
        String name,
        double gain,
        double spend,
        boolean must,
        BiFunction<AiTurnContext, List<AiPrompt>, Optional<AiDecision>> take) {

    public static final double HERO_KEEP = 0.25 * ObjectiveValue.VICTORY_POINT_VALUE;

    public static boolean wins(Game game, Player seat, int points) {
        return seat.getTotalVictoryPoints() + points >= game.getVp();
    }

    public double key() {
        return gain - spend;
    }

    public TurnOption toOption() {
        return new TurnOption(TurnKind.COMPONENT, name, gain, spend, must, take);
    }
}
