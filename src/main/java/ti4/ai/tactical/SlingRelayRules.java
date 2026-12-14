package ti4.ai.tactical;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.brain.Prompts;
import ti4.ai.brain.Prompts.Match;
import ti4.ai.endurance.Endurance;
import ti4.ai.perception.AiPrompt;
import ti4.ai.scoring.PaymentRules;
import ti4.ai.scoring.ScoringReserve;
import ti4.ai.scoring.SpendCost;
import ti4.ai.tactical.ProductionPlanner.BuildOrder;
import ti4.ai.turn.ComponentChoice;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class SlingRelayRules {

    static final String SLING_KEY = "slingRelay|";
    static final String NAME = "Sling Relay";
    private static final String SLING_RELAY = "sr";
    private static final String COMPONENT_ACTION = "componentAction";
    private static final String EXHAUST = "exhaustTech_sr";
    private static final String TILE_PREFIX = "produceOneUnitInTile_";
    private static final String TILE_SUFFIX = "_sling";
    private static final String PLACE_PREFIX = "placeOneNDone_dontskip_";
    private static final String DONE_PREFIX = "deleteButtons_";
    private static final String MENU = "menu";
    private static final String TILE = "tile";
    private static final String UNIT = "unit";
    private static final String DONE = "done";
    private static final String FIELD = "~";
    private static final double STALL_VALUE = 0.5;
    private static final double UNLOCKED_SHIP_VALUE = 1.0;
    private static final double TRADE_GOOD_VALUE = 0.6;

    record Choice(String position, BuildOrder ship) {}

    public static Optional<AiDecision> start(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!ready(context)) return Optional.empty();
        return best(context.game(), context.seat())
                .flatMap(choice -> open(context, thisTurn, choice, "instead of passing"));
    }

    public static Optional<ComponentChoice> option(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!ready(context) || componentMenu(context, thisTurn).isEmpty()) return Optional.empty();
        double perResource = ProductionPlanner.fillerValuePerResource(context.game());
        return bestAction(context.game(), context.seat(), perResource, 0)
                .map(choice -> new ComponentChoice(
                        NAME,
                        actionValue(choice, perResource, 0),
                        0,
                        false,
                        (turn, prompts) -> open(turn, prompts, choice, actionReason(choice))));
    }

    public static Optional<AiDecision> insteadOfTacticalAction(AiTurnContext context, List<AiPrompt> thisTurn) {
        if (!ready(context)) return Optional.empty();
        Game game = context.game();
        Player seat = context.seat();
        double perResource = ProductionPlanner.fillerValuePerResource(game);
        double stall = Stall.value(game, seat);
        Optional<Choice> choice = bestAction(game, seat, perResource, stall);
        if (choice.isEmpty()) return Optional.empty();
        double sling = actionValue(choice.get(), perResource, stall);
        Optional<TacticalPlan> plan = TacticalRules.rememberedPlan(context).or(() -> {
            Optional<TacticalPlan> computed = TacticalPlanner.best(game, seat);
            computed.ifPresent(found -> TacticalRules.remember(context, found));
            return computed;
        });
        if (plan.isPresent() && plan.get().score() >= sling) return Optional.empty();
        return open(context, thisTurn, choice.get(), actionReason(choice.get()));
    }

    private static boolean ready(AiTurnContext context) {
        return context.seat().hasTechReady(SLING_RELAY) && !context.memory().has(SLING_KEY + context.turnKey());
    }

    static Optional<Choice> bestAction(Game game, Player seat, double perResource, double stall) {
        return options(game, seat).max(Comparator.comparingDouble(option -> actionValue(option, perResource, stall)));
    }

    static double actionValue(Choice choice, double perResource, double stall) {
        BuildOrder ship = choice.ship();
        double value = ship.value() - perResource * ship.cost() + stall;
        return ship.scoring() ? value + UNLOCKED_SHIP_VALUE : value;
    }

    private static String actionReason(Choice choice) {
        return choice.ship().scoring() ? "for an objective, without locking it" : "and wait and see";
    }

    private static Optional<Match> componentMenu(AiTurnContext context, List<AiPrompt> thisTurn) {
        return Prompts.owned(thisTurn, context.faction(), COMPONENT_ACTION::equals);
    }

    private static Optional<AiDecision> open(
            AiTurnContext context, List<AiPrompt> thisTurn, Choice choice, String reason) {
        Optional<Match> component = componentMenu(context, thisTurn);
        BuildOrder ship = choice.ship();
        String cost = String.valueOf((int) Math.ceil(ship.cost()));
        component.ifPresent(match -> context.memory()
                .put(SLING_KEY + context.turnKey(), String.join(FIELD, MENU, choice.position(), ship.unitId(), cost)));
        return component.map(match -> match.press("produce a " + ship.unitId() + " with Sling Relay " + reason));
    }

    public static Optional<AiDecision> next(AiTurnContext context) {
        String key = SLING_KEY + context.turnKey();
        String[] state =
                StringUtils.splitPreserveAllTokens(context.memory().get(key).orElse(""), FIELD);
        if (state == null || state.length != 4 || !StringUtils.isNumeric(state[3])) return Optional.empty();
        String position = state[1];
        String unit = state[2];
        String cost = state[3];
        List<AiPrompt> visible = Prompts.newestFirst(context.prompts());
        return switch (state[0]) {
            case MENU ->
                advance(
                                context,
                                key,
                                String.join(FIELD, TILE, position, unit, cost),
                                Prompts.owned(visible, context.faction(), EXHAUST::equals))
                        .map(match -> match.press("exhaust Sling Relay"));
            case TILE ->
                advance(
                                context,
                                key,
                                String.join(FIELD, UNIT, position, unit, cost),
                                Prompts.unowned(visible, (TILE_PREFIX + position + TILE_SUFFIX)::equals))
                        .map(match -> match.press("produce in " + position));
            case UNIT -> placeShip(context, key, visible, position, unit, Integer.parseInt(cost));
            default -> Optional.empty();
        };
    }

    private static Optional<Match> advance(AiTurnContext context, String key, String next, Optional<Match> found) {
        found.ifPresent(match -> context.memory().put(key, next));
        return found;
    }

    private static Optional<AiDecision> placeShip(
            AiTurnContext context, String key, List<AiPrompt> visible, String position, String unit, int cost) {
        String handler = PLACE_PREFIX + unit + "_" + position;
        Optional<Match> place = Prompts.owned(visible, context.faction(), handler::equals);
        if (place.isEmpty()) return Optional.empty();
        context.memory().put(key, DONE);
        ScoringReserve.planAfterReserve(context.game(), context.seat(), SpendCost.resources(cost))
                .ifPresent(payment -> PaymentRules.expect(context, "Sling Relay", payment, DONE_PREFIX + handler));
        return Optional.of(place.get().press("produce a " + unit + " with Sling Relay"));
    }

    static Optional<Choice> best(Game game, Player seat) {
        int freeResources = freeResources(game, seat);
        double stall = STALL_VALUE + Endurance.stallBonus(game, seat);
        return options(game, seat)
                .filter(choice -> netValue(choice, freeResources, stall) > 0)
                .max(Comparator.comparingDouble(choice -> netValue(choice, freeResources, stall)));
    }

    private static Stream<Choice> options(Game game, Player seat) {
        int spendable = ProductionPlanner.spendableResources(game, seat);
        return ButtonHelper.getTilesOfPlayersSpecificUnits(game, seat, UnitType.Spacedock).stream()
                .distinct()
                .flatMap(tile -> ProductionPlanner.oneShipOptions(game, seat, tile, spendable).stream()
                        .map(order -> new Choice(tile.getPosition(), order)));
    }

    private static int freeResources(Game game, Player seat) {
        int planetResources = Optional.ofNullable(Helper.getPlayerResourcesAvailable(seat, game))
                .orElse(0);
        return Math.min(ProductionPlanner.spendableResources(game, seat), planetResources);
    }

    private static double netValue(Choice choice, int freeResources, double stall) {
        double tradeGoods = Math.max(0, Math.ceil(choice.ship().cost()) - freeResources);
        return choice.ship().value() + stall - TRADE_GOOD_VALUE * tradeGoods;
    }
}
