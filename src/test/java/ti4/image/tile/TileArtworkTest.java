package ti4.image.tile;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.i18n.SupportedLanguage;
import ti4.image.io.ImageResources;
import ti4.service.fow.FogViewer;
import ti4.service.map.CustomHyperlaneService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.testUtils.BaseTi4Test;

class TileArtworkTest extends BaseTi4Test {

    // With "Hide unseen hyperlanes", a remembered hyperlane must not change when the GM edits or clears it out of
    // sight.
    @Test
    void rememberedHyperlaneLooksTheSameWhateverItsCurrentData() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("tile-artwork-test");
        game.setFowMode(true);
        game.setFowOption(FOWOption.HIDE_UNSEEN_HYPERLANES, true);
        Player viewer = game.addPlayer("111", "sol");
        viewer.setFaction(game, "sol");
        viewer.setColor("blue");
        Tile tile = new Tile("hl", "101");
        game.setTile(tile);
        tile.setTileFog(viewer, true);
        TileScene scene = new TileScene(game, null, new FogViewer(game, true, viewer), new RenderWarnings());

        CustomHyperlaneService.insertData(
                game, "101", "0,0,0,2,0,0;0,0,0,0,1,0;0,0,0,0,0,0;0,0,0,0,0,0;0,0,0,0,0,0;0,0,0,0,0,0");
        int[] before = pixels(TileArtwork.hyperlaneImage(scene, tile));
        CustomHyperlaneService.insertData(
                game, "101", "0,0,1,0,0,0;0,0,0,0,0,0;0,0,0,0,0,0;0,0,0,0,0,0;0,0,0,0,0,0;0,0,0,0,0,0");
        assertThat(pixels(TileArtwork.hyperlaneImage(scene, tile))).isEqualTo(before);
        game.getCustomHyperlaneData().remove("101");
        assertThat(pixels(TileArtwork.hyperlaneImage(scene, tile))).isEqualTo(before);
    }

    @Test
    void visibleTilesUseLocalizedArtAndFallbackForMissingFiles() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("tile-artwork-locale-test");
        Tile jord = new Tile("01", "101");
        Tile l1z1x = new Tile("06", "102");
        game.setTile(jord);
        game.setTile(l1z1x);
        FogViewer viewer = FogViewer.unfogged(game);
        var english = TileLayers.forPreparedViewer(game, viewer, null, SupportedLanguage.EN);
        var russian = TileLayers.forPreparedViewer(game, viewer, null, SupportedLanguage.RU);

        assertThat(ImageResources.tilePath(jord, SupportedLanguage.RU))
                .containsPattern("tiles[/\\\\]ru[/\\\\]01_Jord\\.png");
        assertThat(ImageResources.tilePath(l1z1x, SupportedLanguage.RU)).isEqualTo(ImageResources.tilePath(l1z1x));
        assertThat(pixels(russian.draw(jord, TileStep.TileUnannotated)))
                .isNotEqualTo(pixels(english.draw(jord, TileStep.TileUnannotated)));
        assertThat(pixels(russian.draw(l1z1x, TileStep.TileUnannotated)))
                .isEqualTo(pixels(english.draw(l1z1x, TileStep.TileUnannotated)));
    }

    @Test
    void localizedArtDoesNotAlterFoggedTiles() {
        Game game = new Game();
        game.newGameSetup();
        game.setName("tile-artwork-fog-locale-test");
        game.setFowMode(true);
        Player player = game.addPlayer("222", "sol");
        Tile tile = new Tile("01", "101");
        game.setTile(tile);
        tile.setTileFog(player, true);
        FogViewer viewer = new FogViewer(game, true, player);
        var english = TileLayers.forPreparedViewer(game, viewer, null, SupportedLanguage.EN);
        var russian = TileLayers.forPreparedViewer(game, viewer, null, SupportedLanguage.RU);

        assertThat(pixels(russian.draw(tile, TileStep.TileUnannotated)))
                .isEqualTo(pixels(english.draw(tile, TileStep.TileUnannotated)));
    }

    private static int[] pixels(BufferedImage image) {
        BufferedImage copy = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        copy.getGraphics().drawImage(image, 0, 0, null);
        return ((DataBufferInt) copy.getRaster().getDataBuffer()).getData();
    }
}
