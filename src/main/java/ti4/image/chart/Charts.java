package ti4.image.chart;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import ti4.helpers.RenderRandom;
import ti4.image.io.Fonts;
import ti4.image.io.ImageEncoder;
import ti4.image.io.ImageHelper;
import ti4.image.io.ImageResources;

@UtilityClass
public class Charts {

    public static final int MAX_COLUMNS = 2;
    static final int PANEL_WIDTH = 900;
    static final int PANEL_HEIGHT = 620;
    static final int MAX_PANEL_HEIGHT = 1500;
    static final int MAX_PAGE_HEIGHT = 3600;
    static final int MARGIN = 40;
    static final int GAP = 40;
    private static final int HORIZONTAL_ROW = 44;
    private static final int HORIZONTAL_CHROME = 230;
    private static final Color BACKGROUND = new Color(6, 8, 18);

    public static BufferedImage render(List<? extends Chart> charts, int columns) {
        int cols = columnsFor(charts.size(), columns);
        List<Integer> rowHeights = rowHeights(charts, cols);
        int width = 2 * MARGIN + cols * PANEL_WIDTH + (cols - 1) * GAP;
        int height = 2 * MARGIN
                + rowHeights.stream().mapToInt(Integer::intValue).sum()
                + Math.max(0, rowHeights.size() - 1) * GAP;
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            drawBackground(g2, width, height);
            int y = MARGIN;
            for (int row = 0; row < rowHeights.size(); row++) {
                for (int col = 0; col < cols; col++) {
                    int index = row * cols + col;
                    if (index >= charts.size()) break;
                    int x = MARGIN + col * (PANEL_WIDTH + GAP);
                    ChartRenderer.draw(g2, charts.get(index), new Rectangle(x, y, PANEL_WIDTH, rowHeights.get(row)));
                }
                y += rowHeights.get(row) + GAP;
            }
        } finally {
            g2.dispose();
        }
        return canvas;
    }

    public static List<BufferedImage> renderPages(List<? extends Chart> charts, int columns) {
        List<BufferedImage> pages = new ArrayList<>();
        for (List<? extends Chart> page : pages(charts, columns)) pages.add(render(page, columns));
        return pages;
    }

    public static byte[] png(List<? extends Chart> charts, int columns) {
        return ImageEncoder.png(render(charts, columns));
    }

    static List<List<? extends Chart>> pages(List<? extends Chart> charts, int columns) {
        int cols = columnsFor(charts.size(), columns);
        List<List<? extends Chart>> pages = new ArrayList<>();
        int start = 0;
        int height = 2 * MARGIN;
        for (int rowStart = 0; rowStart < charts.size(); rowStart += cols) {
            List<? extends Chart> row = charts.subList(rowStart, Math.min(charts.size(), rowStart + cols));
            int rowHeight = row.stream().mapToInt(Charts::panelHeight).max().orElse(PANEL_HEIGHT);
            boolean overflows = rowStart > start && height + GAP + rowHeight > MAX_PAGE_HEIGHT;
            if (overflows) {
                pages.add(charts.subList(start, rowStart));
                start = rowStart;
                height = 2 * MARGIN;
            }
            height += (rowStart > start ? GAP : 0) + rowHeight;
        }
        if (start < charts.size() || pages.isEmpty()) pages.add(charts.subList(start, charts.size()));
        return pages;
    }

    static int columnsFor(int charts, int requested) {
        return Math.clamp(Math.min(requested, charts), 1, MAX_COLUMNS);
    }

    static int panelHeight(Chart chart) {
        if (chart instanceof BarChart bars && bars.horizontal()) {
            int wanted = HORIZONTAL_CHROME + bars.bars().size() * HORIZONTAL_ROW;
            return Math.clamp(wanted, PANEL_HEIGHT, MAX_PANEL_HEIGHT);
        }
        return PANEL_HEIGHT;
    }

    private static List<Integer> rowHeights(List<? extends Chart> charts, int cols) {
        List<Integer> heights = new ArrayList<>();
        for (int start = 0; start < charts.size(); start += cols) {
            heights.add(charts.subList(start, Math.min(charts.size(), start + cols)).stream()
                    .mapToInt(Charts::panelHeight)
                    .max()
                    .orElse(PANEL_HEIGHT));
        }
        if (heights.isEmpty()) heights.add(PANEL_HEIGHT);
        return heights;
    }

    private static void drawBackground(Graphics2D g2, int width, int height) {
        g2.setColor(BACKGROUND);
        g2.fillRect(0, 0, width, height);
        BufferedImage starfield = ImageHelper.read(ImageResources.extra("starfield.png"));
        if (starfield == null) return;
        int left = offset(starfield.getWidth() - width);
        int top = offset(starfield.getHeight() - height);
        g2.drawImage(starfield, -left, -top, null);
    }

    private static int offset(int room) {
        return room > 0 ? RenderRandom.cosmeticInt(room) : 0;
    }

    public static Font font(int size) {
        Font font = Fonts.ti(size);
        return font == null ? new Font(Font.SANS_SERIF, Font.BOLD, size) : font;
    }
}
