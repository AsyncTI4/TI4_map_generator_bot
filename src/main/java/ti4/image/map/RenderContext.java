package ti4.image.map;

import javax.annotation.Nullable;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.DisplayType;
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.WebsiteOverlays;
import ti4.image.playerarea.NeighbourMap;
import ti4.service.fow.FogViewer;

final class RenderContext {

    private final Game game;

    private final DisplayType displayType;
    private final DisplayType basicType;
    private final FogView fog;
    private final NeighbourMap neighbours;
    private final WebsiteOverlays overlays;
    private final MapSideStatLayout statLayout;
    private final int scoreTokenSpacing;
    private final BoardLayout board;
    private final MapCanvasLayout canvas;
    private final MapFocus focus;
    private final Player areaPrefsOwner;
    private final PlayerAreaOverride areaOverride;
    private final SupportedLanguage language;

    private RenderContext(
            Game game,
            DisplayType displayType,
            DisplayType basicType,
            FogView fog,
            NeighbourMap neighbours,
            WebsiteOverlays overlays,
            MapSideStatLayout statLayout,
            int scoreTokenSpacing,
            BoardLayout board,
            MapCanvasLayout canvas,
            MapFocus focus,
            @Nullable Player areaPrefsOwner,
            @Nullable PlayerAreaOverride areaOverride) {
        this.game = game;
        this.areaPrefsOwner = areaPrefsOwner;
        this.areaOverride = areaOverride;
        this.displayType = displayType;
        this.basicType = basicType;
        this.fog = fog;
        this.neighbours = neighbours;
        this.overlays = overlays;
        this.statLayout = statLayout;
        this.scoreTokenSpacing = scoreTokenSpacing;
        this.board = board;
        this.canvas = canvas;
        this.focus = focus;
        this.language = Lang.of(game);
    }

    static RenderContext build(MapRenderRequest request, FogViewer viewer) {
        Game game = request.game();
        NeighbourMap neighbours = new NeighbourMap(game);
        DisplayType displayType = effectiveDisplayType(game, request.displayType());
        DisplayType basicType = basicTypeOf(displayType);
        int scoreTokenSpacing = ObjectiveBox.scoreTokenSpacing();
        FogView fog = FogView.of(game, viewer);
        MapSideStatLayout statLayout = new MapSideStatLayout(game, fog);
        BoardLayout board = BoardLayout.resolve(
                game, displayType, basicType, request.segment(), fog, statLayout, scoreTokenSpacing);
        MapCanvasLayout canvas = MapCanvasLayout.of(game, displayType, basicType, fog, neighbours, board);
        return new RenderContext(
                game,
                displayType,
                basicType,
                fog,
                neighbours,
                new WebsiteOverlays(),
                statLayout,
                scoreTokenSpacing,
                board,
                canvas,
                request.focus(),
                areaPrefsOwner(game, request.event(), viewer),
                request.areaOverride());
    }

    @Nullable
    private static Player areaPrefsOwner(Game game, @Nullable GenericInteractionCreateEvent event, FogViewer viewer) {
        if (viewer.privateView()) {
            return viewer.player();
        }
        if (event == null || !game.isFowMode() || !FoWHelper.isGameMasterInGmRoom(game, event)) {
            return null;
        }
        return game.getPlayer(event.getUser().getId());
    }

    private static DisplayType effectiveDisplayType(Game game, @Nullable DisplayType requested) {
        if (game.getDisplayTypeForced() != null) {
            return game.getDisplayTypeForced();
        }
        if (requested == null) {
            return DisplayType.all;
        }
        return requested;
    }

    private static DisplayType basicTypeOf(DisplayType displayType) {
        return switch (displayType) {
            case stats -> DisplayType.stats;
            case map,
                    wormholes,
                    anomalies,
                    legendaries,
                    empties,
                    aetherstream,
                    spacecannon,
                    traits,
                    techskips,
                    attachments,
                    faunus,
                    shipless,
                    unlocked -> DisplayType.map;
            default -> DisplayType.all;
        };
    }

    Game game() {
        return game;
    }

    SupportedLanguage language() {
        return language;
    }

    DisplayType displayType() {
        return displayType;
    }

    DisplayType basicType() {
        return basicType;
    }

    boolean drawsBoard() {
        return basicType == DisplayType.all || basicType == DisplayType.map;
    }

    boolean isLandscape() {
        return canvas.isLandscape();
    }

    FogView fog() {
        return fog;
    }

    NeighbourMap neighbours() {
        return neighbours;
    }

    WebsiteOverlays overlays() {
        return overlays;
    }

    MapSideStatLayout statLayout() {
        return statLayout;
    }

    int scoreTokenSpacing() {
        return scoreTokenSpacing;
    }

    BoardLayout board() {
        return board;
    }

    MapCanvasLayout canvas() {
        return canvas;
    }

    @Nullable
    MapFocus focus() {
        return focus;
    }

    @Nullable
    Player areaPrefsOwner() {
        return areaPrefsOwner;
    }

    @Nullable
    PlayerAreaOverride areaOverride() {
        return areaOverride;
    }

    @Nullable
    Player focusPlayer() {
        return focus == null ? null : game.getPlayerFromColorOrFaction(focus.faction());
    }
}
