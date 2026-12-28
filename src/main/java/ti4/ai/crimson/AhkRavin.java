package ti4.ai.crimson;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.Worth;
import ti4.ai.tactical.ShipSwap;
import ti4.ai.tactical.ShipSwap.Swap;
import ti4.helpers.Units.UnitType;

@UtilityClass
class AhkRavin {

    private static final String AGENT = "crimsonagent";
    private static final String MENU = "componentActionRes_leader_" + AGENT;
    private static final String SWAP_KEY = "ahkRavinSwap";
    private static final String FIELD = ";";

    static ComponentAbility ability() {
        return ComponentAbility.agent(
                "Ahk Ravin",
                AGENT,
                context -> Net.free(ShipSwap.best(context.game(), context.seat())
                        .map(Swap::gain)
                        .orElse(0.0)));
    }

    static List<ButtonChoice> choices() {
        Predicate<AiTurnContext> swapping = Common.resolving(MENU);
        return List.of(
                ButtonChoice.of("swap two of its own ships", "exhaustAgent_crimsonagent_")
                        .when(swapping)
                        .scoredBy(Common::onSelf)
                        .then((context, argument) -> remember(context)),
                ButtonChoice.of("choose the first system of the swap", "redcreussAgentPart1_")
                        .when(swapping)
                        .scoredBy((context, position) -> isPart(context, 0, position)),
                ButtonChoice.of("choose the second system of the swap", "redcreussAgentPart2_")
                        .when(swapping)
                        .scoredBy((context, argument) ->
                                isPart(context, 2, Worth.tokens(argument).getLast())),
                ButtonChoice.of("swap the ship", "argentHeroStep4_")
                        .when(swapping)
                        .scoredBy(AhkRavin::isSwappedShip)
                        .otherwise(ButtonChoice.DELETE));
    }

    private static void remember(AiTurnContext context) {
        ShipSwap.best(context.game(), context.seat())
                .ifPresent(swap -> context.memory()
                        .put(
                                SWAP_KEY,
                                String.join(
                                        FIELD,
                                        swap.first(),
                                        swap.fromFirst().name(),
                                        swap.second(),
                                        swap.fromSecond().name())));
    }

    private static Optional<String[]> remembered(AiTurnContext context) {
        return context.memory()
                .get(SWAP_KEY)
                .map(swap -> StringUtils.split(swap, FIELD))
                .filter(parts -> parts.length == 4);
    }

    private static double isPart(AiTurnContext context, int part, String position) {
        return remembered(context).filter(parts -> parts[part].equals(position)).isPresent() ? 1 : 0;
    }

    static double isSwappedShip(AiTurnContext context, String argument) {
        String[] pressed = argument.split("_");
        if (pressed.length < 4) return 0;
        Optional<UnitType> type = Worth.unitType(pressed[3]);
        return remembered(context)
                        .filter(parts -> leaves(parts, 0, pressed[1], type) || leaves(parts, 2, pressed[1], type))
                        .isPresent()
                ? 1
                : 0;
    }

    private static boolean leaves(String[] parts, int side, String origin, Optional<UnitType> type) {
        return parts[side].equals(origin)
                && type.filter(moved -> moved.name().equals(parts[side + 1])).isPresent();
    }
}
