package ti4.image.tile;

import static ti4.image.tile.TileGeometry.TILE_PADDING;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.adjacency.GridRule;
import ti4.i18n.SupportedLanguage;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.model.HyperlaneStyle;
import ti4.model.ShipPositionModel.ShipPosition;
import ti4.service.map.BridgeMatrix;
import ti4.service.map.CustomHyperlaneService;
import ti4.service.map.HyperlanePortals;
import ti4.service.map.PortalSlot;

final class TileArtwork {

    private static final Set<String> OFFSET_ANOMALY_BORDER_LAYOUTS = Set.of("TYPE09", "TYPE12", "TYPE15");

    private TileArtwork() {}

    static void draw(TileScene scene, TileLayer layer) {
        Game game = scene.game();
        Tile tile = layer.tile();
        layer.g().drawImage(baseImage(scene, tile), TILE_PADDING, TILE_PADDING, null);
        ShipPosition shipPositions = layer.shipPositions();
        if (tile.isAnomaly(game, null) && shipPositions != null) {
            BufferedImage anomalyImage = ImageHelper.read(ImageResources.tile("tile_anomaly.png"));
            if (OFFSET_ANOMALY_BORDER_LAYOUTS.contains(shipPositions.toString().toUpperCase(Locale.ROOT))) {
                layer.drawOnHex(anomalyImage, TileLayer.SPIRAL_OFFSET_X, TileLayer.SPIRAL_OFFSET_Y);
            } else {
                layer.drawOnHex(anomalyImage, 0, 0);
            }
        }
    }

    private static BufferedImage baseImage(TileScene scene, Tile tile) {
        if (CustomHyperlaneService.isCustomHyperlaneTile(tile)) {
            return hyperlaneImage(scene, tile);
        }
        String artPath = systemArtPath(scene, tile);
        BufferedImage art = ImageHelper.read(artPath);
        if (art == null) {
            return art;
        }
        BridgeMatrix lanes = BridgeEndsLookup.drawnMatrix(scene, tile);
        if (lanes.isEmpty()) {
            return art;
        }
        HyperlaneStyle style = scene.hyperlanes().style();
        if (isUnexplored(scene, tile)) {
            return HyperlaneBridgeOverlay.onUnexplored(
                    tile.getPosition(), () -> unexploredBackground(tile), lanes, style);
        }
        return HyperlaneBridgeOverlay.onSystem(
                artPath,
                art,
                PlanetOcclusion.of(tile.getTileModel()),
                lanes,
                BridgeEndsLookup.marks(scene, tile),
                style);
    }

    private static String systemArtPath(TileScene scene, Tile tile) {
        SupportedLanguage language = scene.hidesFogged(tile) ? SupportedLanguage.EN : scene.language();
        if (scene.game().isLiberationC4Mode() && "51".equals(tile.getTileID())) {
            return ImageResources.tile("51r_Creuss.png", language);
        }
        if (scene.game().isLiberationC4Mode() && "17".equals(tile.getTileID())) {
            return ImageResources.tile("17r_DeltaWH.png", language);
        }
        return ImageResources.tilePath(tile, language);
    }

    private static boolean isUnexplored(TileScene scene, Tile tile) {
        return UnexploredBridges.UNEXPLORED_TILE_ID.equals(tile.getTileID()) && scene.hidesFogged(tile);
    }

    static boolean showsUnexploredBridge(TileScene scene, Tile tile) {
        return isUnexplored(scene, tile)
                && !BridgeEndsLookup.drawnMatrix(scene, tile).isEmpty();
    }

    private static BufferedImage unexploredBackground(Tile tile) {
        String noLanes = CustomHyperlaneService.formatMatrix(new int[6][6]);
        return HyperlaneTileGenerator.generateHyperlaneTile(
                tile, tile.getPosition(), noLanes, false, HyperlaneStyle.DASHED);
    }

    static BufferedImage hyperlaneImage(TileScene scene, Tile tile) {
        HyperlaneView view = scene.hyperlanes();
        String matrix = scene.game().getCustomHyperlaneData().get(tile.getPosition());
        String drawn = drawnLanes(scene, tile);
        String backgroundSeed = matrix;
        boolean lanesHidden = false;
        if (view.hidesUnseenLanes()) {
            backgroundSeed = tile.getPosition();
            lanesHidden = scene.hidesFogged(tile)
                    || (matrix != null
                            && !CustomHyperlaneService.formatMatrix(CustomHyperlaneService.parseMatrix(matrix))
                                    .equals(drawn));
        }
        HyperlaneStyle style = CustomHyperlaneService.hasOneWayLanes(drawn) ? view.style() : HyperlaneStyle.DASHED;
        BufferedImage image =
                HyperlaneTileGenerator.generateHyperlaneTile(tile, backgroundSeed, drawn, lanesHidden, style);
        List<PortalSlot> portals = visiblePortals(scene, tile);
        if (portals.isEmpty()) {
            return image;
        }
        boolean ringMissing = drawn != null && !CustomHyperlaneService.hasSelfConnection(drawn);
        return PortalTokens.drawnOn(image, portals, ringMissing);
    }

    private static List<PortalSlot> visiblePortals(TileScene scene, Tile tile) {
        String position = tile.getPosition();
        List<PortalSlot> slots = HyperlanePortals.slotsOf(scene.game(), position);
        HyperlaneView view = scene.hyperlanes();
        if (slots.isEmpty()
                || !view.hidesUnseenLanes()
                || view.revealedPositions().contains(position)) {
            return slots;
        }
        if (scene.hidesFogged(tile)) {
            return List.of();
        }
        Set<String> visible = view.visibleLanes();
        return slots.stream()
                .filter(slot -> visible.contains(GridRule.portalLane(position, slot.letter())))
                .toList();
    }

    @Nullable
    static String drawnLanes(TileScene scene, Tile tile) {
        HyperlaneView view = scene.hyperlanes();
        String matrix = scene.game().getCustomHyperlaneData().get(tile.getPosition());
        if (!view.hidesUnseenLanes()) {
            return matrix;
        }
        if (scene.hidesFogged(tile)) {
            return CustomHyperlaneService.formatMatrix(new int[6][6]);
        }
        return matrix == null ? null : lanesThePlayerSees(view, tile, matrix);
    }

    private static String lanesThePlayerSees(HyperlaneView view, Tile tile, String matrix) {
        if (view.revealedPositions().contains(tile.getPosition())) {
            return CustomHyperlaneService.formatMatrix(CustomHyperlaneService.parseMatrix(matrix));
        }
        return CustomHyperlaneService.onlyLanes(matrix, tile.getPosition(), view.visibleLanes());
    }
}
