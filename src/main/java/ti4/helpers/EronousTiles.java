package ti4.helpers;

import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.game.Tile;
import ti4.model.Source.ComponentSource;
import ti4.model.TileModel;
import ti4.service.milty.MiltyDraftSlice;
import ti4.service.milty.MiltyDraftTile;

@UtilityClass
public class EronousTiles {

    public static final boolean OFFERED = false;

    public static boolean isEronous(Tile tile) {
        return tile != null && isEronous(tile.getTileModel());
    }

    public static boolean isEronous(TileModel model) {
        return model != null && model.getSource() == ComponentSource.eronous;
    }

    public static void refuseInPresetSlices(List<MiltyDraftSlice> slices) throws Exception {
        if (OFFERED) return;
        List<String> eronousTileIds = slices.stream()
                .flatMap(slice -> slice.getTiles().stream())
                .map(MiltyDraftTile::getTile)
                .filter(EronousTiles::isEronous)
                .map(Tile::getTileID)
                .distinct()
                .toList();
        if (eronousTileIds.isEmpty()) return;
        throw new Exception("Eronous tiles can't be used in drafts right now. Replace `"
                + String.join("`, `", eronousTileIds) + "` in your slices.");
    }
}
