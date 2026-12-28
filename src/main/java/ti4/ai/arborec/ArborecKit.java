package ti4.ai.arborec;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.ComponentAbility;
import ti4.ai.component.ComponentAbility.Net;
import ti4.ai.component.FactionKit;
import ti4.ai.component.ProductionPrompts;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.ai.tactical.ProductionPlanner;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

public final class ArborecKit implements FactionKit {

    private static final String AGENT = "arborecagent";
    private static final int WANTED_MECHS = 4;
    private static final int HERO_RESOURCES = 8;
    private static final double HERO_SHARE = 0.35;
    private static final Map<UnitType, UnitType> UPGRADES = Map.of(
            UnitType.Fighter, UnitType.Cruiser,
            UnitType.Destroyer, UnitType.Carrier,
            UnitType.Cruiser, UnitType.Dreadnought);

    @Override
    public List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("replace an infantry with a mech through Mitosis", "mitosisMech")
                        .when(Common.ability("mitosis"))
                        .scoredBy((context, argument) -> mechsLeft(context) ? 1 : 0),
                ButtonChoice.of("grow an infantry through Mitosis", "mitosisInf")
                        .when(Common.ability("mitosis")),
                ButtonChoice.of("place the Mitosis mech", "mitoMechPlacement_").scoredBy(ArborecKit::mechSite),
                ButtonChoice.of("use Letani Ospha for itself", "exhaustAgent_arborecagent_")
                        .when(Common.agentHolder(AGENT))
                        .scoredBy(Common::onSelf),
                ButtonChoice.of("choose the system with the best ship to grow", "arboAgentIn_")
                        .scoredBy((context, position) -> Worth.tile(context.game(), position)
                                .map(tile -> bestUpgrade(context.seat(), tile))
                                .orElse(0.0)),
                ButtonChoice.of("choose the ship to grow", "arboAgentOn_").scoredBy(ArborecKit::upgradeOf),
                ButtonChoice.of("grow the most expensive ship", "arboAgentPutShip_")
                        .scoredBy((context, argument) -> Worth.unitType(argument)
                                .map(type -> Worth.unit(context.seat(), type))
                                .orElse(0.0)),
                ButtonChoice.of("produce a unit with Dirzuga Rophal", "arboCommanderBuild_")
                        .when(Common.unlocked("arboreccommander"))
                        .scoredBy(ArborecKit::commanderBuild)
                        .otherwise(ButtonChoice.DELETE),
                ButtonChoice.of("produce with Letani Miasmiala", "arboHeroBuild_")
                        .scoredBy(ArborecKit::heroBuild)
                        .otherwise(ButtonChoice.DELETE)
                        .repeated(),
                ButtonChoice.of("take back the least useful token with Psychospore", "resolvePsychospore_")
                        .scoredBy((context, position) -> 1 + reach(context, position)));
    }

    @Override
    public List<ComponentAbility> abilities() {
        return List.of(
                ComponentAbility.agent(
                        "Letani Ospha",
                        AGENT,
                        context -> Net.free(Worth.ownTiles(context.game(), context.seat()).stream()
                                .mapToDouble(tile -> bestUpgrade(context.seat(), tile))
                                .max()
                                .orElse(0))),
                ComponentAbility.hero("Letani Miasmiala", "arborechero", ArborecKit::heroGain),
                ComponentAbility.breakthrough(
                        "Psychospore",
                        "arborecbt",
                        context -> Net.free(
                                context.game().getTileMap().values().stream()
                                                .anyMatch(tile -> psychosporeSite(context.seat(), tile))
                                        ? Worth.TOKEN
                                        : 0)));
    }

    private static boolean mechsLeft(AiTurnContext context) {
        return Common.ownUnits(context.game(), context.seat(), UnitType.Mech) < WANTED_MECHS
                && Common.ownUnits(context.game(), context.seat(), UnitType.Infantry) > 0;
    }

    private static double mechSite(AiTurnContext context, String argument) {
        List<String> tokens = Worth.tokens(argument);
        if (tokens.size() < 2 || "space".equals(tokens.get(1))) return 0.05;
        return Math.max(0.1, Common.groundDrop(context, "mech_" + tokens.get(1)));
    }

    static double bestUpgrade(Player seat, Tile tile) {
        return UPGRADES.keySet().stream()
                .filter(type -> BoardView.count(BoardView.space(tile), seat, type) > 0)
                .mapToDouble(type -> upgrade(seat, tile, type))
                .max()
                .orElse(0);
    }

    private static double upgrade(Player seat, Tile tile, UnitType type) {
        if (type == UnitType.Fighter && Common.freeFleetRoom(seat, tile) < 1) return 0;
        return Math.max(0, Worth.unit(seat, UPGRADES.get(type)) - Worth.unit(seat, type));
    }

    private static double upgradeOf(AiTurnContext context, String argument) {
        Optional<Tile> tile = Worth.tile(context.game(), argument);
        Optional<UnitType> type = Worth.unitType(argument.substring(argument.indexOf('_') + 1));
        if (tile.isEmpty() || type.isEmpty() || !UPGRADES.containsKey(type.get())) return 0.01;
        double repaired = argument.contains("damaged") ? 0.5 : 0;
        return 0.01 + repaired + upgrade(context.seat(), tile.get(), type.get());
    }

    private static double commanderBuild(AiTurnContext context, String argument) {
        return Worth.tile(context.game(), argument)
                .map(tile -> 0.3 + ProductionPrompts.netValue(context.game(), context.seat(), tile))
                .orElse(0.0);
    }

    private static double heroGain(AiTurnContext context) {
        int spendable = ProductionPlanner.spendableResources(context.game(), context.seat());
        return spendable >= HERO_RESOURCES ? HERO_SHARE * spendable : 0;
    }

    private static double heroBuild(AiTurnContext context, String position) {
        return Worth.tile(context.game(), position)
                .map(tile -> ProductionPlanner.plan(context.game(), context.seat(), tile).orders().stream()
                        .mapToDouble(order -> order.value())
                        .sum())
                .orElse(0.0);
    }

    private static boolean psychosporeSite(Player seat, Tile tile) {
        return tile.hasPlayerCC(seat)
                && BoardView.planets(tile).stream().anyMatch(planet -> BoardView.groundForces(planet, seat) > 0);
    }

    private static double reach(AiTurnContext context, String position) {
        return Worth.tile(context.game(), position)
                .map(tile -> Worth.fleet(context.seat(), tile))
                .orElse(0.0);
    }
}
