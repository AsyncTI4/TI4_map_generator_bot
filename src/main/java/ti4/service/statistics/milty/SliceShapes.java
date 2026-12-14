package ti4.service.statistics.milty;

import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.image.chart.ChartColors;
import ti4.service.statistics.milty.SliceProfile.TileProfile;
import ti4.service.statistics.milty.SliceProfile.WeightedTile;

@UtilityClass
public class SliceShapes {

    public static final int SLICE_SIZE = 5;
    public static final int FIFTH_TILE_INDEX = 3;
    public static final double CLOSE_TO_TABLE = 1.0;
    private static final List<Integer> CORE_INDEXES = List.of(0, 1, 2, 4);
    private static final double SHARED_WEIGHT = 0.5;
    private static final double EPSILON = 1e-9;

    public enum Shape {
        CORE("Core 4 tiles", "the 3 tiles around your home and the one next to Mecatol Rex", ChartColors.BLUE),
        DRAFTED("Drafted slice", "all 5 tiles you drafted", ChartColors.YELLOW),
        SIX_TILES(
                "6 tiles",
                "the core 4 plus the 5th tile on each side: your own and the neighbour's next to you, each at half"
                        + " value; anomalies, wormholes and legendaries count on all 6",
                ChartColors.GREEN);

        public final String label;
        public final String description;
        public final Color color;

        Shape(String label, String description, Color color) {
            this.label = label;
            this.description = description;
            this.color = color;
        }
    }

    public enum ValueBand {
        BEST("Best at the table"),
        STRONGER("More than 1 above"),
        ABOUT_SAME("Within 1 of average"),
        WEAKER("More than 1 below"),
        WORST("Worst at the table");

        public final String label;

        ValueBand(String label) {
            this.label = label;
        }
    }

    public static Map<Shape, SliceProfile> of(List<String> ownTileIds, List<String> flankTileIds) {
        Map<Shape, SliceProfile> shapes = new EnumMap<>(Shape.class);
        if (ownTileIds == null || ownTileIds.size() != SLICE_SIZE) return shapes;
        List<TileProfile> own = ownTileIds.stream().map(TileProfile::cached).toList();
        List<WeightedTile> core = new ArrayList<>();
        CORE_INDEXES.forEach(index -> core.add(new WeightedTile(own.get(index), 1)));
        List<WeightedTile> drafted = new ArrayList<>(core);
        drafted.add(new WeightedTile(own.get(FIFTH_TILE_INDEX), 1));
        List<WeightedTile> sixTiles = new ArrayList<>(core);
        sixTiles.add(new WeightedTile(own.get(FIFTH_TILE_INDEX), SHARED_WEIGHT));
        if (flankTileIds != null && flankTileIds.size() == SLICE_SIZE) {
            sixTiles.add(new WeightedTile(TileProfile.cached(flankTileIds.get(FIFTH_TILE_INDEX)), SHARED_WEIGHT));
        }
        shapes.put(Shape.CORE, SliceProfile.combine(core));
        shapes.put(Shape.DRAFTED, SliceProfile.combine(drafted));
        shapes.put(Shape.SIX_TILES, SliceProfile.combine(sixTiles));
        return shapes;
    }

    static int unknownTiles(List<String> tileIds) {
        return (int) tileIds.stream()
                .map(TileProfile::cached)
                .filter(tile -> !tile.known())
                .count();
    }

    public static Set<ValueBand> bands(double value, List<Double> table) {
        double average =
                table.stream().mapToDouble(Double::doubleValue).average().orElse(value);
        double best = table.stream().mapToDouble(Double::doubleValue).max().orElse(value);
        double worst = table.stream().mapToDouble(Double::doubleValue).min().orElse(value);
        Set<ValueBand> bands = EnumSet.noneOf(ValueBand.class);
        double gap = value - average;
        if (gap > CLOSE_TO_TABLE) {
            bands.add(ValueBand.STRONGER);
        } else if (gap < -CLOSE_TO_TABLE) {
            bands.add(ValueBand.WEAKER);
        } else {
            bands.add(ValueBand.ABOUT_SAME);
        }
        if (best - worst < EPSILON) return bands;
        if (value > best - EPSILON) bands.add(ValueBand.BEST);
        if (value < worst + EPSILON) bands.add(ValueBand.WORST);
        return bands;
    }
}
