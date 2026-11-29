package ti4.image.map;

import javax.annotation.Nullable;
import ti4.game.Player;
import ti4.image.playerarea.DossierAreas;
import ti4.settings.users.PlayerAreaStyle;

final class V2Sections {

    private V2Sections() {}

    @Nullable
    static PlayerAreaStyle style(RenderContext ctx) {
        Player viewer = ctx.fog().viewer();
        if (!DossierAreas.replacesOriginal(viewer, ctx.fog().isPrivate(), ctx.focusPlayer() != null)) {
            return null;
        }
        return DossierAreas.styleOf(viewer);
    }
}
