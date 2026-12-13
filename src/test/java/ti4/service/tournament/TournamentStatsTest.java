package ti4.service.tournament;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.Test;
import ti4.image.chart.BarChart;
import ti4.image.chart.Chart;
import ti4.image.chart.IconTableRenderer;
import ti4.service.tournament.TournamentFactionTable.Row;
import ti4.service.tournament.TournamentGameSnapshot.Seat;
import ti4.service.tournament.TournamentSliceValue.Anomaly;
import ti4.service.tournament.TournamentSliceValue.Slice;
import ti4.spring.service.tournament.Tournament;
import ti4.testUtils.BaseTi4Test;

class TournamentStatsTest extends BaseTi4Test {

    private static final long HOUR = 3600_000L;
    private static final long NOW = 1_800_000_000_000L;

    @Test
    void roundsVictoryPointsFactionsAndStallsAreSummarised() {
        List<TournamentGameSnapshot> games = List.of(
                game(1, "t-01", 5, "action", false, 30 * HOUR, seat("a", "sol", 7), seat("b", "hacan", 5)),
                game(2, "t-02", 2, "strategy", false, 2 * HOUR, seat("c", "sol", 3), seat("d", "jolnar", 1)),
                game(3, "t-03", 7, "status", true, 0, seat("e", "hacan", 10), seat("f", "jolnar", 8)));

        String text = text(games);

        assertThat(text).contains("3 of 4 games loaded").contains("1/3 ended");
        // Highest round first in "Furthest along", lowest first in "Furthest behind".
        assertThat(text.indexOf("**t-03**")).isLessThan(text.indexOf("**t-01**"));
        assertThat(text.substring(text.indexOf("Furthest behind"))).startsWith("Furthest behind:**\n-# **t-02**");
        assertThat(text).contains("3 different factions in 6 seats").contains("game leaders average 6.7");
        // Only t-01 has someone on turn for more than a day.
        assertThat(text).contains("On turn for more than 24h:** 1 game(s)").contains("**t-01** · Unknown user a");
        assertThat(text).contains("Slice data unavailable for 2 game(s)");
        // Without a game log the play section says so instead of showing zero combats.
        assertThat(text).contains("No game log for 3 of 3 games");
    }

    @Test
    void slicesAreJudgedAgainstTheirOwnTable() {
        // Same values at both tables, so the absolute value says nothing; the rank and the gap to the table do.
        List<TournamentGameSnapshot> games = List.of(
                sliced(
                        "t-01",
                        false,
                        List.of(),
                        seat("a", "sol", 4),
                        12,
                        seat("b", "hacan", 2),
                        10,
                        seat("c", "l1z1x", 1),
                        8),
                sliced(
                        "t-02",
                        true,
                        List.of("f"),
                        seat("d", "sol", 6),
                        12,
                        seat("e", "hacan", 7),
                        10,
                        seat("f", "l1z1x", 10),
                        8));

        String text = text(games);

        // One best slice among three players: by chance it holds the single lead a third of the time.
        assertThat(text)
                .contains("**Best slice at the table** leads or shares the lead in 1 of 1 running games"
                        + " (by chance about 0.3) and won 0 of 1 ended games (by chance about 0.3).")
                .contains("1st 5.0 · 2nd 4.5 · 3rd 5.5 · everyone 5.0.")
                .doesNotContain("still noise");

        List<Row> rows = TournamentStats.factionRows(games, TournamentStats.playerSlices(games));
        Row sol = rows.stream()
                .filter(row -> "sol".equals(row.faction()))
                .findFirst()
                .orElseThrow();
        assertThat(sol.picks()).isEqualTo(2);
        assertThat(sol.averageVictoryPoints()).isEqualTo(5.0);
        assertThat(sol.averageSliceValue()).isEqualTo(12.0);
        assertThat(sol.averageVersusTable()).isEqualTo(2.0);
    }

    @Test
    void sectionsAreSpreadOverContainersThatFitOneMessage() {
        String big = "x".repeat(Message.MAX_CONTENT_LENGTH_COMPONENT_V2 / 3);

        var pages = TournamentStats.pages(Collections.nCopies(5, big));

        // Two thirds of the limit fit on a page; the third section starts the next one.
        assertThat(pages).hasSize(3);
        assertThat(pages)
                .allSatisfy(page -> assertThat(page.stream()
                                .filter(TextDisplay.class::isInstance)
                                .mapToInt(component ->
                                        ((TextDisplay) component).getContent().length())
                                .sum())
                        .isLessThanOrEqualTo(Message.MAX_CONTENT_LENGTH_COMPONENT_V2));
    }

    @Test
    void chanceBaselineIsTheOddsThatTheBestSliceHoldsTheTopSpot() {
        assertThat(TournamentStats.chanceOfOverlap(6, 1, 1)).isCloseTo(1 / 6.0, within(1e-9));
        // Two players tie for the best slice: twice the chance.
        assertThat(TournamentStats.chanceOfOverlap(6, 2, 1)).isCloseTo(2 / 6.0, within(1e-9));
        // Two players share the lead: 1 - 5/6 * 4/5.
        assertThat(TournamentStats.chanceOfOverlap(6, 1, 2)).isCloseTo(1 / 3.0, within(1e-9));
        assertThat(TournamentStats.chanceOfOverlap(3, 3, 1)).isEqualTo(1);
    }

    @Test
    void overviewCountsGamesPerRoundAndPlayersPerVictoryPoint() {
        List<TournamentGameSnapshot> games = List.of(
                game(1, "t-01", 2, "action", false, 0, seat("a", "sol", 3)),
                game(2, "t-02", 2, "status", true, 0, seat("b", "sol", 3)));

        List<Chart> charts = TournamentStatCharts.overview(games, Map.of());

        BarChart rounds = (BarChart) charts.getFirst();
        assertThat(rounds.bars()).hasSize(2);
        assertThat(rounds.bars().get(1).values()).containsExactly(1.0, 1.0);
        // The VP axis always reaches the goal, so an early tournament still shows the full scale.
        BarChart points = (BarChart) charts.get(1);
        assertThat(points.bars()).hasSize(11);
        assertThat(points.bars().get(3).values()).containsExactly(2.0);
    }

    @Test
    void theFactionTableGrowsColumnsInsteadOfOneEndlessColumn() {
        assertThat(IconTableRenderer.layout(TournamentFactionTable.table(rows(20)))
                        .columns())
                .isEqualTo(1);
        // 64 games of homebrew can bring 150 factions: three columns of 50 rows.
        IconTableRenderer.Layout many = IconTableRenderer.layout(TournamentFactionTable.table(rows(150)));
        assertThat(many.columns()).isEqualTo(3);
        assertThat(many.rowsPerColumn()).isEqualTo(50);
        assertThat(TournamentFactionTable.signed(-0.04)).isEqualTo("±0.0");
        assertThat(TournamentFactionTable.signed(1.25)).isEqualTo("+1.3");
    }

    private static List<Row> rows(int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> new Row("f" + i, "", "Faction " + i, 1, 0, null, null))
                .toList();
    }

    private static String text(List<TournamentGameSnapshot> games) {
        return String.join("\n\n", TournamentStats.sections(tournament(), games, 4, NOW));
    }

    private static Tournament tournament() {
        Tournament tournament = new Tournament();
        tournament.setSeriesName("Tourney");
        tournament.setRoundLabel("Round 1");
        return tournament;
    }

    private static TournamentGameSnapshot game(
            int group, String name, int round, String phase, boolean ended, long onTurn, Seat... seats) {
        Map<String, Slice> slices = group == 1 ? Map.of("a", slice(9, EnumSet.of(Anomaly.NEBULA))) : Map.of();
        return snapshot(group, name, round, phase, ended, onTurn, List.of(), List.of(seats), slices);
    }

    private static TournamentGameSnapshot sliced(
            String name,
            boolean ended,
            List<String> winners,
            Seat first,
            double firstValue,
            Seat second,
            double secondValue,
            Seat third,
            double thirdValue) {
        Map<String, Slice> slices = Map.of(
                first.userId(), slice(firstValue, EnumSet.noneOf(Anomaly.class)),
                second.userId(), slice(secondValue, EnumSet.noneOf(Anomaly.class)),
                third.userId(), slice(thirdValue, EnumSet.noneOf(Anomaly.class)));
        return snapshot(1, name, 3, "action", ended, 0, winners, List.of(first, second, third), slices);
    }

    private static TournamentGameSnapshot snapshot(
            int group,
            String name,
            int round,
            String phase,
            boolean ended,
            long onTurn,
            List<String> winners,
            List<Seat> seats,
            Map<String, Slice> slices) {
        return new TournamentGameSnapshot(
                group,
                name,
                null,
                ended,
                round,
                phase,
                10,
                ended ? null : seats.getFirst().userId(),
                onTurn,
                round * 24 * HOUR,
                NOW - round * 24 * HOUR,
                0,
                winners,
                seats,
                slices);
    }

    private static Slice slice(double value, EnumSet<Anomaly> anomalies) {
        return new Slice(value, 6, 5, 1, 0, 0, anomalies);
    }

    private static Seat seat(String userId, String faction, int victoryPoints) {
        return new Seat(userId, userId, faction, "", victoryPoints, 0, 0, 0, 0, "3/3/2", 0, 0, 0, 0, 0);
    }
}
