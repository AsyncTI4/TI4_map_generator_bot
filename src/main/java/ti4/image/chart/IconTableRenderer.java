package ti4.image.chart;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.image.chart.IconTable.Cell;
import ti4.image.chart.IconTable.Column;
import ti4.image.chart.IconTable.Row;
import ti4.image.draw.HorizontalAlign;

@UtilityClass
public class IconTableRenderer {

    private static final int ROWS_PER_COLUMN_TARGET = 18;
    private static final int PADDING = 40;
    private static final int TITLE_HEIGHT = 80;
    private static final int HEADER_HEIGHT = 50;
    private static final int ROW_HEIGHT = 46;
    private static final int ICON = 36;
    private static final int NAME_WIDTH = 470;
    private static final int GAP = 30;
    private static final Color BACKGROUND = new Color(10, 12, 24);
    private static final Color PANEL = new Color(24, 28, 48);
    private static final Color STRIPE = new Color(32, 37, 62);
    private static final Color HEADER = new Color(170, 180, 210);
    private static final Color DIM = new Color(140, 140, 150);

    public record Layout(int columns, int rowsPerColumn, int columnWidth, int width, int height) {}

    public static Layout layout(IconTable table) {
        int rows = table.rows().size();
        int columns = Math.max(1, (int) Math.round(Math.sqrt(rows / (double) ROWS_PER_COLUMN_TARGET)));
        int rowsPerColumn = Math.max(1, (rows + columns - 1) / columns);
        int numbers = table.columns().stream().mapToInt(Column::width).sum();
        int columnWidth = 16 + ICON + 14 + NAME_WIDTH + numbers + 16;
        int width = PADDING * 2 + columns * columnWidth + (columns - 1) * GAP;
        int height = PADDING * 2 + TITLE_HEIGHT + HEADER_HEIGHT + rowsPerColumn * ROW_HEIGHT;
        return new Layout(columns, rowsPerColumn, columnWidth, width, height);
    }

    public static BufferedImage draw(IconTable table) {
        Layout layout = layout(table);
        BufferedImage image = new BufferedImage(layout.width(), layout.height(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(BACKGROUND);
            g2.fillRect(0, 0, layout.width(), layout.height());
            g2.setFont(Charts.font(44));
            String title = ChartRenderer.fit(g2, table.title(), layout.width() - 2 * PADDING);
            ChartRenderer.text(g2, title, PADDING, PADDING + TITLE_HEIGHT / 2, Color.WHITE, HorizontalAlign.Left);
            int top = PADDING + TITLE_HEIGHT;
            List<Row> rows = table.rows();
            for (int column = 0; column < layout.columns(); column++) {
                int from = column * layout.rowsPerColumn();
                if (from >= rows.size()) break;
                int to = Math.min(rows.size(), from + layout.rowsPerColumn());
                int left = PADDING + column * (layout.columnWidth() + GAP);
                drawColumn(g2, table.columns(), rows.subList(from, to), left, top, layout);
            }
        } finally {
            g2.dispose();
        }
        return image;
    }

    private static void drawColumn(
            Graphics2D g2, List<Column> columns, List<Row> rows, int left, int top, Layout layout) {
        g2.setColor(PANEL);
        g2.fillRoundRect(left, top, layout.columnWidth(), HEADER_HEIGHT + layout.rowsPerColumn() * ROW_HEIGHT, 24, 24);
        g2.setFont(Charts.font(26));
        int headerY = top + HEADER_HEIGHT / 2;
        ChartRenderer.text(g2, "Faction", nameLeft(left), headerY, HEADER, HorizontalAlign.Left);
        for (int i = 0; i < columns.size(); i++) {
            String header = ChartRenderer.fit(
                    g2, columns.get(i).header(), columns.get(i).width() - 8);
            ChartRenderer.text(g2, header, cellRight(columns, left, i), headerY, HEADER, HorizontalAlign.Right);
        }
        g2.setFont(Charts.font(28));
        for (int i = 0; i < rows.size(); i++) {
            int rowTop = top + HEADER_HEIGHT + i * ROW_HEIGHT;
            if (i % 2 == 0) {
                g2.setColor(STRIPE);
                g2.fillRect(left + 8, rowTop, layout.columnWidth() - 16, ROW_HEIGHT);
            }
            drawRow(g2, columns, rows.get(i), left, rowTop);
        }
    }

    private static void drawRow(Graphics2D g2, List<Column> columns, Row row, int left, int rowTop) {
        int middle = rowTop + ROW_HEIGHT / 2;
        Color base = row.dimmed() ? DIM : Color.WHITE;
        BufferedImage icon = ChartIcons.faction(row.faction(), row.emoji(), ICON);
        if (icon != null) g2.drawImage(icon, left + 16, middle - ICON / 2, ICON, ICON, null);
        String name = ChartRenderer.fit(g2, row.name(), NAME_WIDTH - 10);
        ChartRenderer.text(g2, name, nameLeft(left), middle, base, HorizontalAlign.Left);
        for (int i = 0; i < columns.size() && i < row.cells().size(); i++) {
            Cell cell = row.cells().get(i);
            Color color = cell.color() == null || row.dimmed() ? base : cell.color();
            String text = ChartRenderer.fit(g2, cell.text(), columns.get(i).width() - 8);
            ChartRenderer.text(g2, text, cellRight(columns, left, i), middle, color, HorizontalAlign.Right);
        }
    }

    private static int nameLeft(int left) {
        return left + 16 + ICON + 14;
    }

    private static int cellRight(List<Column> columns, int left, int index) {
        int right = nameLeft(left) + NAME_WIDTH;
        for (int i = 0; i <= index; i++) right += columns.get(i).width();
        return right;
    }
}
