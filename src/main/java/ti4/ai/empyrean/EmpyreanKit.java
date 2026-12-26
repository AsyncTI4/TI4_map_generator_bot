package ti4.ai.empyrean;

import java.util.List;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.FactionKit;
import ti4.ai.component.FreeTokens;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.game.Tile;
import ti4.model.MapPositionMapper;

public final class EmpyreanKit implements FactionKit {

    private static final double FRONTIER_VALUE = 1.5;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("gain a token with Acamar", "exhaustAgent_empyreanagent")
                        .when(Common.agentHolder("empyreanagent"))
                        .when(context -> context.isActivePlayer())
                        .then((context, argument) -> FreeTokens.expect(context, 1)),
                ButtonChoice.of("explore the frontier token", "exploreFront_")
                        .when(Common.resolving("componentActionRes_leader_empyreanhero"))
                        .repeated(),
                ButtonChoice.of("place a void tether", "newVoidTether_").when(Common.breakthrough("empyreanbt")),
                ButtonChoice.of("tether the border with the most dangerous neighbour", "placeVoidTether_")
                        .when(Common.breakthrough("empyreanbt"))
                        .scoredBy(EmpyreanKit::tether));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(ComponentAbility.hero(
                "Multiverse Shift",
                "empyreanhero",
                context -> FRONTIER_VALUE
                        * Common.tiles(context.game())
                                .filter(tile -> tile.getPlanetUnitHolders().isEmpty())
                                .filter(tile -> BoardView.hasOwnShips(context.seat(), tile))
                                .count()));
    }

    private static double tether(AiTurnContext context, String argument) {
        List<String> parts = Worth.tokens(argument);
        int direction = Integer.parseInt(parts.getLast());
        List<String> around = MapPositionMapper.getAdjacentTilePositions(parts.getFirst());
        if (direction >= around.size()) return 0;
        Tile neighbour = context.game().getTileByPosition(around.get(direction));
        if (neighbour == null) return 0;
        return 0.1 + Worth.damage(context.game(), context.seat(), neighbour, Worth::fleet);
    }
}
