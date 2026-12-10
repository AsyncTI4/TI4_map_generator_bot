package ti4.service.tournament;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ti4.service.tournament.TournamentGameSnapshot.Seat;
import ti4.service.tournament.TournamentSliceValue.Anomaly;
import ti4.service.tournament.TournamentSliceValue.Slice;
import ti4.service.tournament.TournamentStatsImage.Chart;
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

        String text = TournamentStats.text(tournament(), games, 4, NOW);

        assertThat(text).contains("3 of 4 games loaded").contains("1/3 ended");
        // Highest round first in "Furthest along", lowest first in "Furthest behind".
        assertThat(text.indexOf("**t-03**")).isLessThan(text.indexOf("**t-01**"));
        assertThat(text.substring(text.indexOf("Furthest behind"))).startsWith("Furthest behind:**\n-# **t-02**");
        assertThat(text).contains("of Sol ×2 · 5.0 VP").contains("game leaders average 6.7");
        // Only t-01 has someone on turn for more than a day.
        assertThat(text).contains("On turn for more than 24h:** 1 game(s)").contains("**t-01** · Unknown user a");
        assertThat(text).contains("Slice data unavailable for 2 game(s)").contains("nebula 1 (7.0 VP)");
    }

    @Test
    void chartsCountGamesPerRoundAndPlayersPerVictoryPoint() {
        List<TournamentGameSnapshot> games = List.of(
                game(1, "t-01", 2, "action", false, 0, seat("a", "sol", 3)),
                game(2, "t-02", 2, "status", true, 0, seat("b", "sol", 3)));

        List<Chart> charts = TournamentStats.charts(games);

        assertThat(charts.getFirst().bars()).hasSize(2);
        assertThat(charts.getFirst().bars().get(1).value()).isEqualTo(1);
        assertThat(charts.getFirst().bars().get(1).highlighted()).isEqualTo(1);
        // The VP axis always reaches the goal, so an early tournament still shows the full scale.
        assertThat(charts.get(1).bars()).hasSize(11);
        assertThat(charts.get(1).bars().get(3).value()).isEqualTo(2);
    }

    private static Tournament tournament() {
        Tournament tournament = new Tournament();
        tournament.setSeriesName("Tourney");
        tournament.setRoundLabel("Round 1");
        return tournament;
    }

    private static TournamentGameSnapshot game(
            int group, String name, int round, String phase, boolean ended, long onTurn, Seat... seats) {
        Map<String, Slice> slices =
                group == 1 ? Map.of("a", new Slice(9, 6, 5, 1, 0, 0, EnumSet.of(Anomaly.NEBULA))) : Map.of();
        return new TournamentGameSnapshot(
                group,
                name,
                null,
                ended,
                round,
                phase,
                10,
                ended ? null : seats[0].userId(),
                onTurn,
                round * 24 * HOUR,
                List.of(),
                List.of(seats),
                slices);
    }

    private static Seat seat(String userId, String faction, int victoryPoints) {
        return new Seat(userId, userId, faction, "", victoryPoints, 0, 0, 0, 0, "3/3/2");
    }
}
