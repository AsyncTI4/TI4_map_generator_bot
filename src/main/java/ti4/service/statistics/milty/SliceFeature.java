package ti4.service.statistics.milty;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import ti4.model.TileModel;
import ti4.model.WormholeModel.Wormhole;

public enum SliceFeature {
    NO_ANOMALY("No anomaly", null),
    ASTEROID_FIELD("Asteroid field", TileModel::isAsteroidField),
    NEBULA("Nebula", TileModel::isNebula),
    GRAVITY_RIFT("Gravity rift", TileModel::isGravityRift),
    SUPERNOVA("Supernova", TileModel::isSupernova),
    ENTROPIC_SCAR("Entropic scar", TileModel::isScar),
    NO_WORMHOLE("No wormhole", null),
    ALPHA_WORMHOLE("Alpha wormhole", tile -> hasWormhole(tile, Wormhole.ALPHA)),
    BETA_WORMHOLE("Beta wormhole", tile -> hasWormhole(tile, Wormhole.BETA)),
    OTHER_WORMHOLE("Other wormhole", SliceFeature::hasOtherWormhole),
    LEGENDARY("Legendary planet", null);

    private static final Set<SliceFeature> ANOMALIES =
            EnumSet.of(ASTEROID_FIELD, NEBULA, GRAVITY_RIFT, SUPERNOVA, ENTROPIC_SCAR);
    private static final Set<SliceFeature> WORMHOLES = EnumSet.of(ALPHA_WORMHOLE, BETA_WORMHOLE, OTHER_WORMHOLE);

    public final String label;
    private final Predicate<TileModel> onTile;

    SliceFeature(String label, Predicate<TileModel> onTile) {
        this.label = label;
        this.onTile = onTile;
    }

    boolean isOn(TileModel tile) {
        return onTile != null && onTile.test(tile);
    }

    public static EnumSet<SliceFeature> withAbsenceRows(Set<SliceFeature> present) {
        EnumSet<SliceFeature> features =
                present.isEmpty() ? EnumSet.noneOf(SliceFeature.class) : EnumSet.copyOf(present);
        features.remove(NO_ANOMALY);
        features.remove(NO_WORMHOLE);
        if (features.stream().noneMatch(ANOMALIES::contains)) features.add(NO_ANOMALY);
        if (features.stream().noneMatch(WORMHOLES::contains)) features.add(NO_WORMHOLE);
        return features;
    }

    private static boolean hasWormhole(TileModel tile, Wormhole wormhole) {
        return tile.getWormholes() != null && tile.getWormholes().contains(wormhole);
    }

    private static boolean hasOtherWormhole(TileModel tile) {
        return tile.getWormholes() != null
                && tile.getWormholes().stream()
                        .anyMatch(wormhole -> wormhole != Wormhole.ALPHA && wormhole != Wormhole.BETA);
    }
}
