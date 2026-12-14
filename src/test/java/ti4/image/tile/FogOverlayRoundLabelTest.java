package ti4.image.tile;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.DisplayType;
import ti4.model.Mapper;
import ti4.service.fow.FogMemoryLabel;
import ti4.service.fow.FogViewer;
import ti4.testUtils.BaseTi4Test;

class FogOverlayRoundLabelTest extends BaseTi4Test {

    private Game game;
    private Player viewer;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("fog-overlay-round-label-test");
        game.setFowMode(true);
        viewer = game.addPlayer("p1", "sol");
        viewer.setFaction(game, "sol");
        viewer.setColor("blue");
        viewer.setUnitsOwned(new HashSet<>(Mapper.getFaction("sol").getUnits()));
    }

    // The new language-neutral form must draw exactly what an old save's "Rnd N" label drew.
    @Test
    void neutralRoundLabelDrawsTheSamePixelsAsTheLegacyEnglishLabel() {
        BufferedImage legacy = drawFoggedTileWithLabel("Rnd 3");
        BufferedImage neutral = drawFoggedTileWithLabel(FogMemoryLabel.roundSeen(3));

        assertThat(samePixels(legacy, neutral)).isTrue();
    }

    @Test
    void differentRoundsDrawDifferently() {
        BufferedImage round3 = drawFoggedTileWithLabel(FogMemoryLabel.roundSeen(3));
        BufferedImage round4 = drawFoggedTileWithLabel(FogMemoryLabel.roundSeen(4));

        assertThat(samePixels(round3, round4)).isFalse();
    }

    @Test
    void playerFogMemoryKeepsTheStoredFormForRendering() {
        viewer.addFogTile("19", "101", FogMemoryLabel.roundSeen(2));

        Tile memory = viewer.buildFogTile("101", viewer);

        assertThat(memory.getFogLabel(viewer)).isEqualTo("~r2");
        assertThat(FogMemoryLabel.displayText(memory.getFogLabel(viewer))).isEqualTo("Rnd 2");
    }

    private BufferedImage drawFoggedTileWithLabel(String label) {
        Tile tile = new Tile("19", "000", viewer, true, label);
        BufferedImage image = new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        TileScene scene = new TileScene(game, DisplayType.all, new FogViewer(game, true, viewer), new RenderWarnings());
        FogOverlay.draw(scene, new TileLayer(tile, null, g));
        g.dispose();
        return image;
    }

    private static boolean samePixels(BufferedImage a, BufferedImage b) {
        for (int x = 0; x < a.getWidth(); x++) {
            for (int y = 0; y < a.getHeight(); y++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) return false;
            }
        }
        return true;
    }
}
