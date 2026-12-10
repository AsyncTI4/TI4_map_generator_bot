package ti4.image.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.DisplayType;
import ti4.model.Mapper;
import ti4.service.map.PlayerAreaPreview;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;
import ti4.testUtils.BaseTi4Test;

// The private Refresh Map preview renders V2 player areas in a non-fog game through PlayerAreaOverride.
class PlayerAreaOverrideRenderTest extends BaseTi4Test {

    private static final List<String> FACTIONS = List.of("sol", "hacan", "jolnar", "letnev", "xxcha", "mentak");
    private static final List<String> COLORS = List.of("blue", "yellow", "purple", "red", "green", "orange");

    private Game game;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.newGameSetup();
        game.setName("player-area-override-test");
        MapFrame.positionsWithin("000", 3).forEach(position -> game.setTile(new Tile("19", position)));
        for (int i = 0; i < FACTIONS.size(); i++) {
            String faction = FACTIONS.get(i);
            Player player = game.addPlayer("p" + i, faction);
            player.setFaction(game, faction);
            player.setColor(COLORS.get(i));
            player.setUnitsOwned(new HashSet<>(Mapper.getFaction(faction).getUnits()));
        }
    }

    private RenderContext context(PlayerAreaOverride override, MapFocus focus) {
        return MapRenderer.resolve(new MapRenderRequest(game, DisplayType.all, null, null, focus, override));
    }

    private BufferedImage render(PlayerAreaOverride override) {
        return MapRenderer.render(
                        new MapRenderRequest(game, DisplayType.all, null, null, null, override),
                        RenderTimings.disabled())
                .canvas();
    }

    private static int[] pixels(BufferedImage image) {
        if (image.getRaster().getDataBuffer() instanceof DataBufferInt ints) {
            return ints.getData();
        }
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    @Test
    void withoutAnOverrideANonFogGameStaysClassic() {
        assertNull(V2Sections.style(context(null, null)));
        assertEquals(PlayerAreaLayout.AUTO, V2Sections.layout(context(null, null)));
    }

    @Test
    void anOverrideSwitchesANonFogGameToItsStyleAndLayout() {
        RenderContext ctx = context(new PlayerAreaOverride(PlayerAreaStyle.EMOJI, PlayerAreaLayout.SIDE_BY_SIDE), null);

        assertEquals(PlayerAreaStyle.EMOJI, V2Sections.style(ctx));
        assertEquals(PlayerAreaLayout.SIDE_BY_SIDE, V2Sections.layout(ctx));
    }

    @Test
    void anOriginalOverrideOrAFocusedRenderStaysClassic() {
        PlayerAreaOverride original = new PlayerAreaOverride(PlayerAreaStyle.ORIGINAL, PlayerAreaLayout.AUTO);
        PlayerAreaOverride emoji = new PlayerAreaOverride(PlayerAreaStyle.EMOJI, PlayerAreaLayout.AUTO);

        assertNull(V2Sections.style(context(original, null)));
        assertNull(V2Sections.style(context(emoji, new MapFocus("sol", Set.of("000")))));
    }

    @Test
    void everyV2StyleAndLayoutRendersANonFogGame() {
        int[] classic = pixels(render(null));
        for (PlayerAreaStyle style : PlayerAreaStyle.values()) {
            if (style == PlayerAreaStyle.ORIGINAL) continue;
            for (PlayerAreaLayout layout : PlayerAreaLayout.values()) {
                BufferedImage image = render(new PlayerAreaOverride(style, layout));
                assertTrue(image.getWidth() > 0 && image.getHeight() > 0, style + "/" + layout);
                assertFalse(Arrays.equals(classic, pixels(image)), style + "/" + layout + " drew the classic areas");
            }
        }
    }

    @Test
    void classicRenderIsUnchangedByANullOverride() {
        assertTrue(Arrays.equals(
                pixels(render(null)),
                pixels(MapRenderer.render(
                                new MapRenderRequest(game, DisplayType.all, null, null), RenderTimings.disabled())
                        .canvas())));
    }

    @Test
    void thePreviewIsOfferedToTheTesterInNonFogGamesOnly() {
        assertTrue(PlayerAreaPreview.isOffered(game, "153955721774497792"));
        assertFalse(PlayerAreaPreview.isOffered(game, "p0"));
        game.setFowMode(true);
        assertFalse(PlayerAreaPreview.isOffered(game, "153955721774497792"));
    }
}
