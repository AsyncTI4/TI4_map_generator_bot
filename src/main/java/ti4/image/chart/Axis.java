package ti4.image.chart;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

record Axis(double min, double max, double step) {

    private static final int TARGET_TICKS = 5;

    static Axis covering(double low, double high) {
        if (high <= low) high = low + 1;
        double step = niceStep((high - low) / TARGET_TICKS);
        return new Axis(Math.floor(low / step) * step, Math.ceil(high / step) * step, step);
    }

    static Axis fromZero(double low, double high) {
        return covering(Math.min(0, low), Math.max(0, high));
    }

    static double niceStep(double raw) {
        if (raw <= 0) return 1;
        double magnitude = Math.pow(10, Math.floor(Math.log10(raw)));
        double fraction = raw / magnitude;
        double nice = fraction <= 1 ? 1 : fraction <= 2 ? 2 : fraction <= 5 ? 5 : 10;
        return nice * magnitude;
    }

    List<Double> ticks() {
        List<Double> ticks = new ArrayList<>();
        long count = Math.round((max - min) / step);
        for (long i = 0; i <= count; i++) {
            ticks.add(Math.round((min + i * step) / step) * step);
        }
        return ticks;
    }

    double fraction(double value) {
        return (value - min) / (max - min);
    }

    String label(double value) {
        int decimals = step >= 1 ? 0 : step >= 0.1 ? 1 : 2;
        return String.format(Locale.ROOT, "%." + decimals + "f", value);
    }
}
