package ti4.service.statistics.milty;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.model.MapTemplateModel;
import ti4.model.MapTemplateModel.MapTemplateTile;

@UtilityClass
public class MiltySeatRing {

    public static Integer flankingSeat(int seat, int playerCount, MapTemplateModel template, int sharedTileIndex) {
        List<Integer> ring = seatsAroundTheTable(playerCount, template);
        int index = ring.indexOf(seat);
        if (index < 0 || ring.size() < 2) return null;
        int previous = ring.get(Math.floorMod(index - 1, ring.size()));
        int next = ring.get(Math.floorMod(index + 1, ring.size()));
        Double home =
                angles(template, tile -> Boolean.TRUE.equals(tile.getHome())).get(seat);
        Map<Integer, Double> sharedTiles =
                angles(template, tile -> Integer.valueOf(sharedTileIndex).equals(tile.getMiltyTileIndex()));
        if (home == null || !sharedTiles.containsKey(previous) || !sharedTiles.containsKey(next)) return previous;
        return circularDistance(home, sharedTiles.get(next)) < circularDistance(home, sharedTiles.get(previous))
                ? next
                : previous;
    }

    static List<Integer> seatsAroundTheTable(int playerCount, MapTemplateModel template) {
        Map<Integer, Double> angleBySeat = angles(template, tile -> Boolean.TRUE.equals(tile.getHome()));
        List<Integer> seats = IntStream.rangeClosed(1, playerCount).boxed().toList();
        if (!angleBySeat.keySet().containsAll(seats)) return seats;
        List<Integer> ring = new ArrayList<>(seats);
        ring.sort(Comparator.comparingDouble(angleBySeat::get));
        return ring;
    }

    private static Map<Integer, Double> angles(MapTemplateModel template, Predicate<MapTemplateTile> which) {
        Map<Integer, Double> angles = new HashMap<>();
        if (template == null || template.getTemplateTiles() == null) return angles;
        for (MapTemplateTile tile : template.getTemplateTiles()) {
            if (!which.test(tile) || tile.getPlayerNumber() == null) continue;
            Double angle = angleOf(tile.getPos());
            if (angle != null) angles.put(tile.getPlayerNumber(), angle);
        }
        return angles;
    }

    static Double angleOf(String position) {
        if (!StringUtils.isNumeric(position) || position.length() < 3 || position.length() > 4) return null;
        int value = Integer.parseInt(position);
        int ring = value / 100;
        int step = value % 100;
        if (ring < 1 || step < 1 || step > 6 * ring) return null;
        return (step - 1) / (6.0 * ring);
    }

    private static double circularDistance(double a, double b) {
        double difference = Math.abs(a - b);
        return Math.min(difference, 1 - difference);
    }
}
