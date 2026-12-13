package ti4.image.chart;

public sealed interface Chart permits BarChart, LineChart, ScatterChart {

    String title();

    String note();
}
