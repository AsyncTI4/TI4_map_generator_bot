package ti4.service.tournament;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.experimental.UtilityClass;
import ti4.image.chart.BarChart;
import ti4.image.chart.BarChart.Bar;
import ti4.image.chart.Chart;
import ti4.image.chart.ChartColors;
import ti4.image.chart.IconTable;
import ti4.image.chart.IconTable.Cell;
import ti4.image.chart.IconTable.Column;
import ti4.image.chart.LineChart;
import ti4.image.chart.LineChart.Line;
import ti4.image.chart.ScatterChart;
import ti4.image.chart.Series;
import ti4.image.chart.XY;
import ti4.service.statistics.milty.SliceFeature;
import ti4.service.statistics.milty.SliceShapes;
import ti4.service.statistics.milty.SliceShapes.Shape;
import ti4.service.statistics.milty.SliceShapes.ValueBand;
import ti4.service.tournament.TournamentFactionPlay.PlayerPlay;
import ti4.service.tournament.TournamentGameSnapshot.Seat;
import ti4.service.tournament.TournamentSliceValue.Anomaly;
import ti4.service.tournament.TournamentStats.PlayerSlice;

@UtilityClass
class TournamentStatCharts {

    static final double CLOSE_TO_TABLE = 1.0;
    private static final double DAY_MILLIS = 24 * 3_600_000.0;
    private static final int TOP = 10;
    private static final int FACTION_BARS = 20;
    private static final double MAX_TURN_HOURS = 24;
    private static final Series PLAYERS = new Series("Players", ChartColors.BLUE);
    private static final Series GAMES = new Series("Games", ChartColors.BLUE);
    private static final Series VP = new Series("Average VP", ChartColors.YELLOW);
    private static final Series HAS = new Series("Has it", ChartColors.GREEN);
    private static final Series HAS_NOT = new Series("Hasn't", ChartColors.GREY);

    static List<Chart> overview(List<TournamentGameSnapshot> games, Map<String, TournamentPlayStats> plays) {
        int maxRound =
                games.stream().mapToInt(TournamentGameSnapshot::round).max().orElse(0);
        List<Bar> rounds = IntStream.rangeClosed(1, Math.max(1, maxRound))
                .mapToObj(round -> Bar.of(
                        "R" + round,
                        games.stream()
                                .filter(game -> game.round() == round && !game.ended())
                                .count(),
                        games.stream()
                                .filter(game -> game.round() == round && game.ended())
                                .count()))
                .toList();
        List<Seat> seats = games.stream().flatMap(game -> game.seats().stream()).toList();
        int maxPoints = seats.stream().mapToInt(Seat::victoryPoints).max().orElse(0);
        int vpGoal =
                games.stream().mapToInt(TournamentGameSnapshot::vpGoal).max().orElse(10);
        List<Bar> victoryPoints = IntStream.rangeClosed(0, Math.max(maxPoints, vpGoal))
                .mapToObj(points -> Bar.of(
                        String.valueOf(points),
                        seats.stream()
                                .filter(seat -> seat.victoryPoints() == points)
                                .count()))
                .toList();
        List<Double> turnHours = seats.stream()
                .filter(seat -> seat.turns() > 0)
                .map(seat -> Math.min(MAX_TURN_HOURS - 0.01, seat.hoursPerTurn()))
                .toList();
        return List.of(
                BarChart.stacked(
                        "Games by round",
                        List.of(new Series("Running", ChartColors.BLUE), new Series("Ended", ChartColors.YELLOW)),
                        rounds),
                BarChart.of("Players by VP", PLAYERS, victoryPoints),
                pace(games, plays),
                BarChart.histogram("Hours per turn", PLAYERS, turnHours, 2)
                        .withNote("How long each player takes per turn on average, in hours. Averages over "
                                + (int) MAX_TURN_HOURS + "h are counted in the last bar."));
    }

    private static LineChart pace(List<TournamentGameSnapshot> games, Map<String, TournamentPlayStats> plays) {
        Series gameSeries = new Series("Games", ChartColors.GREY);
        List<Line> lines = new ArrayList<>();
        Map<Integer, List<Double>> daysByRound = new TreeMap<>();
        for (TournamentGameSnapshot game : games) {
            if (game.createdAtMillis() <= 0) continue;
            TournamentPlayStats play = plays.getOrDefault(game.gameName(), TournamentPlayStats.NONE);
            List<XY> points = new ArrayList<>();
            play.roundStarts().forEach((round, start) -> {
                double days = Math.max(0, start - game.createdAtMillis()) / DAY_MILLIS;
                points.add(new XY(days, round));
                daysByRound.computeIfAbsent(round, r -> new ArrayList<>()).add(days);
            });
            if (!points.isEmpty()) lines.add(new Line(gameSeries, points, false));
        }
        List<XY> average = new ArrayList<>();
        daysByRound.forEach((round, days) -> average.add(
                new XY(days.stream().mapToDouble(Double::doubleValue).average().orElse(0), round)));
        if (!average.isEmpty()) lines.add(new Line(new Series("Average", ChartColors.YELLOW), average, true));
        return LineChart.of("Pace", "Days since the game was created", "Round", lines)
                .withNote("Each grey line is one game: the day each round started.");
    }

    static List<Chart> slices(List<PlayerSlice> players) {
        List<XY> gaps = players.stream()
                .map(player -> new XY(player.versusTable(), player.seat().victoryPoints()))
                .toList();
        Map<Integer, List<PlayerSlice>> byRank = new TreeMap<>();
        players.forEach(player ->
                byRank.computeIfAbsent(player.rank(), rank -> new ArrayList<>()).add(player));
        List<Bar> ranks = new ArrayList<>();
        byRank.forEach((rank, group) -> addAverage(ranks, TournamentStats.ordinal(rank), group));
        List<Bar> bands = new ArrayList<>();
        addAverage(bands, "Weaker", filter(players, player -> player.versusTable() < -CLOSE_TO_TABLE));
        addAverage(
                bands, "About the same", filter(players, player -> Math.abs(player.versusTable()) <= CLOSE_TO_TABLE));
        addAverage(bands, "Stronger", filter(players, player -> player.versusTable() > CLOSE_TO_TABLE));
        List<Bar> skips = new ArrayList<>();
        addAverage(skips, "None", filter(players, player -> player.slice().techSkips() == 0));
        addAverage(skips, "1", filter(players, player -> player.slice().techSkips() == 1));
        addAverage(skips, "2+", filter(players, player -> player.slice().techSkips() >= 2));
        List<Chart> charts = new ArrayList<>(List.of(
                ScatterChart.of("Slice gap vs VP", "Slice gap", "VP", PLAYERS, gaps)
                        .withTrendLine()
                        .withNote("Each dot is a player. Slice gap = their slice value minus the average slice"
                                + " at their table. A rising line means better slices score more."),
                BarChart.of("Average VP by slice rank", VP, ranks)
                        .withNote("1st = the best slice at that table. n = players."),
                BarChart.of("Slice compared with the rest of the table", VP, bands)
                        .withNote("Weaker or stronger = the slice is more than " + oneDecimal(CLOSE_TO_TABLE)
                                + " below or above the table's average slice."),
                BarChart.of("Tech skips in the slice", VP, skips),
                BarChart.of("Anomalies in the slice", VP, anomalyBars(players)),
                BarChart.grouped(
                                "Wormhole or legendary in the slice",
                                List.of(HAS, HAS_NOT),
                                List.of(
                                        hasBar(
                                                "Wormhole",
                                                players,
                                                player -> player.slice().wormholes() > 0),
                                        hasBar(
                                                "Legendary",
                                                players,
                                                player -> player.slice().legendaries() > 0)))
                        .withNote("Average VP of players whose slice has it, and of those whose slice hasn't.")));
        charts.addAll(shapeCharts(players));
        return charts;
    }

    private static List<Chart> shapeCharts(List<PlayerSlice> players) {
        List<PlayerSlice> shaped =
                filter(players, player -> !player.slice().shapes().isEmpty());
        if (shaped.isEmpty()) return List.of();
        List<Series> series = Arrays.stream(Shape.values())
                .map(shape -> new Series(shape.label, shape.color))
                .toList();
        List<Bar> featureBars = new ArrayList<>();
        int fewestWithFeature = Integer.MAX_VALUE;
        for (SliceFeature feature : SliceFeature.values()) {
            Map<Shape, List<PlayerSlice>> byShape = new EnumMap<>(Shape.class);
            for (Shape shape : Shape.values()) {
                byShape.put(
                        shape,
                        filter(
                                shaped,
                                player -> SliceFeature.withAbsenceRows(player.slice()
                                                .shapes()
                                                .get(shape)
                                                .features())
                                        .contains(feature)));
            }
            if (byShape.values().stream().allMatch(List::isEmpty)) continue;
            featureBars.add(shapeBar(feature.label, byShape));
            fewestWithFeature = Math.min(fewestWithFeature, fewestPlayers(byShape));
        }
        Map<Shape, Map<ValueBand, List<PlayerSlice>>> byBand = new EnumMap<>(Shape.class);
        Map<String, List<PlayerSlice>> tables = shaped.stream()
                .collect(Collectors.groupingBy(player -> player.game().gameName()));
        for (Shape shape : Shape.values()) {
            Map<ValueBand, List<PlayerSlice>> bands = new EnumMap<>(ValueBand.class);
            for (List<PlayerSlice> table : tables.values()) {
                List<Double> values = table.stream()
                        .map(player -> player.slice().shapes().get(shape).value())
                        .toList();
                for (PlayerSlice player : table) {
                    double value = player.slice().shapes().get(shape).value();
                    SliceShapes.bands(value, values)
                            .forEach(band -> bands.computeIfAbsent(band, b -> new ArrayList<>())
                                    .add(player));
                }
            }
            byBand.put(shape, bands);
        }
        List<Bar> bandBars = new ArrayList<>();
        int fewestInBand = Integer.MAX_VALUE;
        for (ValueBand band : ValueBand.values()) {
            Map<Shape, List<PlayerSlice>> byShape = new EnumMap<>(Shape.class);
            byBand.forEach((shape, bands) -> byShape.put(shape, bands.getOrDefault(band, List.of())));
            if (byShape.values().stream().allMatch(List::isEmpty)) continue;
            bandBars.add(shapeBar(band.label, byShape));
            fewestInBand = Math.min(fewestInBand, fewestPlayers(byShape));
        }
        return List.of(
                BarChart.grouped("Average VP by feature and slice shape", series, featureBars)
                        .asHorizontal()
                        .withNote("Average VP when the shape has it; smallest group " + fewestWithFeature
                                + ". Numbers: Core 4 · Drafted · 6 tiles. Core 4 = 3 tiles around the home + the one"
                                + " by Mecatol Rex; 6 tiles = core 4 + both 5th tiles at half value."),
                BarChart.grouped("Average VP by slice value and shape", series, bandBars)
                        .asHorizontal()
                        .withNote("Each shape's value against the same shape at that table; smallest group "
                                + fewestInBand + ". Numbers: Core 4 · Drafted · 6 tiles."));
    }

    private static Bar shapeBar(String label, Map<Shape, List<PlayerSlice>> byShape) {
        double[] averages = Arrays.stream(Shape.values())
                .mapToDouble(shape -> averageVictoryPoints(byShape.getOrDefault(shape, List.of())))
                .toArray();
        String text = Arrays.stream(averages)
                .mapToObj(TournamentStatCharts::oneDecimal)
                .collect(Collectors.joining(" · "));
        return Bar.of(label, averages).withText(text);
    }

    private static int fewestPlayers(Map<Shape, List<PlayerSlice>> byShape) {
        return byShape.values().stream().mapToInt(List::size).min().orElse(0);
    }

    private static List<Bar> anomalyBars(List<PlayerSlice> players) {
        Map<Anomaly, List<PlayerSlice>> byAnomaly = new EnumMap<>(Anomaly.class);
        for (PlayerSlice player : players) {
            for (Anomaly anomaly : player.slice().anomalies()) {
                byAnomaly.computeIfAbsent(anomaly, a -> new ArrayList<>()).add(player);
            }
        }
        List<Bar> bars = new ArrayList<>();
        addAverage(
                bars,
                "None",
                filter(players, player -> player.slice().anomalies().isEmpty()));
        byAnomaly.forEach((anomaly, group) -> addAverage(bars, anomaly.label, group));
        return bars;
    }

    private static Bar hasBar(String label, List<PlayerSlice> players, Predicate<PlayerSlice> has) {
        List<PlayerSlice> with = filter(players, has);
        List<PlayerSlice> without = filter(players, has.negate());
        return Bar.of(label, averageVictoryPoints(with), averageVictoryPoints(without))
                .withText(oneDecimal(averageVictoryPoints(with)) + " / " + oneDecimal(averageVictoryPoints(without)))
                .withFootnote("n " + with.size() + " / " + without.size());
    }

    private static void addAverage(List<Bar> bars, String label, List<PlayerSlice> players) {
        if (players.isEmpty()) return;
        double average = averageVictoryPoints(players);
        bars.add(Bar.of(label, average).withText(oneDecimal(average)).withFootnote("n " + players.size()));
    }

    private static double averageVictoryPoints(List<PlayerSlice> players) {
        return players.stream()
                .mapToInt(player -> player.seat().victoryPoints())
                .average()
                .orElse(0);
    }

    private static <T> List<T> filter(List<T> values, Predicate<T> keep) {
        return values.stream().filter(keep).toList();
    }

    static List<Chart> factions(List<TournamentFactionPlay> factions) {
        List<TournamentFactionPlay> often =
                factions.stream().filter(TournamentFactionPlay::enoughPicks).toList();
        String note = "Factions with " + TournamentFactionTable.FEW_PICKS + "+ picks, per round played.";
        return List.of(
                factionChart("VP per round", often, TournamentFactionPlay::victoryPointsPerRound, note),
                factionChart(
                        "Combats per round",
                        often.stream()
                                .filter(row -> row.combatsPerRound() != null)
                                .toList(),
                        TournamentFactionPlay::combatsPerRound,
                        note + " Space and ground combats, attacking or defending."),
                factionChart(
                        "Spent per round",
                        often,
                        TournamentFactionPlay::spentPerRound,
                        note + " Units produced and command tokens gained, as the bot tracks it."),
                factionChart(
                        "Techs per round",
                        often.stream()
                                .filter(row -> row.techsPerRound() != null)
                                .toList(),
                        TournamentFactionPlay::techsPerRound,
                        note));
    }

    private static BarChart factionChart(
            String title,
            List<TournamentFactionPlay> factions,
            ToDoubleFunction<TournamentFactionPlay> value,
            String note) {
        List<Bar> bars = factions.stream()
                .sorted(Comparator.comparingDouble(value).reversed())
                .limit(FACTION_BARS)
                .map(row -> Bar.of(row.name(), value.applyAsDouble(row))
                        .withText(oneDecimal(value.applyAsDouble(row)))
                        .withFootnote("×" + row.picks())
                        .withFaction(row.faction(), row.emoji()))
                .toList();
        return BarChart.of(title, VP, bars).asHorizontal().withNote(note);
    }

    static List<Chart> games(
            List<TournamentGameSnapshot> games, Map<String, TournamentPlayStats> plays, List<PlayerPlay> players) {
        List<TournamentGameSnapshot> withEvents = games.stream()
                .filter(game -> plays.getOrDefault(game.gameName(), TournamentPlayStats.NONE)
                        .hasEvents())
                .toList();
        List<Double> luck = players.stream()
                .filter(player -> player.seat().expectedHitsTimes10() > 0)
                .map(player -> (double) Math.round(player.seat().luck()))
                .toList();
        List<XY> race = games.stream()
                .map(game -> new XY(game.round(), game.leaderVictoryPoints()))
                .toList();
        return List.of(
                topGames(
                        "Most combats per round",
                        withEvents,
                        game -> plays.get(game.gameName()).combats() / (double) game.roundsPlayed(),
                        "Combats in the game divided by the rounds played."),
                topGames(
                        "Slowest games",
                        games.stream().filter(game -> !game.ended()).toList(),
                        game -> game.ageMillis() / DAY_MILLIS / game.roundsPlayed(),
                        "Days per round since the game was created."),
                BarChart.histogram("Dice luck", PLAYERS, luck, 1)
                        .withNote("Hits rolled minus hits expected, per player, over all their rolls, rounded."
                                + " Below 0 = unlucky."),
                ScatterChart.of("Leader VP by round", "Round", "VP of the leader", GAMES, race)
                        .withNote("Each dot is a game. Higher than the others at the same round = a fast race."));
    }

    private static BarChart topGames(
            String title,
            List<TournamentGameSnapshot> games,
            ToDoubleFunction<TournamentGameSnapshot> value,
            String note) {
        List<Bar> bars = games.stream()
                .sorted(Comparator.comparingDouble(value).reversed())
                .limit(TOP)
                .map(game -> Bar.of(game.gameName(), value.applyAsDouble(game))
                        .withText(oneDecimal(value.applyAsDouble(game)))
                        .withFootnote("R" + game.round()))
                .toList();
        return BarChart.of(title, GAMES, bars).asHorizontal().withNote(note);
    }

    static IconTable playStyle(List<TournamentFactionPlay> factions) {
        List<Column> columns = List.of(
                Column.of("Picks"),
                Column.of("VP/R"),
                Column.of("Fights/R"),
                Column.of("Hits"),
                Column.of("Taken"),
                Column.of("Spent/R"),
                Column.of("Techs/R"),
                Column.of("Trades"));
        List<IconTable.Row> rows = factions.stream()
                .map(row -> new IconTable.Row(
                        row.faction(),
                        row.emoji(),
                        row.name(),
                        !row.enoughPicks(),
                        List.of(
                                Cell.of("×" + row.picks()),
                                Cell.of(oneDecimal(row.victoryPointsPerRound())),
                                optional(row.combatsPerRound()),
                                luck(row.hitsVersusExpected()),
                                optional(row.planetsTakenPerGame()),
                                Cell.of(oneDecimal(row.spentPerRound())),
                                optional(row.techsPerRound()),
                                optional(row.tradesPerGame()))))
                .toList();
        return IconTable.of("Play style · per round (/R) or per game · Hits = hits rolled vs expected", columns, rows);
    }

    private static Cell luck(double ratio) {
        String text = Math.round(ratio * 100) + "%";
        if (ratio >= 1.1) return new Cell(text, ChartColors.GREEN);
        if (ratio <= 0.9) return new Cell(text, ChartColors.RED);
        return Cell.of(text);
    }

    private static Cell optional(Double value) {
        return value == null ? Cell.of("–") : Cell.of(oneDecimal(value));
    }

    static <T> String topThree(
            List<T> rows, ToDoubleFunction<T> value, Function<T, String> label, Predicate<T> include) {
        return rows.stream()
                .filter(include)
                .sorted(Comparator.comparingDouble(value).reversed())
                .limit(3)
                .map(row -> label.apply(row) + " " + oneDecimal(value.applyAsDouble(row)))
                .reduce((a, b) -> a + " · " + b)
                .orElse(null);
    }

    static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
