package ti4.image.chart;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;
import org.apache.commons.lang3.StringUtils;
import ti4.image.chart.BarChart.Bar;
import ti4.image.chart.LineChart.Line;
import ti4.image.draw.HorizontalAlign;
import ti4.image.draw.ImageText;
import ti4.image.draw.OutlinedText;
import ti4.image.draw.TextWrap;
import ti4.image.draw.VerticalAlign;

final class ChartRenderer {

    static final Color PANEL_FILL = new Color(10, 12, 24, 205);
    static final Color DIM = new Color(170, 175, 190);
    private static final Color GRID = new Color(255, 255, 255, 40);
    private static final Color AXIS = new Color(255, 255, 255, 120);
    private static final int PADDING = 36;
    private static final int TITLE_SIZE = 40;
    private static final int NOTE_SIZE = 22;
    private static final int NOTE_LINE = 26;
    private static final int MAX_NOTE_LINES = 3;
    private static final int LEGEND_HEIGHT = 40;
    private static final int TICK_LABEL_WIDTH = 60;
    private static final int TICK_SIZE = 20;
    private static final int MAX_ROW_HEIGHT = 52;
    private static final int POINT_RADIUS = 7;

    private ChartRenderer() {}

    static void draw(Graphics2D g2, Chart chart, Rectangle panel) {
        g2.setColor(PANEL_FILL);
        g2.fillRoundRect(panel.x, panel.y, panel.width, panel.height, 40, 40);
        int contentWidth = panel.width - 2 * PADDING;
        int y = panel.y + 20;
        g2.setFont(Charts.font(TITLE_SIZE));
        text(
                g2,
                fit(g2, chart.title(), contentWidth),
                panel.x + panel.width / 2,
                y + 22,
                Color.WHITE,
                HorizontalAlign.Center);
        y += 54;
        if (StringUtils.isNotBlank(chart.note())) {
            g2.setFont(Charts.font(NOTE_SIZE));
            List<String> lines = TextWrap.layoutLines(chart.note(), g2.getFontMetrics(), contentWidth);
            for (String line : lines.subList(0, Math.min(MAX_NOTE_LINES, lines.size()))) {
                text(g2, line, panel.x + PADDING, y + NOTE_LINE / 2, DIM, HorizontalAlign.Left);
                y += NOTE_LINE;
            }
        }
        List<Series> legend = legend(chart);
        if (!legend.isEmpty()) {
            drawLegend(g2, legend, panel.x + PADDING, y + 6);
            y += LEGEND_HEIGHT;
        }
        Rectangle plot = new Rectangle(panel.x + PADDING, y + 12, contentWidth, panel.y + panel.height - 24 - (y + 12));
        if (isEmpty(chart)) {
            g2.setFont(Charts.font(34));
            text(g2, "No data yet", plot.x + plot.width / 2, plot.y + plot.height / 2, DIM, HorizontalAlign.Center);
            return;
        }
        switch (chart) {
            case BarChart bars when bars.horizontal() -> drawHorizontal(g2, bars, plot);
            case BarChart bars -> drawVertical(g2, bars, plot);
            case ScatterChart scatter -> drawScatter(g2, scatter, plot);
            case LineChart lines -> drawLines(g2, lines, plot);
        }
    }

    private static int labelSizeFitting(Graphics2D g2, List<Bar> bars, int preferred, int maxWidth) {
        for (int size = preferred; size > 14; size -= 2) {
            g2.setFont(Charts.font(size));
            boolean fits = bars.stream()
                    .allMatch(bar -> ImageText.stringWidth(g2, StringUtils.defaultString(bar.label())) <= maxWidth);
            if (fits) return size;
        }
        return 14;
    }

    private static int labelWidth(Graphics2D g2, List<Bar> bars, int fontSize, int icon, int maxWidth) {
        g2.setFont(Charts.font(fontSize));
        int widest = bars.stream()
                .mapToInt(bar -> ImageText.stringWidth(g2, StringUtils.defaultString(bar.label())))
                .max()
                .orElse(0);
        return Math.min(maxWidth, widest + (icon > 0 ? icon + 8 : 0) + 12);
    }

    private static boolean isEmpty(Chart chart) {
        return switch (chart) {
            case BarChart bars -> bars.bars().isEmpty();
            case ScatterChart scatter -> scatter.points().isEmpty();
            case LineChart lines ->
                lines.lines().stream().allMatch(line -> line.points().isEmpty());
        };
    }

    private static List<Series> legend(Chart chart) {
        return switch (chart) {
            case BarChart bars -> bars.series().size() > 1 ? bars.series() : List.of();
            case ScatterChart scatter -> List.of();
            case LineChart lines -> {
                List<Series> named = new ArrayList<>();
                for (Line line : lines.lines()) {
                    Series series = line.series();
                    boolean known =
                            named.stream().anyMatch(other -> other.name().equals(series.name()));
                    if (StringUtils.isNotBlank(series.name()) && !known) named.add(series);
                }
                yield named;
            }
        };
    }

    private static void drawLegend(Graphics2D g2, List<Series> legend, int x, int y) {
        g2.setFont(Charts.font(24));
        for (Series series : legend) {
            g2.setColor(series.color());
            g2.fillRoundRect(x, y + 6, 24, 24, 8, 8);
            text(g2, series.name(), x + 32, y + 18, Color.WHITE, HorizontalAlign.Left);
            x += 32 + ImageText.stringWidth(g2, series.name()) + 36;
        }
    }

    private static void drawVertical(Graphics2D g2, BarChart chart, Rectangle plot) {
        List<Bar> bars = chart.bars();
        boolean footnotes = bars.stream().anyMatch(bar -> StringUtils.isNotBlank(bar.footnote()));
        int labelHeight = 36 + (footnotes ? 26 : 0);
        int valueRoom = 34;
        Rectangle area = new Rectangle(
                plot.x + TICK_LABEL_WIDTH,
                plot.y + valueRoom,
                plot.width - TICK_LABEL_WIDTH,
                plot.height - valueRoom - labelHeight);
        Axis axis = Axis.fromZero(lowest(chart), highest(chart));
        drawValueGridVertical(g2, axis, area);
        int slot = Math.max(1, area.width / bars.size());
        int barWidth = Math.max(4, (int) (slot * 0.7));
        int labelSize = labelSizeFitting(g2, bars, clamp(slot / 3, 14, 26), slot - 6);
        for (int i = 0; i < bars.size(); i++) {
            Bar bar = bars.get(i);
            int barX = area.x + i * slot + (slot - barWidth) / 2;
            double top = drawBarVertical(g2, chart, bar, axis, area, barX, barWidth);
            if (slot >= 24) {
                g2.setFont(Charts.font(clamp(slot / 3, 14, 28)));
                int textY = (int) yOf(axis, area, Math.max(0, top)) - 16;
                text(g2, valueText(bar), area.x + i * slot + slot / 2, textY, Color.WHITE, HorizontalAlign.Center);
            }
            g2.setFont(Charts.font(labelSize));
            int labelX = area.x + i * slot + slot / 2;
            int labelY = area.y + area.height + 20;
            text(g2, fit(g2, bar.label(), slot - 4), labelX, labelY, Color.WHITE, HorizontalAlign.Center);
            if (StringUtils.isNotBlank(bar.footnote())) {
                g2.setFont(Charts.font(Math.max(14, labelSize - 6)));
                text(g2, fit(g2, bar.footnote(), slot - 4), labelX, labelY + 26, DIM, HorizontalAlign.Center);
            }
        }
    }

    private static double drawBarVertical(
            Graphics2D g2, BarChart chart, Bar bar, Axis axis, Rectangle area, int barX, int barWidth) {
        List<Series> series = chart.series();
        if (chart.stacked()) {
            double base = 0;
            for (int s = 0; s < series.size(); s++) {
                double value = bar.value(s);
                fillVertical(g2, series.get(s).color(), axis, area, barX, barWidth, base, base + value);
                base += value;
            }
            return base;
        }
        int width = Math.max(2, barWidth / series.size());
        double top = 0;
        for (int s = 0; s < series.size(); s++) {
            double value = bar.value(s);
            fillVertical(g2, series.get(s).color(), axis, area, barX + s * width, width, 0, value);
            top = Math.max(top, value);
        }
        return top;
    }

    private static void fillVertical(
            Graphics2D g2, Color color, Axis axis, Rectangle area, int x, int width, double from, double to) {
        int y1 = (int) yOf(axis, area, from);
        int y2 = (int) yOf(axis, area, to);
        if (y1 == y2) return;
        g2.setColor(color);
        g2.fillRoundRect(x, Math.min(y1, y2), width, Math.abs(y1 - y2), 8, 8);
    }

    private static void drawValueGridVertical(Graphics2D g2, Axis axis, Rectangle area) {
        g2.setFont(Charts.font(TICK_SIZE));
        for (double tick : axis.ticks()) {
            int y = (int) yOf(axis, area, tick);
            g2.setColor(tick == 0 ? AXIS : GRID);
            g2.fillRect(area.x, y, area.width, tick == 0 ? 3 : 1);
            text(g2, axis.label(tick), area.x - 10, y, DIM, HorizontalAlign.Right);
        }
    }

    private static void drawHorizontal(Graphics2D g2, BarChart chart, Rectangle plot) {
        List<Bar> bars = chart.bars();
        int rowHeight = Math.max(10, Math.min(MAX_ROW_HEIGHT, plot.height / bars.size()));
        int fontSize = clamp((int) (rowHeight * 0.55), 14, 26);
        boolean icons = bars.stream().anyMatch(bar -> bar.faction() != null);
        int icon = icons ? Math.min(rowHeight - 6, 34) : 0;
        int labelWidth = labelWidth(g2, bars, fontSize, icon, plot.width * 38 / 100);
        int valueWidth = 150;
        Rectangle area = new Rectangle(
                plot.x + labelWidth + 10, plot.y, plot.width - labelWidth - 10 - valueWidth, bars.size() * rowHeight);
        Axis axis = Axis.fromZero(lowest(chart), highest(chart));
        int zeroX = (int) xOf(axis, area, 0);
        g2.setColor(AXIS);
        g2.fillRect(zeroX, area.y, 2, area.height);
        for (int i = 0; i < bars.size(); i++) {
            Bar bar = bars.get(i);
            int rowTop = area.y + i * rowHeight;
            int middle = rowTop + rowHeight / 2;
            int labelX = plot.x;
            if (icon > 0) {
                BufferedImage image = ChartIcons.faction(bar.faction(), bar.emoji(), icon);
                if (image != null) g2.drawImage(image, labelX, middle - icon / 2, icon, icon, null);
                labelX += icon + 8;
            }
            g2.setFont(Charts.font(fontSize));
            text(
                    g2,
                    fit(g2, bar.label(), plot.x + labelWidth - labelX),
                    labelX,
                    middle,
                    Color.WHITE,
                    HorizontalAlign.Left);
            int barHeight = Math.max(4, (int) (rowHeight * 0.7));
            double end = drawBarHorizontal(g2, chart, bar, axis, area, middle - barHeight / 2, barHeight);
            int textX = (int) xOf(axis, area, Math.max(0, end)) + 10;
            text(g2, valueText(bar), textX, middle, Color.WHITE, HorizontalAlign.Left);
            if (StringUtils.isNotBlank(bar.footnote())) {
                int footX = textX + ImageText.stringWidth(g2, valueText(bar)) + 10;
                g2.setFont(Charts.font(Math.max(14, fontSize - 6)));
                text(g2, bar.footnote(), footX, middle, DIM, HorizontalAlign.Left);
            }
        }
    }

    private static double drawBarHorizontal(
            Graphics2D g2, BarChart chart, Bar bar, Axis axis, Rectangle area, int y, int height) {
        List<Series> series = chart.series();
        if (chart.stacked()) {
            double base = 0;
            for (int s = 0; s < series.size(); s++) {
                double value = bar.value(s);
                fillHorizontal(g2, series.get(s).color(), axis, area, y, height, base, base + value);
                base += value;
            }
            return base;
        }
        int each = Math.max(2, height / series.size());
        double end = 0;
        for (int s = 0; s < series.size(); s++) {
            double value = bar.value(s);
            fillHorizontal(g2, series.get(s).color(), axis, area, y + s * each, each, 0, value);
            end = Math.max(end, value);
        }
        return end;
    }

    private static void fillHorizontal(
            Graphics2D g2, Color color, Axis axis, Rectangle area, int y, int height, double from, double to) {
        int x1 = (int) xOf(axis, area, from);
        int x2 = (int) xOf(axis, area, to);
        if (x1 == x2) return;
        g2.setColor(color);
        g2.fillRoundRect(Math.min(x1, x2), y, Math.abs(x1 - x2), height, 8, 8);
    }

    private static void drawScatter(Graphics2D g2, ScatterChart chart, Rectangle plot) {
        List<XY> points = chart.points();
        Axis xAxis = Axis.covering(min(points, XY::x), max(points, XY::x));
        Axis yAxis = Axis.covering(min(points, XY::y), max(points, XY::y));
        Rectangle area = xyArea(plot);
        drawXYAxes(g2, xAxis, yAxis, area, chart.xLabel(), chart.yLabel());
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
        g2.setColor(chart.series().color());
        for (XY point : points) {
            int x = (int) xOf(xAxis, area, point.x());
            int y = (int) yOf(yAxis, area, point.y());
            g2.fillOval(x - POINT_RADIUS, y - POINT_RADIUS, POINT_RADIUS * 2, POINT_RADIUS * 2);
        }
        g2.setComposite(composite);
        if (chart.trendLine()) drawTrend(g2, points, xAxis, yAxis, area);
    }

    static double[] leastSquares(List<XY> points) {
        double meanX = points.stream().mapToDouble(XY::x).average().orElse(0);
        double meanY = points.stream().mapToDouble(XY::y).average().orElse(0);
        double covariance = 0;
        double variance = 0;
        for (XY point : points) {
            covariance += (point.x() - meanX) * (point.y() - meanY);
            variance += (point.x() - meanX) * (point.x() - meanX);
        }
        if (variance == 0) return null;
        double slope = covariance / variance;
        return new double[] {meanY - slope * meanX, slope};
    }

    private static void drawTrend(Graphics2D g2, List<XY> points, Axis xAxis, Axis yAxis, Rectangle area) {
        double[] fit = leastSquares(points);
        if (fit == null) return;
        Shape clip = g2.getClip();
        Stroke stroke = g2.getStroke();
        g2.setClip(area);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[] {14, 10}, 0));
        double fromY = fit[0] + fit[1] * xAxis.min();
        double toY = fit[0] + fit[1] * xAxis.max();
        g2.drawLine(
                (int) xOf(xAxis, area, xAxis.min()),
                (int) yOf(yAxis, area, fromY),
                (int) xOf(xAxis, area, xAxis.max()),
                (int) yOf(yAxis, area, toY));
        g2.setStroke(stroke);
        g2.setClip(clip);
    }

    private static void drawLines(Graphics2D g2, LineChart chart, Rectangle plot) {
        List<XY> all =
                chart.lines().stream().flatMap(line -> line.points().stream()).toList();
        Axis xAxis = Axis.covering(min(all, XY::x), max(all, XY::x));
        Axis yAxis = Axis.covering(Math.min(0, min(all, XY::y)), max(all, XY::y));
        Rectangle area = xyArea(plot);
        drawXYAxes(g2, xAxis, yAxis, area, chart.xLabel(), chart.yLabel());
        Stroke stroke = g2.getStroke();
        List<Line> ordered = chart.lines().stream()
                .sorted(Comparator.comparing(Line::emphasised))
                .toList();
        for (Line line : ordered) {
            if (line.points().isEmpty()) continue;
            List<XY> points = line.points().stream()
                    .sorted(Comparator.comparingDouble(XY::x))
                    .toList();
            Path2D path = new Path2D.Double();
            for (int i = 0; i < points.size(); i++) {
                double x = xOf(xAxis, area, points.get(i).x());
                double y = yOf(yAxis, area, points.get(i).y());
                if (i == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            Color color = line.series().color();
            g2.setColor(line.emphasised() ? color : translucent(color, 120));
            g2.setStroke(new BasicStroke(line.emphasised() ? 6 : 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);
        }
        g2.setStroke(stroke);
    }

    private static Rectangle xyArea(Rectangle plot) {
        return new Rectangle(
                plot.x + TICK_LABEL_WIDTH, plot.y + 46, plot.width - TICK_LABEL_WIDTH - 16, plot.height - 46 - 64);
    }

    private static void drawXYAxes(
            Graphics2D g2, Axis xAxis, Axis yAxis, Rectangle area, String xLabel, String yLabel) {
        g2.setFont(Charts.font(TICK_SIZE));
        for (double tick : yAxis.ticks()) {
            int y = (int) yOf(yAxis, area, tick);
            g2.setColor(GRID);
            g2.fillRect(area.x, y, area.width, 1);
            text(g2, yAxis.label(tick), area.x - 10, y, DIM, HorizontalAlign.Right);
        }
        for (double tick : xAxis.ticks()) {
            int x = (int) xOf(xAxis, area, tick);
            g2.setColor(GRID);
            g2.fillRect(x, area.y, 1, area.height);
            text(g2, xAxis.label(tick), x, area.y + area.height + 18, DIM, HorizontalAlign.Center);
        }
        g2.setColor(AXIS);
        g2.fillRect(area.x, area.y + area.height, area.width, 2);
        g2.fillRect(area.x, area.y, 2, area.height);
        g2.setFont(Charts.font(22));
        if (StringUtils.isNotBlank(xLabel)) {
            text(g2, xLabel, area.x + area.width / 2, area.y + area.height + 50, Color.WHITE, HorizontalAlign.Center);
        }
        if (StringUtils.isNotBlank(yLabel)) {
            text(g2, yLabel, area.x - TICK_LABEL_WIDTH + 4, area.y - 32, Color.WHITE, HorizontalAlign.Left);
        }
    }

    private static double lowest(BarChart chart) {
        return chart.bars().stream()
                .flatMap(bar -> bar.values().stream())
                .mapToDouble(Double::doubleValue)
                .min()
                .orElse(0);
    }

    private static double highest(BarChart chart) {
        return chart.bars().stream()
                .mapToDouble(bar -> chart.stacked()
                        ? bar.total()
                        : bar.values().stream()
                                .mapToDouble(Double::doubleValue)
                                .max()
                                .orElse(0))
                .max()
                .orElse(0);
    }

    private static double min(List<XY> points, ToDoubleFunction<XY> axis) {
        return points.stream().mapToDouble(axis).min().orElse(0);
    }

    private static double max(List<XY> points, ToDoubleFunction<XY> axis) {
        return points.stream().mapToDouble(axis).max().orElse(0);
    }

    private static double yOf(Axis axis, Rectangle area, double value) {
        return area.y + area.height - axis.fraction(value) * area.height;
    }

    private static double xOf(Axis axis, Rectangle area, double value) {
        return area.x + axis.fraction(value) * area.width;
    }

    static String valueText(Bar bar) {
        if (bar.text() != null) return bar.text();
        return number(bar.total());
    }

    static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    private static Color translucent(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    static String fit(Graphics2D g2, String text, int maxWidth) {
        if (text == null) return "";
        if (ImageText.stringWidth(g2, text) <= maxWidth) return text;
        int room = maxWidth - ImageText.stringWidth(g2, "…");
        return ImageText.trimToWidth(g2, text, Math.max(0, room)).stripTrailing() + "…";
    }

    static void text(Graphics2D g2, String text, int x, int y, Color color, HorizontalAlign align) {
        OutlinedText.draw(g2, text, x, y, color, align, VerticalAlign.Center, null, Color.BLACK);
    }
}
