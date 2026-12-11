package ti4.service.tournament;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Locale;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import ti4.image.draw.ColorUtil;
import ti4.image.draw.HorizontalAlign;
import ti4.image.draw.ImageText;
import ti4.image.draw.OutlinedText;
import ti4.image.draw.VerticalAlign;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;
import ti4.image.io.RemoteImages;

@UtilityClass
public class TournamentFactionTable {

    public record Row(
            String faction,
            String emoji,
            String name,
            int picks,
            double averageVictoryPoints,
            Double averageSliceValue,
            Double averageVersusTable) {}

    static final int FEW_PICKS = 3;
    private static final int ROWS_PER_COLUMN_TARGET = 18;
    private static final int PADDING = 40;
    private static final int TITLE_HEIGHT = 80;
    private static final int HEADER_HEIGHT = 50;
    private static final int ROW_HEIGHT = 46;
    private static final int ICON = 36;
    private static final int NAME_WIDTH = 470;
    private static final int NUMBER_WIDTH = 130;
    private static final int NUMBER_COLUMNS = 4;
    private static final int COLUMN_WIDTH = 16 + ICON + 14 + NAME_WIDTH + NUMBER_COLUMNS * NUMBER_WIDTH + 16;
    private static final int GAP = 30;
    private static final Color BACKGROUND = new Color(10, 12, 24);
    private static final Color PANEL = new Color(24, 28, 48);
    private static final Color STRIPE = new Color(32, 37, 62);
    private static final Color HEADER = new Color(170, 180, 210);
    private static final Color DIM = new Color(140, 140, 150);
    private static final Color STRONGER = ColorUtil.BioticTech;
    private static final Color WEAKER = ColorUtil.WarfareTech;
    private static final List<String> HEADERS = List.of("Picks", "Avg VP", "Slice", "vs table");

    record Layout(int columns, int rowsPerColumn, int width, int height) {}

    static Layout layout(int rows) {
        int columns = Math.max(1, (int) Math.round(Math.sqrt(rows / (double) ROWS_PER_COLUMN_TARGET)));
        int rowsPerColumn = Math.max(1, (rows + columns - 1) / columns);
        int width = PADDING * 2 + columns * COLUMN_WIDTH + (columns - 1) * GAP;
        int height = PADDING * 2 + TITLE_HEIGHT + HEADER_HEIGHT + rowsPerColumn * ROW_HEIGHT;
        return new Layout(columns, rowsPerColumn, width, height);
    }

    public static BufferedImage draw(List<Row> rows) {
        Layout layout = layout(rows.size());
        BufferedImage image = new BufferedImage(layout.width(), layout.height(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(BACKGROUND);
        g2.fillRect(0, 0, layout.width(), layout.height());
        g2.setFont(TournamentStatsImage.font(44));
        OutlinedText.draw(
                g2,
                "Factions · dimmed: fewer than " + FEW_PICKS + " picks",
                PADDING,
                PADDING + TITLE_HEIGHT / 2,
                Color.WHITE,
                HorizontalAlign.Left,
                VerticalAlign.Center,
                null,
                Color.BLACK);
        int top = PADDING + TITLE_HEIGHT;
        for (int column = 0; column < layout.columns(); column++) {
            int from = column * layout.rowsPerColumn();
            if (from >= rows.size()) break;
            int to = Math.min(rows.size(), from + layout.rowsPerColumn());
            int left = PADDING + column * (COLUMN_WIDTH + GAP);
            drawColumn(g2, rows.subList(from, to), left, top, layout.rowsPerColumn());
        }
        g2.dispose();
        return image;
    }

    private static void drawColumn(Graphics2D g2, List<Row> rows, int left, int top, int rowsPerColumn) {
        g2.setColor(PANEL);
        g2.fillRoundRect(left, top, COLUMN_WIDTH, HEADER_HEIGHT + rowsPerColumn * ROW_HEIGHT, 24, 24);
        g2.setFont(TournamentStatsImage.font(26));
        int headerY = top + HEADER_HEIGHT / 2;
        text(g2, "Faction", left + 16 + ICON + 14, headerY, HEADER, HorizontalAlign.Left);
        for (int i = 0; i < HEADERS.size(); i++) {
            text(g2, HEADERS.get(i), numberRight(left, i), headerY, HEADER, HorizontalAlign.Right);
        }
        g2.setFont(TournamentStatsImage.font(28));
        for (int i = 0; i < rows.size(); i++) {
            int rowTop = top + HEADER_HEIGHT + i * ROW_HEIGHT;
            if (i % 2 == 0) {
                g2.setColor(STRIPE);
                g2.fillRect(left + 8, rowTop, COLUMN_WIDTH - 16, ROW_HEIGHT);
            }
            drawRow(g2, rows.get(i), left, rowTop);
        }
    }

    private static void drawRow(Graphics2D g2, Row row, int left, int rowTop) {
        int middle = rowTop + ROW_HEIGHT / 2;
        Color color = row.picks() < FEW_PICKS ? DIM : Color.WHITE;
        BufferedImage icon = icon(row);
        if (icon != null) g2.drawImage(icon, left + 16, middle - ICON / 2, ICON, ICON, null);
        int nameLeft = left + 16 + ICON + 14;
        text(g2, fit(g2, row.name(), NAME_WIDTH - 10), nameLeft, middle, color, HorizontalAlign.Left);
        text(g2, "×" + row.picks(), numberRight(left, 0), middle, color, HorizontalAlign.Right);
        text(g2, oneDecimal(row.averageVictoryPoints()), numberRight(left, 1), middle, color, HorizontalAlign.Right);
        if (row.averageSliceValue() != null) {
            text(g2, oneDecimal(row.averageSliceValue()), numberRight(left, 2), middle, color, HorizontalAlign.Right);
        }
        if (row.averageVersusTable() != null) {
            text(
                    g2,
                    signed(row.averageVersusTable()),
                    numberRight(left, 3),
                    middle,
                    versusColor(row.averageVersusTable(), color),
                    HorizontalAlign.Right);
        }
    }

    private static int numberRight(int left, int index) {
        return left + 16 + ICON + 14 + NAME_WIDTH + (index + 1) * NUMBER_WIDTH;
    }

    private static Color versusColor(double versus, Color neutral) {
        if (versus >= 0.5) return STRONGER;
        if (versus <= -0.5) return WEAKER;
        return neutral;
    }

    private static void text(Graphics2D g2, String text, int x, int y, Color color, HorizontalAlign align) {
        OutlinedText.draw(g2, text, x, y, color, align, VerticalAlign.Center, null, Color.BLACK);
    }

    private static String fit(Graphics2D g2, String text, int maxWidth) {
        if (ImageText.stringWidth(g2, text) <= maxWidth) return text;
        int room = maxWidth - ImageText.stringWidth(g2, "…");
        return ImageText.trimToWidth(g2, text, room).stripTrailing() + "…";
    }

    private static BufferedImage icon(Row row) {
        String localIcon = ImageResources.faction(row.faction() + ".png");
        if (localIcon != null) return ImageHelper.readScaled(localIcon, ICON, ICON);
        return StringUtils.isBlank(row.emoji()) ? null : RemoteImages.emoji(row.emoji(), ICON);
    }

    static String signed(double value) {
        String number = oneDecimal(Math.abs(value));
        if ("0.0".equals(number)) return "±0.0";
        return (value > 0 ? "+" : "−") + number;
    }

    private static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
