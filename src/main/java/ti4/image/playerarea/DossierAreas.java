package ti4.image.playerarea;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Player;
import ti4.image.draw.WebsiteOverlays;
import ti4.service.fow.FogViewer;
import ti4.service.map.MapRenderPreparationService;
import ti4.service.playerarea.PlayerAreaFacts;
import ti4.settings.users.PlayerAreaStyle;

public final class DossierAreas {

    private static final int GAP = 20;
    private static final int MARGIN = 20;
    private static final int STANDALONE_ORIGINAL_WIDTH = 3000;
    private static final int STANDALONE_ESTIMATE_PER_PLAYER = 900;

    private DossierAreas() {}

    public static boolean replacesOriginal(@Nullable Player viewer, boolean fogPrivate, boolean focused) {
        return fogPrivate && !focused && viewer != null && styleOf(viewer) != PlayerAreaStyle.ORIGINAL;
    }

    public static PlayerAreaStyle styleOf(Player viewer) {
        return viewer.getFogPlayerAreaStyle();
    }

    public static int drawAll(PlayerAreaContext ctx, PlayerAreaStyle style, Point topLeft, int totalWidth) {
        List<Player> players = shownPlayers(ctx);
        if (players.isEmpty()) {
            return PlayerAreas.drawSpectators(ctx, topLeft.x, topLeft.y, totalWidth);
        }
        Graphics2D g2 = ctx.g2();
        DossierPaint.smooth(g2);
        int available = totalWidth - topLeft.x;
        int columns = Math.max(1, (available + GAP) / (Dossier.MIN_WIDTH + GAP));
        int width = (available - (columns - 1) * GAP) / columns;
        int y = topLeft.y;
        for (int start = 0; start < players.size(); start += columns) {
            List<Dossier> row = new ArrayList<>();
            for (int index = start; index < Math.min(start + columns, players.size()); index++) {
                row.add(Dossier.of(ctx, players.get(index), style, width));
            }
            int rowHeight = row.stream().mapToInt(Dossier::height).max().orElse(0);
            for (int column = 0; column < row.size(); column++) {
                row.get(column).draw(g2, topLeft.x + column * (width + GAP), y);
            }
            y += rowHeight + GAP;
        }
        return PlayerAreas.drawSpectators(ctx, topLeft.x, y, totalWidth);
    }

    private static List<Player> shownPlayers(PlayerAreaContext ctx) {
        List<Player> players = new ArrayList<>(ctx.game().getRealAndEliminatedPlayers().stream()
                .filter(player -> !PlayerArea.isSkipped(ctx, player))
                .toList());
        Player viewer = ctx.viewer();
        if (viewer != null && players.remove(viewer)) {
            players.addFirst(viewer);
        }
        return players;
    }

    private record Painted(BufferedImage canvas, int bottom) {}

    public static BufferedImage standalone(Game game, Player viewer) {
        FogViewer fogViewer = new FogViewer(game, true, viewer);
        MapRenderPreparationService.prepare(game, fogViewer);
        PlayerAreaStyle style = styleOf(viewer);
        int seats =
                Math.max(1, PlayerAreaFacts.seatsVisibleTo(game, viewer, false).size());
        int width = style == PlayerAreaStyle.ORIGINAL
                ? STANDALONE_ORIGINAL_WIDTH
                : 2 * MARGIN + Math.min(2, seats) * (Dossier.MIN_WIDTH + GAP) - GAP;
        Painted painted = paint(game, fogViewer, style, width, 2 * MARGIN + seats * STANDALONE_ESTIMATE_PER_PLAYER);
        if (painted.bottom() + MARGIN > painted.canvas().getHeight()) {
            painted = paint(game, fogViewer, style, width, painted.bottom() + MARGIN);
        }
        int height = Math.clamp(painted.bottom() + MARGIN, 1, painted.canvas().getHeight());
        return painted.canvas().getSubimage(0, 0, width, height);
    }

    private static Painted paint(Game game, FogViewer fogViewer, PlayerAreaStyle style, int width, int height) {
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = canvas.createGraphics();
        try {
            g2.setColor(DossierPaint.BACKGROUND);
            g2.fillRect(0, 0, width, height);
            PlayerAreaContext ctx =
                    PlayerAreaContext.of(g2, game, fogViewer, new WebsiteOverlays(), new NeighbourMap(game));
            Point topLeft = new Point(MARGIN, MARGIN);
            int bottom = style == PlayerAreaStyle.ORIGINAL
                    ? PlayerAreas.drawAll(ctx, topLeft, width - MARGIN)
                    : drawAll(ctx, style, topLeft, width - MARGIN);
            return new Painted(canvas, bottom);
        } finally {
            g2.dispose();
        }
    }
}
