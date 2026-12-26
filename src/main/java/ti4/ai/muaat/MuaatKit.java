package ti4.ai.muaat;

import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.Stream;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.ProductionPrompts;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

public final class MuaatKit implements FactionKit {

    private static final String AGENT = "muaatagent";
    private static final String COMMANDER = "muaatcommander";
    private static final double NOVA_KEEP = 2.0;
    private static final double AVERNUS_BASE = 1.0;
    private static final double FORWARD_UNITS = 0.5;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("star forge where the units help most", "starforgeTile_")
                        .when(Common.ability("star_forge"))
                        .scoredBy((context, position) -> Worth.tile(context.game(), position)
                                .map(tile -> 0.1 + forgeValue(context.seat(), tile))
                                .orElse(0.0)),
                ButtonChoice.of("star forge the better unit", "starforge_")
                        .when(Common.ability("star_forge"))
                        .scoredBy(MuaatKit::forgeUnit),
                ButtonChoice.of("gain a trade good with Magmus", "gain1tgFromMuaatCommander")
                        .when(Common.unlocked(COMMANDER)),
                ButtonChoice.of("use Umbat for itself", "exhaustAgent_muaatagent_")
                        .when(Common.agentHolder(AGENT))
                        .scoredBy(Common::onSelf),
                ButtonChoice.of("produce with Umbat", "umbatTile_")
                        .scoredBy((context, position) -> Worth.tile(context.game(), position)
                                .map(tile -> 1 + ProductionPrompts.netValue(context.game(), context.seat(), tile))
                                .orElse(0.0)),
                ButtonChoice.of("detonate the Nova Seed", "novaSeed_")
                        .when(Common.unlocked("muaathero"))
                        .scoredBy(MuaatKit::nova),
                ButtonChoice.of("place Avernus", "placeAvernus_").scoredBy(MuaatKit::avernusSite),
                ButtonChoice.of("move Avernus with the war sun", "moveAvernus_")
                        .when(context -> context.seat().hasUnlockedBreakthrough("muaatbt"))
                        .scoredBy(MuaatKit::avernusMove));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.ability(
                        "Star Forge",
                        "starForge",
                        context -> context.seat().hasAbility("star_forge")
                                && context.seat().getStrategicCC() > 0
                                && shipTiles(context, UnitType.Warsun).findAny().isPresent(),
                        context -> tokenNet(
                                context,
                                shipTiles(context, UnitType.Warsun)
                                        .mapToDouble(tile -> forgeValue(context.seat(), tile))
                                        .max()
                                        .orElse(0))),
                ComponentAbility.ability(
                        "The Inferno",
                        "muaatFS",
                        context -> context.seat().hasUnit("muaat_flagship")
                                && context.seat().getStrategicCC() > 0
                                && shipTiles(context, UnitType.Flagship).anyMatch(tile -> hasRoom(context, tile)),
                        context -> tokenNet(context, Worth.unit(context.seat(), UnitType.Cruiser) + FORWARD_UNITS)),
                ComponentAbility.agent(
                        "Umbat",
                        AGENT,
                        context -> Net.free(Math.max(
                                0,
                                Stream.concat(
                                                shipTiles(context, UnitType.Warsun),
                                                shipTiles(context, UnitType.Flagship))
                                        .mapToDouble(tile ->
                                                ProductionPrompts.netValue(context.game(), context.seat(), tile))
                                        .max()
                                        .orElse(0)))));
    }

    private static Net tokenNet(AiTurnContext context, double value) {
        OptionalDouble cost = Common.strategyTokenCost(context);
        if (cost.isEmpty()) return Net.NONE;
        double commander = context.seat().hasLeaderUnlocked(COMMANDER) ? 1 : 0;
        return ComponentAbility.forStrategyToken(value + commander, cost.getAsDouble());
    }

    private static Stream<Tile> shipTiles(AiTurnContext context, UnitType type) {
        return Common.tiles(context.game())
                .filter(tile -> BoardView.count(BoardView.space(tile), context.seat(), type) > 0);
    }

    private static boolean hasRoom(AiTurnContext context, Tile tile) {
        return Common.freeFleetRoom(context.seat(), tile) >= 1;
    }

    static double forgeValue(Player seat, Tile tile) {
        return FORWARD_UNITS + Math.max(fighters(seat, tile), destroyer(seat, tile));
    }

    private static double fighters(Player seat, Tile tile) {
        return Worth.unit(seat, UnitType.Fighter) * Math.min(2, Common.freeCapacity(seat, tile));
    }

    private static double destroyer(Player seat, Tile tile) {
        return Common.freeFleetRoom(seat, tile) >= 1 ? Worth.unit(seat, UnitType.Destroyer) : 0;
    }

    private static double forgeUnit(AiTurnContext context, String argument) {
        return Worth.tile(context.game(), argument)
                .map(tile -> argument.startsWith("destroyer")
                        ? 0.01 + destroyer(context.seat(), tile)
                        : 0.02 + fighters(context.seat(), tile))
                .orElse(0.0);
    }

    static double nova(AiTurnContext context, String position) {
        Game game = context.game();
        Player seat = context.seat();
        return Worth.tile(game, position)
                .map(tile -> Worth.damage(
                                game,
                                seat,
                                tile,
                                (other, where) -> Worth.everything(other, where) + planetsOf(game, other, where))
                        - planetsOf(game, seat, tile)
                        - Worth.everything(seat, tile)
                        + Worth.fleet(seat, tile)
                        - NOVA_KEEP)
                .orElse(0.0);
    }

    private static double planetsOf(Game game, Player owner, Tile tile) {
        return BoardView.planets(tile).stream()
                .filter(planet -> BoardView.controller(game, planet.getName()) == owner)
                .mapToDouble(BoardView::planetValue)
                .sum();
    }

    private static double avernusSite(AiTurnContext context, String position) {
        return Worth.tile(context.game(), position)
                .map(tile -> BoardView.hasEnemyUnits(context.game(), context.seat(), tile)
                        ? 0.1
                        : AVERNUS_BASE
                                + planetsOf(context.game(), context.seat(), tile)
                                + 0.2 * Worth.fleet(context.seat(), tile))
                .orElse(0.0);
    }

    private static double avernusMove(AiTurnContext context, String position) {
        return Worth.tile(context.game(), position)
                .filter(tile -> !BoardView.hasEnemyShips(context.game(), context.seat(), tile))
                .map(tile -> 1 + Worth.fleet(context.seat(), tile))
                .orElse(0.0);
    }
}
