package ti4.ai.yin;

import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.FracturePrize;
import ti4.ai.scoring.SpendCost;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class DannelReserve {

    public static SpendCost of(Game game, Player seat) {
        if (!holdsForTheHero(seat)) return SpendCost.NONE;
        int targets = pointTargets(game, seat);
        if (targets == 0) return SpendCost.NONE;
        targets = Math.min(IndoctrinationBudget.conversions(game, seat), targets);
        if (targets == 0) return SpendCost.NONE;
        return SpendCost.influence(targets * IndoctrinationBudget.cost(game, seat));
    }

    static boolean isPointTarget(Game game, Player seat, String planetName) {
        if (!holdsForTheHero(seat)) return false;
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (planet == null) return false;
        return pointTarget(game, seat, planet) && enemyInfantryOn(game, seat, planet);
    }

    private static boolean holdsForTheHero(Player seat) {
        return seat.hasLeaderUnlocked(DannelPlan.HERO)
                && seat.hasAbility(IndoctrinationRules.ABILITY)
                && AiExperiments.auditFixes(seat);
    }

    static int pointTargets(Game game, Player seat) {
        int targets = 0;
        for (Tile tile : game.getTileMap().values()) {
            for (Planet planet : tile.getPlanetUnitHolders()) {
                if (pointTarget(game, seat, planet) && enemyInfantryOn(game, seat, planet)) targets++;
            }
        }
        return targets;
    }

    private static boolean pointTarget(Game game, Player seat, Planet planet) {
        if (seat.getPlanets().contains(planet.getName())) return false;
        if (FracturePrize.isStyx(planet)) return true;
        return game.mecatols().contains(planet.getName()) && DannelPlan.imperialPoint(game, seat) > 0;
    }

    static boolean enemyInfantryOn(Game game, Player seat, Planet planet) {
        return game.getRealPlayersNNeutral().stream()
                .anyMatch(other -> other != seat && BoardView.count(planet, other, UnitType.Infantry) > 0);
    }
}
