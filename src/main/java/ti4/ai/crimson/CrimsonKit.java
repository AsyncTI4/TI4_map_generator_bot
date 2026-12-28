package ti4.ai.crimson;

import java.util.ArrayList;
import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.KitLeaders;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.HomesickPhantom;
import ti4.game.Tile;
import ti4.helpers.Constants;

public final class CrimsonKit implements FactionKit {

    private static final double BREACH_VALUE = 0.8;

    @Override
    public List<ButtonChoice> choices() {
        List<ButtonChoice> choices = new ArrayList<>(KitLeaders.whenOn(AhkRavin.choices()));
        choices.addAll(List.of(
                ButtonChoice.of("remove the active breach", "statusRemoveBreach_")
                        .when(Common.ability("incursion").negate()),
                ButtonChoice.of("place an active breach", "placeBreach_").scoredBy(CrimsonKit::breachSite),
                ButtonChoice.of("flip a breach", "flipBreach_")
                        .scoredBy((context, argument) ->
                                hasInactiveBreach(context, argument) ? 2 + breachSite(context, argument) : 0),
                ButtonChoice.of("place an inactive breach", "placeInactiveBreach_")
                        .scoredBy(CrimsonKit::breachSite)));
        choices.addAll(HomesickPhantom.choices());
        choices.addAll(RebellionWash.choices());
        return choices;
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                KitLeaders.whenOn(AhkRavin.ability()),
                ComponentAbility.breakthrough(
                        "Resonance Generator",
                        "crimsonbt",
                        context -> Net.free(
                                Worth.ownTiles(context.game(), context.seat()).stream()
                                                .anyMatch(
                                                        tile -> !tile.isHomeSystem(context.game()) && !isBreached(tile))
                                        ? BREACH_VALUE
                                        : 0)));
    }

    private static double breachSite(AiTurnContext context, String argument) {
        Tile tile = context.game().getTileByPosition(Worth.tokens(argument).getFirst());
        if (tile == null || isBreached(tile)) return tile == null ? 0 : 0.05;
        double own = Worth.everything(context.seat(), tile);
        return BoardView.hasEnemyShips(context.game(), context.seat(), tile) && own == 0 ? 0 : 0.5 + own;
    }

    private static boolean isBreached(Tile tile) {
        return tile.getSpaceUnitHolder().getTokenList().stream()
                .anyMatch(token ->
                        Constants.TOKEN_BREACH_ACTIVE.equals(token) || Constants.TOKEN_BREACH_INACTIVE.equals(token));
    }

    private static boolean hasInactiveBreach(AiTurnContext context, String argument) {
        Tile tile = context.game().getTileByPosition(Worth.tokens(argument).getFirst());
        return tile != null && tile.getSpaceUnitHolder().getTokenList().contains(Constants.TOKEN_BREACH_INACTIVE);
    }
}
