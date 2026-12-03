package ti4.ai.eval;

import java.util.Map;
import lombok.experimental.UtilityClass;
import ti4.ai.AiExperiments;
import ti4.ai.AiExperiments.Experiment;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitType;
import ti4.model.UnitModel;

@UtilityClass
public class FighterWings {

    private static final String HYBRID_CRYSTAL_FIGHTER_II = "hcf2";

    public static boolean flies(Game game, Player seat) {
        return ShipSpeed.printed(game, seat, UnitType.Fighter) > 0;
    }

    static boolean flies(Player seat) {
        UnitModel fighter = seat.getUnitByType(UnitType.Fighter);
        return fighter != null && fighter.getMoveValue() > 0;
    }

    public static int perFleetSlot(Player seat) {
        return seat.hasTech(HYBRID_CRYSTAL_FIGHTER_II) ? 2 : 1;
    }

    public static int dockAllowance(Player seat, Tile tile) {
        return dockAllowance(seat, seat, tile);
    }

    public static int dockAllowance(Player decider, Player owner, Tile tile) {
        if (AiExperiments.enabled(decider, Experiment.CAPACITY_TRANSPORT)) return BoardView.dockCapacity(owner, tile);
        return hasPlanetDock(owner, tile) ? BoardView.DOCK_FIGHTER_ALLOWANCE : 0;
    }

    public static int capacityUseDockAllowance(Player decider, Player owner, Tile tile) {
        if (!AiExperiments.enabled(decider, Experiment.CAPACITY_TRANSPORT)) return 0;
        return BoardView.dockCapacity(owner, tile);
    }

    public static int unusedDockAllowance(Player decider, Player owner, Tile tile) {
        int allowance = capacityUseDockAllowance(decider, owner, tile);
        if (allowance <= 0) return 0;
        UnitHolder space = BoardView.space(tile);
        Map<UnitType, Integer> ships = BoardView.ships(space, owner);
        int spare = room(owner, ships, BoardView.groundForces(space, owner), allowance) - fighters(ships);
        return Math.max(0, Math.min(allowance, spare));
    }

    public static int carriedFighters(int fighters, int dockAllowance) {
        return Math.max(0, fighters - Math.max(0, dockAllowance));
    }

    private static boolean hasPlanetDock(Player seat, Tile tile) {
        return tile.getPlanetUnitHolders().stream()
                .anyMatch(planet -> BoardView.count(planet, seat, UnitType.Spacedock) > 0);
    }

    private static int allowance(boolean dock) {
        return dock ? BoardView.DOCK_FIGHTER_ALLOWANCE : 0;
    }

    public static int room(Player seat, Map<UnitType, Integer> shipsInSpace, int groundInSpace, boolean dock) {
        return room(seat, shipsInSpace, groundInSpace, allowance(dock));
    }

    public static int room(Player seat, Map<UnitType, Integer> shipsInSpace, int groundInSpace, int dockAllowance) {
        int capacity = 0;
        for (Map.Entry<UnitType, Integer> ship : shipsInSpace.entrySet()) {
            if (ship.getKey() == UnitType.Fighter) continue;
            capacity += Math.max(0, ship.getValue()) * BoardView.capacity(seat, ship.getKey());
        }
        return capacity + dockAllowance - groundInSpace;
    }

    public static int fleetSlots(
            Game game, Player seat, Map<UnitType, Integer> shipsInSpace, int groundInSpace, boolean dock) {
        return fleetSlots(game, seat, shipsInSpace, groundInSpace, allowance(dock));
    }

    public static int fleetSlots(
            Game game, Player seat, Map<UnitType, Integer> shipsInSpace, int groundInSpace, int dockAllowance) {
        int nonFighters = shipsInSpace.entrySet().stream()
                .filter(ship -> ship.getKey() != UnitType.Fighter)
                .mapToInt(ship -> Math.max(0, ship.getValue()))
                .sum();
        if (!flies(game, seat)) return nonFighters;
        int excess = Math.max(
                0, fighters(shipsInSpace) - Math.max(0, room(seat, shipsInSpace, groundInSpace, dockAllowance)));
        int perSlot = perFleetSlot(seat);
        return nonFighters + (excess + perSlot - 1) / perSlot;
    }

    public static boolean fitsCapacity(
            Game game, Player seat, Map<UnitType, Integer> shipsInSpace, int groundInSpace, boolean dock) {
        return fitsCapacity(game, seat, shipsInSpace, groundInSpace, allowance(dock));
    }

    public static boolean fitsCapacity(
            Game game, Player seat, Map<UnitType, Integer> shipsInSpace, int groundInSpace, int dockAllowance) {
        return flies(game, seat) || fighters(shipsInSpace) <= room(seat, shipsInSpace, groundInSpace, dockAllowance);
    }

    private static int fighters(Map<UnitType, Integer> shipsInSpace) {
        return Math.max(0, shipsInSpace.getOrDefault(UnitType.Fighter, 0));
    }
}
