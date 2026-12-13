package ti4.image.tile;

import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.DisplayType;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.service.fow.FogViewer;

record TileScene(
        Game game,
        @Nullable DisplayType displayType,
        FogViewer viewer,
        RenderWarnings warnings,
        HyperlaneView hyperlanes,
        SupportedLanguage language) {
    TileScene(Game game, @Nullable DisplayType displayType, FogViewer viewer, RenderWarnings warnings) {
        this(
                game,
                displayType,
                viewer,
                warnings,
                viewer.privateView() && viewer.player() != null ? Lang.of(viewer.player()) : Lang.of(game));
    }

    TileScene(
            Game game,
            @Nullable DisplayType displayType,
            FogViewer viewer,
            RenderWarnings warnings,
            SupportedLanguage language) {
        this(game, displayType, viewer, warnings, new HyperlaneView(game, viewer), language);
    }

    boolean isPrivateView() {
        return viewer.privateView();
    }

    @Nullable
    Player fowPlayer() {
        return viewer.player();
    }

    boolean hidesFogged(Tile tile) {
        return isPrivateView() && tile.hasFog(fowPlayer());
    }

    boolean seesPosition(String position) {
        if (!isPrivateView()) {
            return true;
        }
        Tile tile = game.getTileByPosition(position);
        return tile != null && !tile.hasFog(fowPlayer());
    }

    boolean showsGeneric(@Nullable Player owner) {
        return isPrivateView() && !viewer.canSeeStats(owner);
    }
}
