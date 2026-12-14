package ti4.image.map;

import java.awt.image.BufferedImage;
import ti4.game.Game;
import ti4.helpers.DisplayType;
import ti4.helpers.RenderRandom;
import ti4.i18n.SupportedLanguage;
import ti4.image.FakeImageNetwork;

/**
 * Lets tests outside ti4.image.map paint a whole map (DisplayType.all) the way MapRenderer does, with no network and
 * neutral render randomness, and see which language the render context resolved.
 */
public final class MapRenderProbe {

    public record Result(SupportedLanguage language, BufferedImage canvas) {}

    private MapRenderProbe() {}

    public static Result paintAll(Game game) throws Exception {
        try (FakeImageNetwork network = FakeImageNetwork.notFound();
                AutoCloseable random = RenderRandom.neutral()) {
            RenderContext context = MapRenderer.resolve(new MapRenderRequest(game, DisplayType.all, null, null));
            BufferedImage canvas = MapRenderer.paint(context, RenderTimings.disabled());
            return new Result(context.language(), canvas);
        }
    }
}
