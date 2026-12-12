package ti4.image.chart;

import java.util.List;

public record ScatterChart(
        String title, String note, String xLabel, String yLabel, Series series, List<XY> points, boolean trendLine)
        implements Chart {

    public static ScatterChart of(String title, String xLabel, String yLabel, Series series, List<XY> points) {
        return new ScatterChart(title, null, xLabel, yLabel, series, points, false);
    }

    public ScatterChart withNote(String note) {
        return new ScatterChart(title, note, xLabel, yLabel, series, points, trendLine);
    }

    public ScatterChart withTrendLine() {
        return new ScatterChart(title, note, xLabel, yLabel, series, points, true);
    }
}
