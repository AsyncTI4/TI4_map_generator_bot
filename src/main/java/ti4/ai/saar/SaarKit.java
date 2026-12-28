package ti4.ai.saar;

import java.util.List;
import java.util.Set;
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
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;

public final class SaarKit implements FactionKit {

    private static final Set<UnitType> SWARM = Set.of(UnitType.Infantry, UnitType.Fighter);
    private static final double HIT_CHANCE = 0.7;
    private static final int MAX_BARRAGE = 5;
    private static final double RESOURCE = 0.8;

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("produce a unit with Chaos Mapping", "startChaosMapping")
                        .when(context -> context.seat().hasTech("cm") && context.isActivePlayer())
                        .scoredBy((context, argument) -> chaosMapping(context)),
                ButtonChoice.of("produce where the unit helps most", "produceOneUnitInTile_")
                        .scoredBy((context, argument) -> argument.endsWith("_chaosM")
                                ? Worth.tile(context.game(), argument)
                                        .map(tile ->
                                                2 + ProductionPrompts.netValue(context.game(), context.seat(), tile))
                                        .orElse(0.0)
                                : 0),
                ButtonChoice.of("spend a trade good on a mech", "saarMechRes_")
                        .when(context -> context.seat().getTg() > 0)
                        .otherwise(ButtonChoice.DELETE),
                ButtonChoice.of("strike with Gurno Aggero", "saarHeroResolution_")
                        .scoredBy((context, position) -> Worth.tile(context.game(), position)
                                .map(tile -> 0.01 + swarm(context.game(), context.seat(), tile))
                                .orElse(0.0)),
                ButtonChoice.of("choose the player to bombard", "deorbitBarrageTarget_")
                        .scoredBy((context, faction) -> Common.strongestRival(context, faction)),
                ButtonChoice.of("choose the planet to bombard", "deorbitBarragePlanet_")
                        .scoredBy((context, planet) -> 0.01 + groundValue(context, planet)),
                ButtonChoice.of("spend spare resources on Deorbit Barrage", "deorbitBarrageResource_")
                        .scoredBy(SaarKit::barrageSize));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.hero("Gurno Aggero", "saarhero", context -> heroGain(context)),
                ComponentAbility.breakthrough("Deorbit Barrage", "saarbt", SaarKit::barrage));
    }

    private static double chaosMapping(AiTurnContext context) {
        return ButtonHelper.getTilesOfUnitsWithProduction(context.seat(), context.game()).stream()
                .mapToDouble(tile -> ProductionPrompts.netValue(context.game(), context.seat(), tile))
                .max()
                .orElse(0);
    }

    static double swarm(Game game, Player seat, Tile tile) {
        return Worth.damage(
                game,
                seat,
                tile,
                (other, where) -> where.getUnitHolders().values().stream()
                        .mapToDouble(holder -> Worth.units(other, holder, SWARM))
                        .sum());
    }

    private static double heroGain(AiTurnContext context) {
        Game game = context.game();
        Player seat = context.seat();
        return Common.tiles(game)
                .filter(tile -> BoardView.countInTile(tile, seat, UnitType.Spacedock) > 0)
                .flatMap(tile -> Adjacency.of(game, seat).forEffects().from(tile.getPosition()).stream())
                .distinct()
                .map(game::getTileByPosition)
                .filter(tile -> tile != null)
                .mapToDouble(tile -> swarm(game, seat, tile))
                .max()
                .orElse(0);
    }

    private static double groundValue(AiTurnContext context, String name) {
        return Worth.planet(context.game(), name)
                .map(planet -> Worth.rivals(
                        context.game(),
                        context.seat(),
                        (other, weight) ->
                                weight * Worth.units(other, planet, Set.of(UnitType.Infantry, UnitType.Mech))))
                .orElse(0.0);
    }

    private static double barrageSize(AiTurnContext context, String argument) {
        int spent = Integer.parseInt(Worth.tokens(argument).getLast());
        if (spent == 0) return 0.01;
        int targets = Worth.planet(context.game(), argument)
                .map(planet -> enemies(context, planet))
                .orElse(0);
        boolean spare = spent <= MAX_BARRAGE && Common.canSpend(context, spent);
        return spare && spent <= Math.ceil(targets / HIT_CHANCE) ? spent : 0;
    }

    private static int enemies(AiTurnContext context, Planet planet) {
        return context.game().getRealPlayers().stream()
                .filter(other -> other != context.seat())
                .mapToInt(other -> BoardView.groundForces(planet, other))
                .sum();
    }

    private static Net barrage(AiTurnContext context) {
        if (!Common.canSpend(context, 3)) return Net.NONE;
        return new Net(3 * HIT_CHANCE * RESOURCE, 3 * RESOURCE);
    }
}
