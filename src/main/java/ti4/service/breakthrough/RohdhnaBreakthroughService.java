package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;

public final class RohdhnaBreakthroughService {
    private static final List<String> STATIONS = List.of("terrafactorystation1", "terrafactorystation2");
    private static final String LINK_PREFIX = "rohdhnaTerrafactory_";

    private RohdhnaBreakthroughService() {}

    private record Ship(String position, boolean damaged) {}

    public static void syncStations(Game game, Player player) {
        if (game == null || player == null) return;
        List<Ship> ships = getShips(game, player);
        Ship[] previous = new Ship[STATIONS.size()];
        Ship[] linked = new Ship[STATIONS.size()];
        for (int i = 0; i < STATIONS.size(); i++) previous[i] = readLink(game, player, STATIONS.get(i));

        for (int pass = 0; pass < 4; pass++) {
            for (int i = 0; i < STATIONS.size(); i++) {
                if (linked[i] != null || previous[i] == null) continue;
                Ship old = previous[i];
                Predicate<Ship> match = switch (pass) {
                    case 0 -> ship -> ship.position().equals(old.position()) && ship.damaged() == old.damaged();
                    case 1 -> ship -> ship.position().equals(old.position());
                    case 2 -> ship -> ship.damaged() == old.damaged();
                    default -> ship -> true;
                };
                linked[i] = takeMatching(ships, match);
            }
        }
        for (int i = 0; i < STATIONS.size(); i++) {
            if (linked[i] == null && !ships.isEmpty()) {
                boolean exhausted = player.getExhaustedPlanets().contains(STATIONS.get(i));
                linked[i] = takeMatching(ships, ship -> ship.damaged() == exhausted);
                if (linked[i] == null) linked[i] = ships.removeFirst();
            }
        }

        for (int i = 0; i < STATIONS.size(); i++) {
            String station = STATIONS.get(i);
            Ship ship = linked[i];
            if (ship == null) {
                game.removeStoredValue(linkKey(player, station));
                if (player.getPlanets().contains(station)) player.removePlanet(station);
                continue;
            }
            if (previous[i] != null
                    && player.getPlanets().contains(station)
                    && previous[i].damaged() == ship.damaged()
                    && player.getExhaustedPlanets().contains(station) != ship.damaged()) {
                boolean requestedDamage = player.getExhaustedPlanets().contains(station);
                if (changeShipDamage(game, player, ship.position(), requestedDamage)) {
                    ship = new Ship(ship.position(), requestedDamage);
                }
            }
            writeLink(game, player, station, ship);
            if (!player.getPlanets().contains(station)) player.addPlanet(station);
            if (ship.damaged()) {
                if (!player.getExhaustedPlanets().contains(station))
                    player.getExhaustedPlanets().add(station);
            } else {
                player.getExhaustedPlanets().remove(station);
            }
        }
    }

    public static void setStationDamage(Game game, Player player, String station, boolean damaged) {
        if (game == null
                || player == null
                || !STATIONS.contains(station)
                || !player.hasUnlockedBreakthrough("rohdhnabt")
                || !player.ownsUnit("rohdhna_warsun3")) return;
        Ship ship = readLink(game, player, station);
        if (ship == null || ship.damaged() == damaged) return;
        if (changeShipDamage(game, player, ship.position(), damaged)) {
            writeLink(game, player, station, new Ship(ship.position(), damaged));
        }
    }

    private static List<Ship> getShips(Game game, Player player) {
        List<Ship> ships = new ArrayList<>();
        if (!player.hasUnlockedBreakthrough("rohdhnabt")
                || !player.ownsUnit("rohdhna_warsun3")
                || player.getColorID() == null) return ships;
        UnitKey key = Units.getUnitKey(UnitType.Warsun, player.getColorID());
        for (Tile tile : game.getTileMap().values().stream()
                .sorted(Comparator.comparing(Tile::getPosition))
                .toList()) {
            UnitHolder space = tile.getSpaceUnitHolder();
            if (space == null) continue;
            int damaged = space.getDamagedUnitCount(key);
            int ready = space.getUnitCount(key) - damaged;
            for (int i = 0; i < ready; i++) ships.add(new Ship(tile.getPosition(), false));
            for (int i = 0; i < damaged; i++) ships.add(new Ship(tile.getPosition(), true));
        }
        return ships;
    }

    private static boolean changeShipDamage(Game game, Player player, String position, boolean damaged) {
        Tile tile = game.getTileByPosition(position);
        if (tile == null || tile.getSpaceUnitHolder() == null) return false;
        UnitKey key = Units.getUnitKey(UnitType.Warsun, player.getColorID());
        UnitHolder space = tile.getSpaceUnitHolder();
        return (damaged ? space.addDamagedUnit(key, 1) : space.removeDamagedUnit(key, 1)) > 0;
    }

    private static Ship takeMatching(List<Ship> ships, Predicate<Ship> predicate) {
        for (int i = 0; i < ships.size(); i++) {
            if (predicate.test(ships.get(i))) return ships.remove(i);
        }
        return null;
    }

    private static String linkKey(Player player, String station) {
        return LINK_PREFIX + player.getColor() + "_" + station;
    }

    private static Ship readLink(Game game, Player player, String station) {
        String[] values = game.getStoredValue(linkKey(player, station)).split("\\|", 2);
        if (values.length != 2 || !("damaged".equals(values[1]) || "ready".equals(values[1]))) return null;
        return new Ship(values[0], "damaged".equals(values[1]));
    }

    private static void writeLink(Game game, Player player, String station, Ship ship) {
        game.setStoredValue(linkKey(player, station), ship.position() + "|" + (ship.damaged() ? "damaged" : "ready"));
    }
}
