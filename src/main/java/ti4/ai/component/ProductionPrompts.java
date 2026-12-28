package ti4.ai.component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.perception.AiPrompt;
import ti4.ai.perception.PromptButton;
import ti4.ai.scoring.PaymentRules;
import ti4.ai.scoring.ScoringReserve;
import ti4.ai.scoring.SpendCost;
import ti4.ai.tactical.ProductionPlanner;
import ti4.ai.tactical.ProductionPlanner.BuildOrder;
import ti4.ai.tactical.ProductionPlanner.BuildPlan;
import ti4.ai.tactical.TacticalRules;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;

@UtilityClass
public class ProductionPrompts {

    private static final long FRESH_MILLIS = 600_000L;
    private static final Pattern ONE_UNIT = Pattern.compile("placeOneNDone_dontskip[A-Za-z]*_([a-zA-Z0-9]+)_(\\w+)");
    private static final String DONE_PREFIX = "deleteButtons_";
    private static final String PLAN_KEY = "componentBuild|";
    private static final String ONE_KEY = "componentUnit|";

    private record Offer(PromptButton button, BuildOrder order) {}

    public static Optional<AiDecision> next(AiTurnContext context, List<String> sources) {
        List<AiPrompt> fresh = fresh(context);
        for (String source : sources) {
            Optional<AiDecision> built = build(context, fresh, source, "");
            if (built.isPresent()) return built;
        }
        return produceOne(context, fresh);
    }

    public static Optional<AiDecision> nextAt(AiTurnContext context, String source, String position) {
        return build(context, fresh(context), source, position);
    }

    private static List<AiPrompt> fresh(AiTurnContext context) {
        return Prompts.newestFirst(context.prompts()).stream()
                .filter(prompt -> context.now() - prompt.createdAtMillis() <= FRESH_MILLIS)
                .toList();
    }

    private static Optional<AiDecision> build(
            AiTurnContext context, List<AiPrompt> prompts, String source, String only) {
        Optional<Match> done = Prompts.owned(
                prompts,
                context.faction(),
                id -> isDone(context.game(), id, source) && (only.isEmpty() || only.equals(positionOf(id, source))));
        if (done.isEmpty()) return TacticalRules.payForUnits(context, ownThisTurn(context, prompts), source);
        String position = positionOf(done.get().button().handlerId(), source);
        String key = PLAN_KEY + source + "|" + position + "|" + context.turnKey();
        if (!context.memory().has(key)) {
            Tile tile = context.game().getTileByPosition(position);
            context.memory()
                    .put(
                            key,
                            ProductionPlanner.plan(context.game(), context.seat(), tile)
                                    .encode());
        }
        Optional<BuildPlan> plan = context.memory().get(key).flatMap(BuildPlan::decode);
        return TacticalRules.placeUnits(context, prompts, source, position, plan);
    }

    private static List<AiPrompt> ownThisTurn(AiTurnContext context, List<AiPrompt> prompts) {
        return prompts.stream()
                .filter(prompt -> Prompts.createdThisTurn(context, prompt))
                .filter(prompt -> !isAddressedToAnother(context, prompt))
                .toList();
    }

    private static boolean isAddressedToAnother(AiTurnContext context, AiPrompt prompt) {
        return !Prompts.mentions(prompt, context.seat())
                && context.game().getRealPlayers().stream().anyMatch(player -> Prompts.mentions(prompt, player));
    }

    private static boolean isDone(Game game, String handler, String source) {
        return handler.startsWith(DONE_PREFIX + source + "_")
                && game.getTileByPosition(positionOf(handler, source)) != null;
    }

    private static String positionOf(String handler, String source) {
        return handler.substring((DONE_PREFIX + source + "_").length());
    }

    private static Optional<AiDecision> produceOne(AiTurnContext context, List<AiPrompt> prompts) {
        for (AiPrompt prompt : prompts) {
            String key = ONE_KEY + prompt.key();
            if (context.memory().has(key)) continue;
            Optional<Offer> best = prompt.enabledButtons().stream()
                    .filter(button -> button.isOwnedBy(context.faction()) && !context.alreadyPressed(prompt, button))
                    .flatMap(button -> offer(context, button).stream())
                    .max(Comparator.comparingDouble(offer -> offer.order().value()));
            if (best.isEmpty()) continue;
            context.memory().put(key, "pressed");
            PromptButton button = best.get().button();
            ScoringReserve.planAfterReserve(context.game(), context.seat(), cost(best.get()))
                    .ifPresent(payment -> PaymentRules.expect(
                            context, "one produced unit", payment, DONE_PREFIX + button.handlerId()));
            return Optional.of(AiDecision.press(
                    prompt, button, "produce a " + best.get().order().unitId()));
        }
        return Optional.empty();
    }

    private static SpendCost cost(Offer offer) {
        return SpendCost.resources((int) Math.ceil(offer.order().cost()));
    }

    private static Optional<Offer> offer(AiTurnContext context, PromptButton button) {
        Matcher matcher = ONE_UNIT.matcher(button.handlerId());
        if (!matcher.matches()) return Optional.empty();
        Tile tile = context.game().getTileByPosition(matcher.group(2));
        if (tile == null) return Optional.empty();
        String unit = matcher.group(1);
        return bestUnits(context.game(), context.seat(), tile).stream()
                .filter(order -> order.unitId().equals(unit))
                .findFirst()
                .map(order -> new Offer(button, order));
    }

    public static List<BuildOrder> bestUnits(Game game, Player seat, Tile tile) {
        return ProductionPlanner.oneShipOptions(game, seat, tile, ProductionPlanner.spendableResources(game, seat));
    }

    public static double netValue(Game game, Player seat, Tile tile) {
        double perResource = ProductionPlanner.fillerValuePerResource(game);
        return bestUnits(game, seat, tile).stream()
                .mapToDouble(order -> order.value() - perResource * order.cost())
                .max()
                .orElse(-1);
    }
}
