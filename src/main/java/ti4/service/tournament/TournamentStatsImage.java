package ti4.service.tournament;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.image.draw.ColorUtil;
import ti4.image.draw.OutlinedText;
import ti4.image.draw.StarfieldPage;
import ti4.image.io.Fonts;

@UtilityClass
public class TournamentStatsImage {

    public record Bar(String label, int value, int highlighted) {

        int total() {
            return value + highlighted;
        }
    }

    public record Chart(String title, String valueLegend, String highlightLegend, List<Bar> bars) {}

    private static final int PANEL_WIDTH = 900;
    private static final int PANEL_HEIGHT = 620;
    private static final int GAP = 40;
    private static final int PADDING = 50;
    private static final int TITLE_HEIGHT = 70;
    private static final int LEGEND_HEIGHT = 50;
    private static final int LABEL_HEIGHT = 50;
    private static final Color PANEL_FILL = new Color(10, 12, 24, 205);
    private static final Color AXIS = new Color(255, 255, 255, 110);
    private static final Color VALUE_COLOR = ColorUtil.PropulsionTech;
    private static final Color HIGHLIGHT_COLOR = ColorUtil.CyberneticTech;

    public static BufferedImage draw(List<Chart> charts) {
        int width = PADDING * 2 + charts.size() * PANEL_WIDTH + (charts.size() - 1) * GAP;
        int height = PADDING * 2 + PANEL_HEIGHT;
        StarfieldPage page = new StarfieldPage(width, height);
        Graphics2D g2 = page.graphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int x = page.left() + PADDING;
        int y = page.top() + PADDING;
        for (Chart chart : charts) {
            drawChart(g2, chart, new Rectangle(x, y, PANEL_WIDTH, PANEL_HEIGHT));
            x += PANEL_WIDTH + GAP;
        }
        return page.crop(page.left() + width, page.top() + height);
    }

    private static void drawChart(Graphics2D g2, Chart chart, Rectangle panel) {
        g2.setColor(PANEL_FILL);
        g2.fillRoundRect(panel.x, panel.y, panel.width, panel.height, 40, 40);
        OutlinedText.drawCentered(
                g2, chart.title(), new Rectangle(panel.x, panel.y + 10, panel.width, TITLE_HEIGHT), font(48));
        drawLegend(g2, chart, panel);

        int left = panel.x + PADDING;
        int right = panel.x + panel.width - PADDING;
        int top = panel.y + TITLE_HEIGHT + LEGEND_HEIGHT + 30;
        int baseline = panel.y + panel.height - PADDING - LABEL_HEIGHT;
        g2.setColor(AXIS);
        g2.fillRect(left, baseline, right - left, 3);
        List<Bar> bars = chart.bars();
        if (bars.isEmpty()) {
            OutlinedText.drawCentered(
                    g2, "No data yet", new Rectangle(left, top, right - left, baseline - top), font(36));
            return;
        }
        int max = Math.max(1, bars.stream().mapToInt(Bar::total).max().orElse(1));
        int slot = (right - left) / bars.size();
        int barWidth = Math.max(8, (int) (slot * 0.7));
        int usable = baseline - top - 50;
        for (int i = 0; i < bars.size(); i++) {
            Bar bar = bars.get(i);
            int barX = left + i * slot + (slot - barWidth) / 2;
            int valueHeight = bar.value() * usable / max;
            int highlightHeight = bar.highlighted() * usable / max;
            g2.setColor(VALUE_COLOR);
            g2.fillRoundRect(barX, baseline - valueHeight, barWidth, valueHeight, 10, 10);
            g2.setColor(HIGHLIGHT_COLOR);
            g2.fillRoundRect(barX, baseline - valueHeight - highlightHeight, barWidth, highlightHeight, 10, 10);
            int barTop = baseline - valueHeight - highlightHeight;
            if (bar.total() > 0) {
                OutlinedText.drawCentered(
                        g2, String.valueOf(bar.total()), new Rectangle(barX, barTop - 45, barWidth, 40), font(30));
            }
            OutlinedText.drawCentered(
                    g2, bar.label(), new Rectangle(left + i * slot, baseline + 8, slot, LABEL_HEIGHT), font(28));
        }
    }

    private static void drawLegend(Graphics2D g2, Chart chart, Rectangle panel) {
        int y = panel.y + TITLE_HEIGHT + 10;
        int x = panel.x + PADDING;
        x = drawLegendItem(g2, chart.valueLegend(), VALUE_COLOR, x, y);
        if (chart.highlightLegend() != null) drawLegendItem(g2, chart.highlightLegend(), HIGHLIGHT_COLOR, x + 40, y);
    }

    private static int drawLegendItem(Graphics2D g2, String text, Color color, int x, int y) {
        g2.setColor(color);
        g2.fillRoundRect(x, y + 8, 28, 28, 8, 8);
        g2.setFont(font(28));
        int textWidth = g2.getFontMetrics().stringWidth(text);
        OutlinedText.drawCentered(g2, text, new Rectangle(x + 38, y, textWidth, 44), font(28));
        return x + 38 + textWidth;
    }

    private static Font font(int size) {
        Font font = Fonts.ti(size);
        return font == null ? new Font(Font.SANS_SERIF, Font.BOLD, size) : font;
    }
}
