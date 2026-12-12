package ti4.image.chart;

import java.util.List;

public record LineChart(String title, String note, String xLabel, String yLabel, List<Line> lines) implements Chart {

    public record Line(Series series, List<XY> points, boolean emphasised) {}

    public static LineChart of(String title, String xLabel, String yLabel, List<Line> lines) {
        return new LineChart(title, null, xLabel, yLabel, lines);
    }

    public LineChart withNote(String note) {
        return new LineChart(title, note, xLabel, yLabel, lines);
    }
}
