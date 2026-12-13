package ti4.image.chart;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.DoubleStream;

public record BarChart(
        String title, String note, boolean horizontal, boolean stacked, List<Series> series, List<Bar> bars)
        implements Chart {

    public record Bar(String label, String faction, String emoji, List<Double> values, String text, String footnote) {

        public static Bar of(String label, double... values) {
            return new Bar(label, null, null, DoubleStream.of(values).boxed().toList(), null, null);
        }

        public Bar withText(String text) {
            return new Bar(label, faction, emoji, values, text, footnote);
        }

        public Bar withFootnote(String footnote) {
            return new Bar(label, faction, emoji, values, text, footnote);
        }

        public Bar withFaction(String faction, String emoji) {
            return new Bar(label, faction, emoji, values, text, footnote);
        }

        double total() {
            return values.stream().mapToDouble(Double::doubleValue).sum();
        }

        double value(int series) {
            return series < values.size() ? values.get(series) : 0;
        }
    }

    public static BarChart of(String title, Series series, List<Bar> bars) {
        return new BarChart(title, null, false, false, List.of(series), bars);
    }

    public static BarChart stacked(String title, List<Series> series, List<Bar> bars) {
        return new BarChart(title, null, false, true, series, bars);
    }

    public static BarChart grouped(String title, List<Series> series, List<Bar> bars) {
        return new BarChart(title, null, false, false, series, bars);
    }

    public static BarChart histogram(String title, Series series, List<Double> values, double binSize) {
        List<Bar> bars = new ArrayList<>();
        if (!values.isEmpty() && binSize > 0) {
            double min = values.stream().mapToDouble(Double::doubleValue).min().orElse(0);
            double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            int first = (int) Math.floor(min / binSize);
            int last = (int) Math.floor(max / binSize);
            long[] counts = new long[last - first + 1];
            values.forEach(value -> counts[(int) Math.floor(value / binSize) - first]++);
            for (int bin = first; bin <= last; bin++) {
                bars.add(Bar.of(binLabel(bin * binSize, binSize), counts[bin - first]));
            }
        }
        return of(title, series, bars);
    }

    private static String binLabel(double from, double binSize) {
        if (binSize == 1 && from == Math.rint(from)) return String.valueOf((long) from);
        return number(from) + "–" + number(from + binSize);
    }

    private static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    public BarChart withNote(String note) {
        return new BarChart(title, note, horizontal, stacked, series, bars);
    }

    public BarChart asHorizontal() {
        return new BarChart(title, note, true, stacked, series, bars);
    }
}
