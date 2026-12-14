package ti4.image.chart;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import ti4.image.chart.BarChart.Bar;
import ti4.image.chart.LineChart.Line;
import ti4.testUtils.BaseTi4Test;

class ChartsTest extends BaseTi4Test {

    private static final Series BLUE = new Series("Blue", ChartColors.BLUE);

    @Test
    void axisTicksLandOnRoundNumbers() {
        Axis axis = Axis.fromZero(0, 37);
        assertThat(axis.min()).isZero();
        assertThat(axis.max()).isGreaterThanOrEqualTo(37);
        assertThat(axis.ticks())
                .allSatisfy(tick -> assertThat(tick % axis.step()).isZero());
        assertThat(Axis.niceStep(0.37)).isEqualTo(0.5);
        assertThat(Axis.niceStep(7)).isEqualTo(10);
        // A flat line still gets an axis with some height.
        Axis flat = Axis.covering(3, 3);
        assertThat(flat.max()).isGreaterThan(flat.min());
    }

    @Test
    void histogramCountsEveryValueInItsBin() {
        BarChart chart = BarChart.histogram("Luck", BLUE, List.of(-1.5, -0.2, 0.0, 0.4, 2.0), 1);

        assertThat(chart.bars()).extracting(Bar::label).containsExactly("-2", "-1", "0", "1", "2");
        assertThat(BarChart.histogram("Hours", BLUE, List.of(0.5, 5.0), 2).bars())
                .extracting(Bar::label)
                .containsExactly("0–2", "2–4", "4–6");
        assertThat(chart.bars().stream().mapToDouble(Bar::total).sum()).isEqualTo(5);
        assertThat(chart.bars().get(2).total()).isEqualTo(2);
    }

    @Test
    void pagesHoldTwoColumnsAndSplitBeforeTheyGetTooTall() {
        List<Chart> twelve = Collections.nCopies(12, BarChart.of("Bars", BLUE, List.of(Bar.of("a", 1))));

        List<List<? extends Chart>> pages = Charts.pages(twelve, 3);

        // 620 px panels: five rows of two fit in 3600 px, the sixth row starts a new page.
        assertThat(pages).hasSize(2);
        assertThat(pages.getFirst()).hasSize(10);
        BufferedImage first = Charts.render(pages.getFirst(), 3);
        assertThat(first.getWidth()).isEqualTo(2 * Charts.MARGIN + 2 * Charts.PANEL_WIDTH + Charts.GAP);
        assertThat(first.getHeight()).isLessThanOrEqualTo(Charts.MAX_PAGE_HEIGHT);
    }

    @Test
    void longHorizontalBarChartsGetTallerPanels() {
        List<Bar> many =
                IntStream.range(0, 40).mapToObj(i -> Bar.of("Faction " + i, i)).toList();

        assertThat(Charts.panelHeight(BarChart.of("Many", BLUE, many).asHorizontal()))
                .isEqualTo(Charts.MAX_PANEL_HEIGHT);
        assertThat(Charts.panelHeight(BarChart.of("Many", BLUE, many))).isEqualTo(Charts.PANEL_HEIGHT);
    }

    @Test
    void everyChartTypeDrawsEmptyNegativeAndLongData() {
        String longLabel = "The Federation of Sol and a very long homebrew faction name";
        List<Chart> charts = List.of(
                BarChart.of("Empty", BLUE, List.of()),
                BarChart.of("Single", BLUE, List.of(Bar.of("a", 0))),
                BarChart.grouped(
                                "Negative",
                                List.of(BLUE, new Series("Red", ChartColors.RED)),
                                List.of(Bar.of(longLabel, -3, 2).withFootnote("n 4"), Bar.of("b", 1.5, -0.5)))
                        .withNote(longLabel.repeat(6)),
                BarChart.stacked("Stacked", List.of(BLUE, BLUE), List.of(Bar.of("a", 1, 2)))
                        .asHorizontal(),
                BarChart.of("Icons", BLUE, List.of(Bar.of(longLabel, 2).withFaction("sol", null)))
                        .asHorizontal(),
                ScatterChart.of("Scatter", "x", "y", BLUE, List.of(new XY(-2, 1), new XY(3, -4)))
                        .withTrendLine(),
                ScatterChart.of("One dot", "x", "y", BLUE, List.of(new XY(1, 1)))
                        .withTrendLine(),
                LineChart.of(
                        "Lines",
                        "days",
                        "round",
                        List.of(
                                new Line(BLUE, List.of(new XY(0, 1), new XY(4, 2)), false),
                                new Line(new Series("Average", ChartColors.YELLOW), List.of(), true))),
                LineChart.of("No lines", "x", "y", List.of()));

        assertThat(Charts.renderPages(charts, 2)).isNotEmpty();
        assertThat(Charts.render(List.of(), 2).getWidth()).isPositive();
    }

    @Test
    void trendLineIsALeastSquaresFit() {
        double[] fit = ChartRenderer.leastSquares(List.of(new XY(0, 1), new XY(1, 3), new XY(2, 5)));

        assertThat(fit).containsExactly(1.0, 2.0);
        assertThat(ChartRenderer.leastSquares(List.of(new XY(1, 1), new XY(1, 2))))
                .isNull();
    }
}
