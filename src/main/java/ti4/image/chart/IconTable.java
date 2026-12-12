package ti4.image.chart;

import java.awt.Color;
import java.util.List;

public record IconTable(String title, List<Column> columns, List<Row> rows) {

    public record Column(String header, int width) {

        public static Column of(String header) {
            return new Column(header, 130);
        }
    }

    public record Cell(String text, Color color) {

        public static Cell of(String text) {
            return new Cell(text, null);
        }

        public static Cell empty() {
            return new Cell("", null);
        }
    }

    public record Row(String faction, String emoji, String name, boolean dimmed, List<Cell> cells) {}

    public static IconTable of(String title, List<Column> columns, List<Row> rows) {
        return new IconTable(title, columns, rows);
    }
}
