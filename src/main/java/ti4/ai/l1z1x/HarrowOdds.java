package ti4.ai.l1z1x;

import java.util.EnumMap;
import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.eval.BoardView;
import ti4.ai.eval.CombatOdds.Combatant;
import ti4.ai.eval.CombatOdds.Force;
import ti4.ai.eval.DiceOdds;
import ti4.ai.tactical.BombardmentRules;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class HarrowOdds {

    private static final double[] NO_HITS = {1.0};

    public static Force supporting(
            Game game,
            Player invader,
            Tile tile,
            UnitHolder planet,
            Map<UnitType, Integer> shipsInSpace,
            Force attack,
            Force defence) {
        return supporting(attack, defence, hitsPerRound(game, invader, tile, planet, shipsInSpace));
    }

    public static Force supporting(Force attack, Force defence, double[] hitsPerRound) {
        if (hitsPerRound.length <= 1) return attack;
        return attack.hittingAfterEachRound(DiceOdds.capped(hitsPerRound, hitPoints(defence)));
    }

    public static double[] hitsPerRound(
            Game game, Player invader, Tile tile, UnitHolder holder, Map<UnitType, Integer> shipsInSpace) {
        if (!(holder instanceof Planet planet) || !harrows(game, invader, tile)) return NO_HITS;
        if (!planet.getName().equals(HarrowRules.engineTarget(game, invader, tile))) return NO_HITS;
        Map<UnitType, Integer> units = bombardingUnits(tile, invader, planet, shipsInSpace);
        if (BombardmentRules.dice(invader, units) == 0) return NO_HITS;
        if (BombardmentRules.shielded(game, invader, planet, units)) return NO_HITS;
        return DiceOdds.pruned(BombardmentRules.hitDistribution(invader, units));
    }

    static Map<UnitType, Integer> bombardingUnits(
            Tile tile, Player seat, Planet fought, Map<UnitType, Integer> shipsInSpace) {
        Map<UnitType, Integer> units = new EnumMap<>(UnitType.class);
        units.putAll(shipsInSpace);
        for (Planet other : tile.getPlanetUnitHolders()) {
            if (other == fought) continue;
            units.merge(UnitType.Mech, BoardView.count(other, seat, UnitType.Mech), Integer::sum);
        }
        units.values().removeIf(count -> count <= 0);
        return units;
    }

    private static boolean harrows(Game game, Player invader, Tile tile) {
        return invader.hasAbility(HarrowRules.ABILITY) && AiExperiments.auditFixes(invader) && !tile.isScar(game);
    }

    private static int hitPoints(Force force) {
        int sustains = (int) force.units().stream().filter(Combatant::sustain).count();
        return force.units().size() + sustains;
    }
}
