package ti4.service.statistics.milty;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.commons.lang3.StringUtils;
import ti4.model.PlanetModel;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.service.draft.DraftTileManager;

public record SliceProfile(Set<SliceFeature> features, double value) {

    record WeightedTile(TileProfile tile, double weight) {}

    record TileProfile(Set<SliceFeature> features, double value, boolean known) {

        private static final Map<String, TileProfile> CACHE = new ConcurrentHashMap<>();

        static TileProfile cached(String tileId) {
            TileProfile cached = CACHE.get(tileId);
            if (cached != null) return cached;
            TileProfile profile = of(tileId);
            CACHE.put(tileId, profile);
            return profile;
        }

        private static TileProfile of(String tileId) {
            TileModel tile = TileHelper.getTileById(tileId);
            if (tile == null) return new TileProfile(EnumSet.noneOf(SliceFeature.class), 0, false);
            Set<SliceFeature> features = EnumSet.noneOf(SliceFeature.class);
            for (SliceFeature feature : SliceFeature.values()) {
                if (feature.isOn(tile)) features.add(feature);
            }
            if (hasLegendaryPlanet(tileId)) features.add(SliceFeature.LEGENDARY);
            return new TileProfile(features, DraftTileManager.findTile(tileId).abstractValue(), true);
        }

        private static boolean hasLegendaryPlanet(String tileId) {
            List<PlanetModel> planets = TileHelper.getPlanetsByTileId(tileId);
            return planets != null
                    && planets.stream().anyMatch(planet -> StringUtils.isNotBlank(planet.getLegendaryAbilityName()));
        }
    }

    static SliceProfile combine(List<WeightedTile> tiles) {
        Set<SliceFeature> features = EnumSet.noneOf(SliceFeature.class);
        double value = 0;
        for (WeightedTile weighted : tiles) {
            features.addAll(weighted.tile().features());
            value += weighted.tile().value() * weighted.weight();
        }
        return new SliceProfile(features, value);
    }
}
