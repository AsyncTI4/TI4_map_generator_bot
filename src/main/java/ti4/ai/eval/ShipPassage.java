package ti4.ai.eval;

import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Units.UnitType;

@UtilityClass
public class ShipPassage {

    private static final String YSSARIL_FLAGSHIP = "yssaril_flagship";
    private static final String LUMINOUS = "deepwrought_flagship";
    private static final String CORSAIR = "mentak_cruiser3";

    public static boolean on(Player seat) {
        return AiExperiments.enabled(seat, Experiment.SHIP_PASSAGE);
    }

    public static MovementGraph.Passage of(Game game, Player seat, UnitType type, @Nullable Tile target) {
        if (!on(seat) || MovementGraph.hasLightWaveDeflector(seat)) return MovementGraph.Passage.NONE;
        if (type == UnitType.Flagship) {
            if (seat.hasUnit(YSSARIL_FLAGSHIP)) return MovementGraph.Passage.THROUGH_SHIPS;
            if (seat.hasUnit(LUMINOUS)) return MovementGraph.Passage.THROUGH_OWN_UNITS;
            return MovementGraph.Passage.NONE;
        }
        if (type == UnitType.Cruiser
                && seat.hasUnit(CORSAIR)
                && target != null
                && holdsOtherNonFighterShips(game, seat, target)) {
            return MovementGraph.Passage.THROUGH_SHIPS;
        }
        return MovementGraph.Passage.NONE;
    }

    public static boolean onlyIntoOccupiedSystems(UnitType type) {
        return type == UnitType.Cruiser;
    }

    public static boolean passesEveryShip(Game game, Player seat) {
        return on(seat) && (MovementGraph.hasLightWaveDeflector(seat) || silenced(game, seat));
    }

    static boolean silenced(Game game, Player seat) {
        return on(seat) && MoveEnablers.active(game, seat, MoveEnablers.Enabler.SILENCE_OF_SPACE);
    }

    static boolean holdsOtherNonFighterShips(Game game, Player seat, Tile tile) {
        for (Player other : game.getRealPlayersNDummies()) {
            if (other == seat || seat.getAllianceMembers().contains(other.getFaction())) continue;
            boolean nonFighter = BoardView.ships(BoardView.space(tile), other).entrySet().stream()
                    .anyMatch(entry -> entry.getKey() != UnitType.Fighter && entry.getValue() > 0);
            if (nonFighter) return true;
        }
        return false;
    }
}
