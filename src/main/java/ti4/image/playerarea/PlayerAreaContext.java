package ti4.image.playerarea;

import java.awt.Graphics2D;
import java.util.Map;
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Units.UnitKey;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.image.draw.WebsiteOverlays;
import ti4.service.fow.FogViewer;
import ti4.service.map.PlayerAreaSupplies;

public final class PlayerAreaContext {

    private final Graphics2D g2;
    private final Game game;
    private final FogViewer fogViewer;
    private final WebsiteOverlays overlays;
    private final NeighbourMap neighbours;
    private final SupportedLanguage language;
    private Map<UnitKey, Integer> unitsOnBoard;
    private Player onlyPlayer;

    private PlayerAreaContext(
            Graphics2D g2, Game game, FogViewer fogViewer, WebsiteOverlays overlays, NeighbourMap neighbours) {
        this.g2 = g2;
        this.game = game;
        this.fogViewer = fogViewer;
        this.overlays = overlays;
        this.neighbours = neighbours;
        this.language = Lang.of(game);
    }

    public static PlayerAreaContext of(
            Graphics2D g2, Game game, FogViewer fogViewer, WebsiteOverlays overlays, NeighbourMap neighbours) {
        return new PlayerAreaContext(g2, game, fogViewer, overlays, neighbours);
    }

    public PlayerAreaContext onlyShowing(@Nullable Player player) {
        onlyPlayer = player;
        return this;
    }

    boolean showsOnePlayer() {
        return onlyPlayer != null;
    }

    boolean excludes(Player player) {
        return onlyPlayer != null && onlyPlayer != player;
    }

    public static PlayerAreaContext publicView(Graphics2D g2, Game game, WebsiteOverlays overlays) {
        return of(g2, game, FogViewer.unfogged(game), overlays, new NeighbourMap(game));
    }

    public SupportedLanguage language() {
        return language;
    }

    Graphics2D g2() {
        return g2;
    }

    Game game() {
        return game;
    }

    boolean fogPrivate() {
        return fogViewer.privateView();
    }

    @Nullable
    Player viewer() {
        return fogViewer.privateView() ? fogViewer.player() : null;
    }

    WebsiteOverlays overlays() {
        return overlays;
    }

    NeighbourMap neighbours() {
        return neighbours;
    }

    Map<UnitKey, Integer> unitsOnBoard() {
        if (unitsOnBoard == null) {
            unitsOnBoard = PlayerAreaSupplies.unitsOnBoard(game);
        }
        return unitsOnBoard;
    }

    boolean hidesStatsOf(Player player) {
        return fogViewer.privateView() && !fogViewer.canSeeStats(player);
    }

    boolean hidesStatsInArea(Player areaOwner, Player cardOwner) {
        return areaOwner != viewer() && hidesStatsOf(cardOwner);
    }
}
