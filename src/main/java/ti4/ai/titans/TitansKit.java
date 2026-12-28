package ti4.ai.titans;

import java.util.ArrayList;
import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.FactionKit;
import ti4.ai.component.KitLeaders;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.game.Tile;

public final class TitansKit implements FactionKit {

    private static final double HERO_GAIN = 6;

    @Override
    public List<ButtonChoice> choices() {
        List<ButtonChoice> choices = new ArrayList<>(KitLeaders.whenOn(Tellurian.choices()));
        choices.addAll(List.of(
                ButtonChoice.of("put a sleeper on the planet", "putSleeperOnPlanet_")
                        .when(Common.ability("terragenesis")),
                ButtonChoice.of("wake the sleeper", "replaceSleeperWith_")
                        .scoredBy((context, argument) ->
                                argument.startsWith("mech") ? 1 + (contested(context, argument) ? 2 : 0) : 2),
                ButtonChoice.of("turn a PDS into the flagship", "replacePDSWithFS_")
                        .scoredBy((context, argument) -> 1 + Common.structureSite(context, argument)),
                ButtonChoice.of("attach Ul the Progenitor", "titansHeroPlanet_")
                        .scoredBy(
                                (context, planet) -> context.seat().getPlanets().contains(planet)
                                        ? Common.structureSite(context, planet)
                                        : 0)));
        return choices;
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(ComponentAbility.hero("Geoform", "titanshero", context -> HERO_GAIN));
    }

    private static boolean contested(AiTurnContext context, String argument) {
        Tile tile = context.game().getTileFromPlanet(Worth.tokens(argument).getLast());
        return tile != null && BoardView.hasEnemyShips(context.game(), context.seat(), tile);
    }
}
