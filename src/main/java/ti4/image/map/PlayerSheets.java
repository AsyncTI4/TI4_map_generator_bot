package ti4.image.map;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import ti4.game.Game;
import ti4.helpers.DisplayType;
import ti4.image.draw.WebsiteOverlays;
import ti4.image.playerarea.ScoringBand;
import ti4.service.fow.FogViewer;
import ti4.settings.users.PlayerAreaStyle;

final class PlayerSheets {

    private static final int MARGIN = 20;
    private static final int BANDS_MAX_HEIGHT = 4000;

    private PlayerSheets() {}

    static BufferedImage withScoringAndLaws(Game game, FogViewer viewer, PlayerAreaStyle style, BufferedImage areas) {
        int width = areas.getWidth();
        BufferedImage bands = new BufferedImage(width, BANDS_MAX_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = bands.createGraphics();
        int bandsBottom;
        try {
            g2.setColor(ScoringBand.background());
            g2.fillRect(0, 0, width, BANDS_MAX_HEIGHT);
            bandsBottom = style == PlayerAreaStyle.ORIGINAL
                    ? drawClassic(g2, game, viewer)
                    : drawV2(g2, game, viewer, style, width - 2 * MARGIN);
        } finally {
            g2.dispose();
        }
        int top = Math.min(bandsBottom, BANDS_MAX_HEIGHT);
        BufferedImage sheet = new BufferedImage(width, top + areas.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D sheetGraphics = sheet.createGraphics();
        try {
            sheetGraphics.drawImage(bands.getSubimage(0, 0, width, top), 0, 0, null);
            sheetGraphics.drawImage(areas, 0, top, null);
        } finally {
            sheetGraphics.dispose();
        }
        return sheet;
    }

    private static int drawV2(Graphics2D g2, Game game, FogViewer viewer, PlayerAreaStyle style, int bandWidth) {
        FogView fog = FogView.of(game, viewer);
        WebsiteOverlays overlays = new WebsiteOverlays();
        int y = ScoringBandSection.drawBand(g2, game, fog, overlays, style, MARGIN, MARGIN, bandWidth);
        return LawsBandSection.drawBand(g2, game, fog, overlays, style, true, MARGIN, y, bandWidth);
    }

    private static int drawClassic(Graphics2D g2, Game game, FogViewer viewer) {
        RenderContext ctx = RenderContext.build(new MapRenderRequest(game, DisplayType.stats, null, null), viewer);
        int y = ScoreTrackSection.draw(ctx, g2, MARGIN, MARGIN);
        if (PriorityTrackSection.isShown(game)) {
            y = PriorityTrackSection.draw(ctx, g2, MARGIN, y);
        }
        y = ObjectivesSection.draw(ctx, g2, MARGIN, y);
        y = LawsAndEventsSection.drawLaws(ctx, g2, MARGIN, y);
        return LawsAndEventsSection.drawEvents(ctx, g2, MARGIN, y);
    }
}
