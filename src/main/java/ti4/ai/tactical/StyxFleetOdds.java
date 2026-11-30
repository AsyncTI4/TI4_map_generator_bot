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
        Optional<Tile> styx = FractureCampaign.styxTile(game);
        if (styx.isEmpty()) return 1;
        Tile tile = styx.get();
        return spaceWin(game, seat, tile, dreadnoughts) * groundWin(game, seat, tile, carried(seat, dreadnoughts));
    }

    public static int carried(Player seat, int dreadnoughts) {
        return dreadnoughts * BoardView.capacity(seat, UnitType.Dreadnought)
                + FractureCampaign.CARRIERS * BoardView.capacity(seat, UnitType.Carrier);
    }

    private static int smallestWinningFleet(Game game, Player seat) {
        for (int dreadnoughts = 1; dreadnoughts < MAX_DREADNOUGHTS; dreadnoughts++) {
            if (takeChance(game, seat, dreadnoughts) >= WinOdds.MAJORITY) return dreadnoughts;
        }
        return MAX_DREADNOUGHTS;
    }

    private static double spaceWin(Game game, Player seat, Tile tile, int dreadnoughts) {
        UnitHolder space = BoardView.space(tile);
        Optional<Player> defender = game.getRealPlayersNNeutral().stream()
                .filter(other -> other != seat && !BoardView.ships(space, other).isEmpty())
                .findFirst();
        if (defender.isEmpty()) return 1;
        Map<UnitType, Integer> fleet = new EnumMap<>(UnitType.class);
        fleet.put(UnitType.Dreadnought, dreadnoughts);
        fleet.put(UnitType.Carrier, FractureCampaign.CARRIERS);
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
