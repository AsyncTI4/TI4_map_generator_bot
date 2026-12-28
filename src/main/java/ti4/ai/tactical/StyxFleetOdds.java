package ti4.ai.tactical;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import ti4.ai.brain.DecisionMemo;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.CombatModifiers.Side;
import ti4.ai.eval.CombatOdds.Force;
import ti4.ai.eval.FractureCampaign;
import ti4.ai.eval.FracturePrize;
import ti4.ai.scoring.WinOdds;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class StyxFleetOdds {

    public static final int MAX_DREADNOUGHTS = 5;
    private static final String MEMO = "styx.fleetByOdds";

    public static int dreadnoughts(Game game, Player seat) {
        return DecisionMemo.remember(() -> smallestWinningFleet(game, seat), MEMO, seat, game.getRound());
    }

    public static double takeChance(Game game, Player seat, int dreadnoughts) {
        return takeChance(game, seat, dreadnoughts, FractureCampaign.heavyShips(game, seat));
    }

    private static double takeChance(Game game, Player seat, int dreadnoughts, Map<UnitType, Integer> heavyShips) {
        Optional<Tile> styx = FractureCampaign.styxTile(game);
        if (styx.isEmpty()) return 1;
        Tile tile = styx.get();
        return spaceWin(game, seat, tile, dreadnoughts, heavyShips)
                * groundWin(game, seat, tile, carried(seat, dreadnoughts, heavyShips));
    }

    public static int carried(Player seat, int dreadnoughts) {
        return dreadnoughts * BoardView.capacity(seat, UnitType.Dreadnought)
                + FractureCampaign.CARRIERS * BoardView.capacity(seat, UnitType.Carrier);
    }

    public static int carried(Game game, Player seat, int dreadnoughts) {
        return carried(seat, dreadnoughts, FractureCampaign.heavyShips(game, seat));
    }

    private static int carried(Player seat, int dreadnoughts, Map<UnitType, Integer> heavyShips) {
        return dreadnoughts * BoardView.capacity(seat, UnitType.Dreadnought)
                + FractureCampaign.carriersFor(seat, dreadnoughts, heavyShips)
                        * BoardView.capacity(seat, UnitType.Carrier)
                + FractureCampaign.room(seat, heavyShips);
    }

    private static int smallestWinningFleet(Game game, Player seat) {
        Map<UnitType, Integer> heavyShips = FractureCampaign.heavyShips(game, seat);
        int fewest = heavyShips.isEmpty() ? 1 : 0;
        for (int dreadnoughts = fewest; dreadnoughts < MAX_DREADNOUGHTS; dreadnoughts++) {
            if (takeChance(game, seat, dreadnoughts, heavyShips) >= WinOdds.MAJORITY) return dreadnoughts;
        }
        return MAX_DREADNOUGHTS;
    }

    private static double spaceWin(
            Game game, Player seat, Tile tile, int dreadnoughts, Map<UnitType, Integer> heavyShips) {
        UnitHolder space = BoardView.space(tile);
        Optional<Player> defender = game.getRealPlayersNNeutral().stream()
                .filter(other -> other != seat && !BoardView.ships(space, other).isEmpty())
                .findFirst();
        if (defender.isEmpty()) return 1;
        Map<UnitType, Integer> fleet = new EnumMap<>(UnitType.class);
        fleet.putAll(heavyShips);
        if (dreadnoughts > 0) fleet.put(UnitType.Dreadnought, dreadnoughts);
        int carriers = FractureCampaign.carriersFor(seat, dreadnoughts, heavyShips);
        if (carriers > 0) fleet.put(UnitType.Carrier, carriers);
        Side own = new Side(seat, fleet);
        Side enemy = new Side(defender.get(), BoardView.ships(space, defender.get()));
        Force attack =
                CombatForces.force(seat, CombatForces.combatants(game, tile, space, own, enemy, Map.of()), false);
        Force defence = CombatForces.force(
                defender.get(),
                CombatForces.combatants(game, tile, space, enemy, own, CombatForces.damaged(space, enemy)),
                false);
        return CombatForces.win(attack, defence, true);
    }

    private static double groundWin(Game game, Player seat, Tile tile, int infantry) {
        Optional<Planet> styx = tile.getPlanetUnitHolders().stream()
                .filter(FracturePrize::isStyx)
                .findFirst();
        if (styx.isEmpty()) return 1;
        if (infantry <= 0) return 0;
        return CombatForecast.landingWin(
                game, seat, tile.getPosition(), styx.get().getName(), Map.of(UnitType.Infantry, infantry));
    }
}
