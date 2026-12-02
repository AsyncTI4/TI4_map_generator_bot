package ti4.image.tile;

import static ti4.image.tile.TileGeometry.TILE_PADDING;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Stroke;
import java.util.List;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Tile;
import ti4.service.planet.FaunusService;

final class FaunusStep implements TileStepPainter {

    private static final BasicStroke OUTLINE = new BasicStroke(14.0f);
    private static final BasicStroke RING = new BasicStroke(8.0f);
    private static final int RING_GAP = 8;

    @Override
    public void paint(TileScene scene, TileLayer layer) {
        Game game = scene.game();
        Tile tile = layer.tile();
        if (HighlightGuards.isHiddenOrHyperlane(scene, tile) || HighlightGuards.isTileImageMissing(tile)) {
            return;
        }
        List<Planet> targets = tile.getPlanetUnitHolders().stream()
                .filter(planet -> FaunusService.isFaunusTarget(game, planet))
                .toList();
        if (targets.isEmpty()) {
            HighlightGuards.fogOut(layer);
            return;
        }
        targets.forEach(planet -> drawRing(layer, planet, ringColor(game, planet)));
    }

    private static Color ringColor(Game game, Planet planet) {
        return game.getPlayerThatControlsPlanet(planet.getName()) == null ? Color.GREEN : Color.RED;
    }

    private static void drawRing(TileLayer layer, Planet planet, Color color) {
        Point center = TokenPlanetPlacement.holderCenter(planet, layer.tile());
        int radius = Math.round(planet.getRadius()) + RING_GAP;
        int x = TILE_PADDING + center.x - radius;
        int y = TILE_PADDING + center.y - radius;
        Graphics2D g = layer.g();
        Stroke previous = g.getStroke();
        g.setStroke(OUTLINE);
        g.setColor(Color.BLACK);
        g.drawOval(x, y, 2 * radius, 2 * radius);
        g.setStroke(RING);
        g.setColor(color);
        g.drawOval(x, y, 2 * radius, 2 * radius);
        g.setStroke(previous);
    }
}
