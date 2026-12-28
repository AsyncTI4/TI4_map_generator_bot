package ti4.ai.titans;

import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.HitCost;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.tactical.CombatForecast;
import ti4.game.Tile;

@UtilityClass
class Tellurian {

    static final double MIN_SAVED = 1;
    private static final double CLOSE_LOW = 0.2;
    private static final double CLOSE_HIGH = 0.8;
    private static final String AGENT = "titansagent";
    private static final String USED_KEY = "tellurianHit";
    private static final String GROUND = "cancelGroundHits_";
    private static final String INTERLOCKING = "_interlocking";
    private static final Map<String, String> ASSIGN_WITH = Map.of(
            "cancelSpaceHits_",
            "autoAssignSpaceHits_",
            "cancelPdsOffenseHits_",
            "autoAssignSpaceCannonOffenceHits_",
            GROUND,
            "autoAssignGroundHits_",
            "cancelPdsDefenceHits_",
            "autoAssignGroundHits_");

    static List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("cancel a hit with Tellurian", "exhaustAgent_titansagent")
                        .when(Common.leader(AGENT))
                        .scoredBy((context, argument) -> bestCancel(context) > 0 ? 1 : 0)
                        .then((context, argument) -> context.memory().put(USED_KEY, context.turnKey())),
                ButtonChoice.of(
                                "take the hit off with Tellurian",
                                ASSIGN_WITH.keySet().toArray(String[]::new))
                        .when(context -> context.memory()
                                .get(USED_KEY)
                                .filter(context.turnKey()::equals)
                                .isPresent())
                        .scoredBy((context, argument) ->
                                argument.endsWith(INTERLOCKING) || !isInActiveSystem(context, argument) ? 0 : 1)
                        .then((context, argument) -> context.memory().remove(USED_KEY)));
    }

    private static double bestCancel(AiTurnContext context) {
        double best = 0;
        for (AiPrompt prompt : Prompts.thisTurn(context)) {
            for (PromptButton button : prompt.enabledButtons()) {
                best = Math.max(best, cancelValue(context, prompt, button));
            }
        }
        return best;
    }

    private static double cancelValue(AiTurnContext context, AiPrompt prompt, PromptButton button) {
        String handler = button.handlerId();
        String prefix = ASSIGN_WITH.keySet().stream()
                .filter(handler::startsWith)
                .findFirst()
                .orElse("");
        if (prefix.isEmpty() || handler.endsWith(INTERLOCKING) || !assignsOwnHits(context, prompt, prefix)) return 0;
        String argument = handler.substring(prefix.length());
        Tile tile = context.game().getTileByPosition(Worth.tokens(argument).getFirst());
        if (tile == null || !isInActiveSystem(context, argument)) return 0;
        int hits = Worth.number(Worth.tokens(argument).get(1), 0);
        if (GROUND.equals(prefix)) {
            String planet = argument.split("_", 3)[2];
            return isClose(context, tile, planet) ? 1 : 0;
        }
        if (!prefix.contains("Space") && !prefix.contains("Offense")) return 1;
        return HitCost.ofLast(context.seat(), BoardView.space(tile), hits) >= MIN_SAVED
                        || isClose(context, tile, BoardView.SPACE)
                ? 1
                : 0;
    }

    private static boolean assignsOwnHits(AiTurnContext context, AiPrompt prompt, String cancelPrefix) {
        return prompt.firstEnabled(button -> button.isOwnedBy(context.faction())
                        && button.handlerId().startsWith(ASSIGN_WITH.get(cancelPrefix)))
                .isPresent();
    }

    private static boolean isInActiveSystem(AiTurnContext context, String argument) {
        return argument.startsWith(context.game().getActiveSystem() + "_");
    }

    private static boolean isClose(AiTurnContext context, Tile tile, String holder) {
        OptionalDouble loss = CombatForecast.lossChance(context.game(), context.seat(), tile.getPosition(), holder);
        return loss.isPresent() && loss.getAsDouble() >= CLOSE_LOW && loss.getAsDouble() <= CLOSE_HIGH;
    }
}
