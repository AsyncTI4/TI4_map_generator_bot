package ti4.ai.tactical;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.component.ButtonChoice;
import ti4.ai.component.Common;
import ti4.ai.component.Worth;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.CombatModifiers.Side;
import ti4.ai.eval.CommanderGoals;
import ti4.ai.eval.GameHorizon;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class HomesickPhantom {

    private static final String HERO = "crimsonhero";
    private static final Set<UnitType> WARSHIPS =
            Set.of(UnitType.Destroyer, UnitType.Cruiser, UnitType.Dreadnought, UnitType.Warsun);
    private static final double MAX_STORED_COST = 12;
    private static final int SHIPS_LEFT_BEHIND = 1;
    private static final double MIN_WIN_SWING = 0.25;

    public static List<ButtonChoice> choices() {
        return List.of(
                ButtonChoice.of("bring the stored ships into the battle", "purgeRedCreussHero_")
                        .when(Common.unlocked(HERO))
                        .scoredBy((context, position) -> Worth.tile(context.game(), position)
                                .map(tile -> releaseValue(context.game(), context.seat(), tile))
                                .orElse(0.0)),
                ButtonChoice.of("store the new ship on Homesick Phantom", "cloakedFleets_")
                        .when(Common.unlocked(HERO))
                        .when(context -> CommanderGoals.on(context.seat()))
                        .scoredBy((context, argument) -> worthStoring(context, argument) ? 1 : 0)
                        .otherwise(ButtonChoice.DELETE));
    }

    private static double releaseValue(Game game, Player seat, Tile tile) {
        Map<UnitType, Integer> stored = storedShips(seat);
        double cost = BoardView.shipCost(seat.getNombox(), seat);
        if (stored.isEmpty() || !CommanderGoals.on(seat)) return cost;
        Optional<Player> opponent = game.getRealPlayers().stream()
                .filter(other -> other != seat && FoWHelper.playerHasActualShipsInSystem(other, tile))
                .findFirst();
        if (opponent.isEmpty()) return 0;
        double swing = winChance(game, tile, seat, opponent.get(), stored)
                - winChance(game, tile, seat, opponent.get(), Map.of());
        return swing >= MIN_WIN_SWING ? swing * cost : 0;
    }

    private static double winChance(
            Game game, Tile tile, Player seat, Player opponent, Map<UnitType, Integer> reinforcements) {
        UnitHolder space = BoardView.space(tile);
        Map<UnitType, Integer> ships = new EnumMap<>(UnitType.class);
        ships.putAll(BoardView.ships(space, seat));
        reinforcements.forEach((type, count) -> ships.merge(type, count, Integer::sum));
        Side own = new Side(seat, ships);
        Side enemy = new Side(opponent, BoardView.ships(space, opponent));
        return CombatForces.win(
                CombatForces.force(
                        seat,
                        CombatForces.combatants(game, tile, space, own, enemy, CombatForces.damaged(space, own)),
                        false),
                CombatForces.force(
                        opponent,
                        CombatForces.combatants(game, tile, space, enemy, own, CombatForces.damaged(space, enemy)),
                        false),
                game.getActivePlayer() == seat);
    }

    private static boolean worthStoring(AiTurnContext context, String argument) {
        Game game = context.game();
        Player seat = context.seat();
        Optional<Tile> tile = Worth.tile(game, argument);
        Optional<UnitType> ship = Worth.unitType(argument).filter(WARSHIPS::contains);
        if (tile.isEmpty() || ship.isEmpty() || GameHorizon.likelyLastRound(game, seat)) return false;
        double cost = BoardView.shipCost(seat.getNombox(), seat);
        return cost < MAX_STORED_COST
                && BoardView.nonFighterShips(BoardView.space(tile.get()), seat) > SHIPS_LEFT_BEHIND;
    }

    private static Map<UnitType, Integer> storedShips(Player seat) {
        return BoardView.ships(seat.getNombox(), seat);
    }
}
