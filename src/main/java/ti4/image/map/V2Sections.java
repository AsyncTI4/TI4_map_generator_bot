package ti4.image.map;

import javax.annotation.Nullable;
import ti4.game.Player;
import ti4.image.playerarea.DossierAreas;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;

final class V2Sections {

    private V2Sections() {}

    @Nullable
    static PlayerAreaStyle style(RenderContext ctx) {
        PlayerAreaOverride override = ctx.areaOverride();
        if (override != null) {
            return ctx.focusPlayer() == null && override.style() != PlayerAreaStyle.ORIGINAL ? override.style() : null;
        }
        Player owner = ctx.areaPrefsOwner();
        if (!DossierAreas.replacesOriginal(owner, ctx.focusPlayer() != null)) {
            return null;
        }
        return DossierAreas.styleOf(owner);
    }

    static PlayerAreaLayout layout(RenderContext ctx) {
        PlayerAreaOverride override = ctx.areaOverride();
        if (override != null) {
            return override.layout();
        }
        Player owner = ctx.areaPrefsOwner();
        return owner == null ? PlayerAreaLayout.AUTO : DossierAreas.layoutOf(owner);
    }
}
