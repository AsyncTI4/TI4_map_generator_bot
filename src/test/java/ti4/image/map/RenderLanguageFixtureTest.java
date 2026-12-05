package ti4.image.map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.DisplayType;
import ti4.helpers.RenderRandom;
import ti4.i18n.LanguageAllowlist;
import ti4.i18n.SupportedLanguage;
import ti4.image.FakeImageNetwork;
import ti4.image.draw.ImageText;
import ti4.image.draw.WebsiteOverlays;
import ti4.image.playerarea.PlayerAreaContext;
import ti4.testUtils.BaseTi4Test;

/**
 * Renders a real save with the game language set, so the language reaches RenderContext and PlayerAreaContext and the
 * non-English layout paths (measured label widths, pixel trimming of user names) run end to end. The renamed user
 * name is glyph-coverage data only (four Cyrillic capitals, not a word): the TI font lacks them, so they go through
 * the fallback font and must not be counted as undrawable.
 */
class RenderLanguageFixtureTest extends BaseTi4Test {

    private static final File SAVE = new File("src/test/resources/maps/pbd15036.txt");
    private static final String GLYPH_COVERAGE_NAME = "ЖИВО";

    private LanguageAllowlist allowlist;

    @BeforeEach
    void captureAllowlist() {
        allowlist = LanguageAllowlist.capture();
    }

    @AfterEach
    void restoreAllowlist() {
        allowlist.restore();
    }

    @Test
    void aRussianGameRendersWithTheLanguageInBothContexts() throws Exception {
        Game game = load();
        Player player = game.getRealPlayers().getFirst();
        player.setUserName(GLYPH_COVERAGE_NAME);
        game.setLanguage(SupportedLanguage.RU.tag());
        allowlist.set(game.getName());

        long undrawableBefore = ImageText.undrawableCodePoints().sum();
        RenderContext context = renderAll(game);

        assertEquals(SupportedLanguage.RU, context.language());
        assertEquals(SupportedLanguage.RU, playerAreaLanguage(game));
        assertEquals(undrawableBefore, ImageText.undrawableCodePoints().sum());
    }

    @Test
    void aGameWithTheDefaultLanguageRendersInEnglish() throws Exception {
        Game game = load();
        allowlist.set(game.getName());

        RenderContext context = renderAll(game);

        assertEquals(SupportedLanguage.EN, context.language());
        assertEquals(SupportedLanguage.EN, playerAreaLanguage(game));
    }

    @Test
    void aRussianGameOutsideTheAllowlistRendersInEnglish() throws Exception {
        Game game = load();
        game.setLanguage(SupportedLanguage.RU.tag());
        allowlist.clear();

        RenderContext context = renderAll(game);

        assertEquals(SupportedLanguage.EN, context.language());
        assertEquals(SupportedLanguage.EN, playerAreaLanguage(game));
    }

    private static RenderContext renderAll(Game game) throws Exception {
        try (FakeImageNetwork network = FakeImageNetwork.notFound();
                AutoCloseable random = RenderRandom.neutral()) {
            RenderContext context = MapRenderer.resolve(new MapRenderRequest(game, DisplayType.all, null, null));
            BufferedImage[] canvas = new BufferedImage[1];
            assertDoesNotThrow(() -> canvas[0] = MapRenderer.paint(context, RenderTimings.disabled()));
            assertNotNull(canvas[0]);
            return context;
        }
    }

    private static SupportedLanguage playerAreaLanguage(Game game) {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            return PlayerAreaContext.publicView(graphics, game, new WebsiteOverlays())
                    .language();
        } finally {
            graphics.dispose();
        }
    }

    private static Game load() throws Exception {
        Class<?> loader = Class.forName("ti4.game.persistence.GameLoadService");
        Method readGame = loader.getDeclaredMethod("readGame", File.class);
        readGame.setAccessible(true);
        return (Game) readGame.invoke(null, SAVE);
    }
}
