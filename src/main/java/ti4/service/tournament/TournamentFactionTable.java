package ti4.service.tournament;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.experimental.UtilityClass;
import ti4.image.chart.ChartColors;
import ti4.image.chart.IconTable;
import ti4.image.chart.IconTable.Cell;
import ti4.image.chart.IconTable.Column;
import ti4.image.chart.IconTableRenderer;

@UtilityClass
public class TournamentFactionTable {

    public record Row(
            String faction,
            String emoji,
            String name,
            int picks,
            double averageVictoryPoints,
            Double averageSliceValue,
            Double averageVersusTable) {}

    static final int FEW_PICKS = 3;
    private static final List<Column> COLUMNS =
            List.of(Column.of("Picks"), Column.of("Avg VP"), Column.of("Slice"), Column.of("vs table"));

    public static BufferedImage draw(List<Row> rows) {
        return IconTableRenderer.draw(table(rows));
    }

    static IconTable table(List<Row> rows) {
        List<IconTable.Row> tableRows = new ArrayList<>();
        for (Row row : rows) {
            List<Cell> cells = List.of(
                    Cell.of("×" + row.picks()),
                    Cell.of(oneDecimal(row.averageVictoryPoints())),
                    row.averageSliceValue() == null ? Cell.empty() : Cell.of(oneDecimal(row.averageSliceValue())),
                    versus(row.averageVersusTable()));
            tableRows.add(new IconTable.Row(row.faction(), row.emoji(), row.name(), row.picks() < FEW_PICKS, cells));
        }
        return IconTable.of("Factions · dimmed: fewer than " + FEW_PICKS + " picks", COLUMNS, tableRows);
    }

    private static Cell versus(Double versus) {
        if (versus == null) return Cell.empty();
        return new Cell(signed(versus), versusColor(versus));
    }

    static Color versusColor(double versus) {
        if (versus >= 0.5) return ChartColors.GREEN;
        if (versus <= -0.5) return ChartColors.RED;
        return null;
    }

    static String signed(double value) {
        String number = oneDecimal(Math.abs(value));
        if ("0.0".equals(number)) return "±0.0";
        return (value > 0 ? "+" : "−") + number;
    }

    static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
