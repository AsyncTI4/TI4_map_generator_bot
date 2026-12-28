package ti4.ai.cabal;

import java.util.List;
import java.util.stream.Stream;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

public final class CabalKit implements FactionKit {

    private static final double CAPTURE_CHANCE = 0.3;
    private static final double CAPTURE_SHARE = 0.5;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("capture a unit with The Stillness of Stars", "exhaustAgent_cabalagent_")
                        .when(Common.agentHolder("cabalagent"))
                        .scoredBy(Common::weakestRival),
                ButtonChoice.of("capture the most expensive unit", "cabalAgentCapture_", "cabalVortextCapture_")
                        .scoredBy(Common::priciestUnit),
                ButtonChoice.of("roll for the ships around the dimensional tears", "cabalHeroTile_")
                        .repeated(),
                ButtonChoice.of("start moving The Fracture ingress token", "beginCabalBreakthroughMove")
                        .when(Common.breakthrough("cabalbt")));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.hero("It Feeds on Carrion", "cabalhero", CabalKit::heroGain),
                ComponentAbility.technology("Vortex", "vtx", context -> Net.free(vortexGain(context))));
    }

    private static double heroGain(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        double lost = tearRegion(context)
                .distinct()
                .mapToDouble(tile ->
                        Worth.rivals(game, seat, (other, weight) -> (weight + CAPTURE_SHARE) * bigShips(other, tile)))
                .sum();
        return CAPTURE_CHANCE * lost;
    }

    private static double vortexGain(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        double best = Common.tiles(game)
                .filter(tile -> BoardView.countInTile(tile, seat, UnitType.Spacedock) > 0)
                .flatMap(tile -> Common.neighbours(game, tile))
                .flatMap(tile -> game.getRealPlayers().stream()
                        .filter(other -> other != seat)
                        .flatMap(other -> BoardView.ships(BoardView.space(tile), other).keySet().stream()
                                .map(type -> Worth.unit(other, type))))
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0);
        return CAPTURE_SHARE * best;
    }

    private static Stream<Tile> tearRegion(AiTurnContext context) {
        Game game = context.game();
        return Common.tiles(game)
                .filter(tile -> BoardView.countInTile(tile, context.seat(), UnitType.Spacedock) > 0)
                .flatMap(tile -> Stream.concat(Stream.of(tile), Common.neighbours(game, tile)));
    }

    private static double bigShips(Player other, Tile tile) {
        return Worth.fleet(other, tile)
                - BoardView.count(BoardView.space(tile), other, UnitType.Fighter) * Worth.unit(other, UnitType.Fighter);
    }
}
