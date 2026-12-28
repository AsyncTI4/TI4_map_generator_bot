package ti4.ai.argent;

import java.util.List;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.FleetRelocation;
import ti4.ai.tactical.FleetRelocation.Route;

@UtilityClass
class MirikAunSissiri {

    private static final String HERO = "argenthero";
    private static final String MENU = "componentActionRes_leader_" + HERO;
    private static final String ROUTE_KEY = "mirikAunSissiri";
    private static final String SPACE = "_" + BoardView.SPACE + "_";

    static ComponentAbility ability() {
        return ComponentAbility.hero(
                "Mirik Aun Sissiri",
                HERO,
                context -> FleetRelocation.toOwnTokens(context.game(), context.seat()).stream()
                        .mapToDouble(Route::gain)
                        .sum());
    }

    static List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("move the whole fleet over", "argentHeroStep4_")
                        .when(Common.resolving(MENU))
                        .scoredBy(MirikAunSissiri::unitOnTheRoute)
                        .sameButtonAgain()
                        .otherwise(ButtonChoice.DELETE),
                ButtonChoice.of("bring the fleet that is needed there", "argentHeroStep3_")
                        .when(Common.resolving(MENU))
                        .scoredBy(MirikAunSissiri::originGain)
                        .repeated()
                        .otherwise(ButtonChoice.DELETE)
                        .then((context, argument) -> context.memory().put(ROUTE_KEY, argument)),
                ButtonChoice.of("reinforce the most exposed system", "argentHeroStep2_")
                        .when(Common.resolving(MENU))
                        .scoredBy(MirikAunSissiri::destinationGain)
                        .repeated()
                        .otherwise(ButtonChoice.DELETE));
    }

    private static double destinationGain(AiTurnContext context, String destination) {
        return FleetRelocation.toOwnTokens(context.game(), context.seat()).stream()
                .filter(route -> route.destination().equals(destination))
                .mapToDouble(Route::gain)
                .max()
                .orElse(0);
    }

    private static double originGain(AiTurnContext context, String argument) {
        return FleetRelocation.toOwnTokens(context.game(), context.seat()).stream()
                .filter(route -> argument.equals(route.destination() + "_" + route.origin()))
                .mapToDouble(Route::gain)
                .max()
                .orElse(0);
    }

    private static double unitOnTheRoute(AiTurnContext context, String argument) {
        return context.memory()
                        .get(ROUTE_KEY)
                        .filter(route -> route.equals(StringUtils.substringBefore(argument, SPACE)))
                        .isPresent()
                ? 1
                : 0;
    }
}
