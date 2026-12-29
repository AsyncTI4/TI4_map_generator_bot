package ti4.image.playerarea;

import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.image.draw.WebsiteOverlays;
import ti4.image.io.ImageHelper;
import ti4.service.fow.FogViewer;
import ti4.service.map.MapRenderPreparationService;
import ti4.service.playerarea.PlayerAreaFacts;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;

public final class DossierAreas {

    private static final int GAP = 20;
    private static final int DOSSIER_GAP = 8;
    private static final int MARGIN = 20;
    private static final int STANDALONE_ORIGINAL_WIDTH = 3000;
    private static final int STANDALONE_ESTIMATE_PER_PLAYER = 900;
    private static final int FULL_WIDTH_MAX = 3000;
    private static final int SPECTATOR_SIZE = 22;
    private static final int SPECTATOR_LINE = 30;

    private DossierAreas() {}

    public static boolean replacesOriginal(@Nullable Player prefsOwner, boolean focused) {
        return !focused && prefsOwner != null && styleOf(prefsOwner) != PlayerAreaStyle.ORIGINAL;
    }

    public static PlayerAreaStyle styleOf(Player prefsOwner) {
        return prefsOwner.getFogPlayerAreaStyle();
    }

    public static PlayerAreaLayout layoutOf(Player prefsOwner) {
        return prefsOwner.getFogPlayerAreaLayout();
    }

    public static int drawAll(
            PlayerAreaContext ctx, PlayerAreaStyle style, PlayerAreaLayout layout, Point topLeft, int totalWidth) {
        List<Player> players = shownPlayers(ctx);
        if (players.isEmpty()) {
            return drawSpectators(ctx, topLeft.x, topLeft.y, totalWidth);
        }
        Graphics2D g2 = ctx.g2();
        DossierPaint.smooth(g2);
        int available = totalWidth - topLeft.x;
        if (style == PlayerAreaStyle.GLANCE) {
            int bottom = drawGlance(ctx, players, topLeft, available);
            return drawSpectators(ctx, topLeft.x, bottom + GAP, totalWidth);
        }
        int columns = layout.sideBySide(ctx.game().isFowMode())
                ? Math.max(1, (available + DOSSIER_GAP) / (Dossier.MIN_WIDTH + DOSSIER_GAP))
                : Math.max(1, (available + FULL_WIDTH_MAX - 1) / FULL_WIDTH_MAX);
        int width = (available - (columns - 1) * DOSSIER_GAP) / columns;
        List<Dossier> dossiers = new ArrayList<>();
        for (Player player : players) {
            dossiers.add(Dossier.of(ctx, player, style, width, columns > 1));
        }
        Dossier.alignTopBars(dossiers);
        int y = topLeft.y;
        for (int start = 0; start < dossiers.size(); start += columns) {
            List<Dossier> row = dossiers.subList(start, Math.min(start + columns, dossiers.size()));
            int rowHeight = row.stream().mapToInt(Dossier::height).max().orElse(0);
            for (int column = 0; column < row.size(); column++) {
                row.get(column).draw(g2, topLeft.x + column * (width + DOSSIER_GAP), y);
            }
            y += rowHeight + DOSSIER_GAP;
        }
        return drawSpectators(ctx, topLeft.x, y + GAP - DOSSIER_GAP, totalWidth);
    }

    private static int drawSpectators(PlayerAreaContext ctx, int x, int y, int totalWidth) {
        String names = ctx.game().getPlayers().values().stream()
                .filter(Player::isSpectator)
                .map(Player::getUserName)
                .collect(Collectors.joining(", "));
        if (names.isEmpty()) {
            return y;
        }
        Graphics2D g2 = ctx.g2();
        int maxWidth = totalWidth - x;
        int baseline = y + SPECTATOR_LINE;
        String line = "";
        for (String word : (Msg.of("image.dossier.spectators").build(ctx.language()) + "  " + names).split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && DossierPaint.width(g2, candidate, SPECTATOR_SIZE) > maxWidth) {
                DossierPaint.text(g2, line, SPECTATOR_SIZE, DossierPaint.MUTED, x, baseline);
                baseline += SPECTATOR_LINE;
                line = word;
            } else {
                line = candidate;
            }
        }
        DossierPaint.text(g2, line, SPECTATOR_SIZE, DossierPaint.MUTED, x, baseline);
        return baseline + GAP;
    }

    private static int drawGlance(PlayerAreaContext ctx, List<Player> players, Point topLeft, int available) {
        BufferedImage strip = PlayerAreaGlance.strip(ctx.game(), players);
        if (strip.getWidth() > available) {
            int height = Math.max(1, strip.getHeight() * available / strip.getWidth());
            strip = ImageHelper.scale(strip, available, height);
        }
        ctx.g2().drawImage(strip, topLeft.x, topLeft.y, null);
        return topLeft.y + strip.getHeight();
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
        return standalone(game, viewer, false);
    }

    public static BufferedImage standalone(Game game, Player viewer, boolean seesAll) {
        FogViewer fogViewer = seesAll ? FogViewer.unfogged(game) : new FogViewer(game, true, viewer);
        int seats = PlayerAreaFacts.seatsVisibleTo(game, viewer, seesAll).size();
        return standalone(game, fogViewer, seats, styleOf(viewer), layoutOf(viewer));
    }

    public static BufferedImage standaloneUnfogged(Game game, PlayerAreaStyle style, PlayerAreaLayout layout) {
        int seats = PlayerAreaFacts.seatsVisibleTo(game, null, true).size();
        return standalone(game, FogViewer.unfogged(game), seats, style, layout);
    }

    private static BufferedImage standalone(
            Game game, FogViewer fogViewer, int seatCount, PlayerAreaStyle style, PlayerAreaLayout layout) {
        MapRenderPreparationService.prepare(game, fogViewer);
        int seats = Math.max(1, seatCount);
        int width = style == PlayerAreaStyle.ORIGINAL || style == PlayerAreaStyle.GLANCE || !layout.sideBySide(true)
                ? STANDALONE_ORIGINAL_WIDTH
                : 2 * MARGIN + Math.min(2, seats) * (Dossier.MIN_WIDTH + DOSSIER_GAP) - DOSSIER_GAP;
        Painted painted =
                paint(game, fogViewer, style, layout, width, 2 * MARGIN + seats * STANDALONE_ESTIMATE_PER_PLAYER);
        if (painted.bottom() + MARGIN > painted.canvas().getHeight()) {
            painted = paint(game, fogViewer, style, layout, width, painted.bottom() + MARGIN);
        }
        int height = Math.clamp(painted.bottom() + MARGIN, 1, painted.canvas().getHeight());
        return painted.canvas().getSubimage(0, 0, width, height);
    }

    private static Painted paint(
            Game game, FogViewer fogViewer, PlayerAreaStyle style, PlayerAreaLayout layout, int width, int height) {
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
                    : drawAll(ctx, style, layout, topLeft, width - MARGIN);
            return new Painted(canvas, bottom);
        } finally {
            g2.dispose();
        }
    }
}
