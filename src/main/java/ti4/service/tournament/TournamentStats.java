package ti4.service.tournament;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import org.apache.commons.lang3.function.Consumers;
import ti4.image.io.ImageEncoder;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.tournament.TournamentGameSnapshot.Seat;
import ti4.service.tournament.TournamentSliceValue.Anomaly;
import ti4.service.tournament.TournamentSliceValue.Slice;
import ti4.service.tournament.TournamentStatsImage.Bar;
import ti4.service.tournament.TournamentStatsImage.Chart;
import ti4.spring.service.tournament.Tournament;
import ti4.spring.service.tournament.TournamentEntry;
import ti4.spring.service.tournament.TournamentService;

@UtilityClass
public class TournamentStats {

    private static final long CACHE_MILLIS = 5 * 60_000;
    private static final long DAY_MILLIS = 24 * 3600_000L;
    private static final int LIST_SIZE = 5;
    private static final int MESSAGE_LIMIT = 2000;
    private static final TournamentJobGuard<Long> RUNNING = new TournamentJobGuard<>();
    private static final Map<Long, Report> CACHE = new ConcurrentHashMap<>();
    private static final Comparator<TournamentGameSnapshot> BY_ROUND = Comparator.comparingInt(
                    TournamentGameSnapshot::round)
            .thenComparingInt(TournamentGameSnapshot::phaseRank)
            .thenComparing(Comparator.comparingLong(TournamentGameSnapshot::onTurnMillis)
                    .reversed());

    public record Report(long createdAt, String text, byte[] chart) {}

    private record PlayerSlice(Seat seat, Slice slice) {}

    public static void send(Tournament tournament, ButtonInteractionEvent event) {
        long id = tournament.getId();
        Report cached = CACHE.get(id);
        if (cached != null && System.currentTimeMillis() - cached.createdAt() < CACHE_MILLIS) {
            deliver(tournament, event, cached);
            return;
        }
        boolean started = RUNNING.submit(id, "Tournament stats " + id, 120, () -> {
            Report report = gather(tournament);
            CACHE.put(id, report);
            deliver(tournament, event, report);
        });
        TournamentDiscord.ephemeral(
                event,
                started
                        ? "Gathering the stats of every game. This can take a moment."
                        : "The stats are already being gathered. They show up here when done.");
    }

    private static Report gather(Tournament tournament) {
        List<TournamentEntry> entries = TournamentService.getBean().entries(tournament.getId());
        Map<Integer, String> games = new TreeMap<>();
        TournamentService.groups(entries).forEach((group, members) -> {
            String gameName = members.getFirst().getGameName();
            if (gameName != null) games.put(group, gameName);
        });
        List<TournamentGameSnapshot> snapshots = TournamentGameSnapshot.load(games, true);
        long now = System.currentTimeMillis();
        String text = text(tournament, snapshots, games.size(), now);
        BufferedImage chart = TournamentStatsImage.draw(charts(snapshots));
        return new Report(now, text, ImageEncoder.png(chart));
    }

    private static void deliver(Tournament tournament, ButtonInteractionEvent event, Report report) {
        FileUpload chart = FileUpload.fromData(report.chart(), "tournament_stats.png");
        List<String> parts = MessageHelper.splitLargeText(report.text(), MESSAGE_LIMIT);
        if (tournament.isFogMode()) {
            for (int i = 0; i < parts.size(); i++) {
                TournamentDiscord.ephemeral(event, parts.get(i), i == 0 ? List.of(chart) : List.of());
            }
            return;
        }
        MessageChannel channel = event.getMessageChannel();
        for (int i = 0; i < parts.size(); i++) {
            var message = channel.sendMessage(parts.get(i));
            if (i == 0) message = message.addFiles(chart);
            message.queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    static String text(Tournament tournament, List<TournamentGameSnapshot> games, int expectedGames, long now) {
        List<String> sections = new ArrayList<>();
        sections.add("## Tournament stats · " + tournament.displayName() + "\n-# As of <t:" + now / 1000 + ":t> · "
                + games.size() + " of " + expectedGames + " games loaded.");
        if (games.isEmpty()) return sections.getFirst();
        sections.add(progress(games));
        sections.add(gameList("Furthest along", BY_ROUND.reversed(), games));
        sections.add(gameList("Furthest behind", BY_ROUND, games));
        sections.add(victoryPoints(games));
        sections.add(factions(games));
        sections.add(pace(games));
        sections.add(slices(games));
        return String.join("\n\n", sections);
    }

    private static String progress(List<TournamentGameSnapshot> games) {
        long ended = games.stream().filter(TournamentGameSnapshot::ended).count();
        Map<String, Long> phases = new TreeMap<>();
        games.stream().filter(game -> !game.ended()).forEach(game -> phases.merge(game.phaseLabel(), 1L, Long::sum));
        double averageRound =
                games.stream().mapToInt(TournamentGameSnapshot::round).average().orElse(0);
        List<String> phaseCounts = new ArrayList<>();
        phases.forEach((phase, count) -> phaseCounts.add(phase + " " + count));
        return "**Progress:** " + ended + "/" + games.size() + " ended · average round " + oneDecimal(averageRound)
                + (phaseCounts.isEmpty() ? "" : "\n-# Running: " + String.join(" · ", phaseCounts));
    }

    private static String gameList(
            String title, Comparator<TournamentGameSnapshot> order, List<TournamentGameSnapshot> games) {
        List<String> lines = new ArrayList<>();
        lines.add("**" + title + ":**");
        games.stream()
                .sorted(order)
                .limit(LIST_SIZE)
                .forEach(game -> lines.add("-# " + game.link() + " · R" + game.round() + " " + game.phaseLabel()
                        + " · leader " + game.leaderVictoryPoints() + "/" + game.vpGoal() + " VP"
                        + (game.ended() ? " · 🏁" : "")));
        return String.join("\n", lines);
    }

    private static String victoryPoints(List<TournamentGameSnapshot> games) {
        List<Seat> seats = games.stream().flatMap(game -> game.seats().stream()).toList();
        double average = seats.stream().mapToInt(Seat::victoryPoints).average().orElse(0);
        double leaders = games.stream()
                .mapToInt(TournamentGameSnapshot::leaderVictoryPoints)
                .average()
                .orElse(0);
        TournamentGameSnapshot closest = games.stream()
                .filter(game -> !game.ended())
                .max(Comparator.comparingDouble(
                        game -> game.leaderVictoryPoints() / (double) Math.max(1, game.vpGoal())))
                .orElse(null);
        return "**VP:** players average " + oneDecimal(average) + " · game leaders average " + oneDecimal(leaders)
                + (closest == null
                        ? ""
                        : "\n-# Closest to the goal: " + closest.link() + " · " + closest.leaderVictoryPoints() + "/"
                                + closest.vpGoal() + " VP");
    }

    private static String factions(List<TournamentGameSnapshot> games) {
        Map<String, List<Integer>> victoryPointsByFaction = new TreeMap<>();
        Map<String, List<Integer>> sliceValuesByFaction = new TreeMap<>();
        Map<String, String> emojis = new TreeMap<>();
        for (TournamentGameSnapshot game : games) {
            for (Seat seat : game.seats()) {
                if (seat.faction() == null) continue;
                victoryPointsByFaction
                        .computeIfAbsent(seat.faction(), faction -> new ArrayList<>())
                        .add(seat.victoryPoints());
                emojis.put(seat.faction(), seat.factionEmoji());
                Slice slice = game.slices().get(seat.userId());
                if (slice != null) {
                    sliceValuesByFaction
                            .computeIfAbsent(seat.faction(), faction -> new ArrayList<>())
                            .add(slice.optimalValue());
                }
            }
        }
        if (victoryPointsByFaction.isEmpty()) return "**Factions:** none picked yet.";
        List<String> lines = new ArrayList<>();
        lines.add("**Factions picked** (times · average VP · average slice value):");
        victoryPointsByFaction.entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<String, List<Integer>> faction) ->
                                faction.getValue().size())
                        .reversed()
                        .thenComparing(Map.Entry::getKey))
                .forEach(faction -> {
                    List<Integer> sliceValues = sliceValuesByFaction.getOrDefault(faction.getKey(), List.of());
                    lines.add("-# " + emojis.get(faction.getKey()) + " " + factionName(faction.getKey()) + " ×"
                            + faction.getValue().size() + " · " + oneDecimal(average(faction.getValue())) + " VP"
                            + (sliceValues.isEmpty() ? "" : " · slice " + oneDecimal(average(sliceValues))));
                });
        return String.join("\n", lines);
    }

    private static String factionName(String faction) {
        FactionModel model = Mapper.getFaction(faction);
        return model == null ? faction : model.getFactionName();
    }

    private static String pace(List<TournamentGameSnapshot> games) {
        List<TournamentGameSnapshot> running =
                games.stream().filter(game -> !game.ended()).toList();
        if (running.isEmpty()) return "**Pace:** every game has ended.";
        double daysPerRound = running.stream()
                .mapToDouble(TournamentStats::daysPerRound)
                .average()
                .orElse(0);
        List<String> lines = new ArrayList<>();
        lines.add("**Pace:** " + oneDecimal(daysPerRound) + " days per round on average.");
        running.stream()
                .sorted(Comparator.comparingDouble(TournamentStats::daysPerRound)
                        .reversed())
                .limit(3)
                .forEach(game -> lines.add(
                        "-# Slow: " + game.link() + " · " + oneDecimal(daysPerRound(game)) + " days per round"));
        List<TournamentGameSnapshot> stalled = running.stream()
                .filter(game -> game.activeUserId() != null && game.onTurnMillis() > DAY_MILLIS)
                .sorted(Comparator.comparingLong(TournamentGameSnapshot::onTurnMillis)
                        .reversed())
                .toList();
        lines.add("**On turn for more than 24h:** " + (stalled.isEmpty() ? "nobody." : stalled.size() + " game(s)"));
        stalled.stream()
                .limit(10)
                .forEach(game -> lines.add("-# " + game.link() + " · " + TournamentDiscord.userName(game.activeUserId())
                        + " for " + TournamentGameSnapshot.duration(game.onTurnMillis())));
        return String.join("\n", lines);
    }

    private static double daysPerRound(TournamentGameSnapshot game) {
        return game.ageMillis() / (double) DAY_MILLIS / Math.max(1, game.round());
    }

    private static String slices(List<TournamentGameSnapshot> games) {
        List<PlayerSlice> players = new ArrayList<>();
        long withoutData = 0;
        for (TournamentGameSnapshot game : games) {
            if (game.slices().isEmpty()) withoutData++;
            for (Seat seat : game.seats()) {
                Slice slice = game.slices().get(seat.userId());
                if (slice != null) players.add(new PlayerSlice(seat, slice));
            }
        }
        String missing = withoutData == 0 ? "" : "\n-# Slice data unavailable for " + withoutData + " game(s).";
        if (players.isEmpty()) return "**Slices:** no slice data." + missing;
        List<String> lines = new ArrayList<>();
        lines.add("**Slices** (" + players.size() + " players; value = optimal res + inf + flex):");
        lines.add("-# Value vs VP: " + bands(players));
        lines.add("-# Tech skips vs VP: " + skipBands(players));
        Map<Anomaly, List<Integer>> anomalies = new EnumMap<>(Anomaly.class);
        for (PlayerSlice player : players) {
            for (Anomaly anomaly : player.slice().anomalies()) {
                anomalies
                        .computeIfAbsent(anomaly, a -> new ArrayList<>())
                        .add(player.seat().victoryPoints());
            }
        }
        if (!anomalies.isEmpty()) {
            List<String> parts = new ArrayList<>();
            anomalies.forEach((anomaly, points) ->
                    parts.add(anomaly.label + " " + points.size() + " (" + oneDecimal(average(points)) + " VP)"));
            lines.add("-# Anomalies in slices: " + String.join(" · ", parts));
        }
        long wormholes = players.stream()
                .filter(player -> player.slice().wormholes() > 0)
                .count();
        long legendaries = players.stream()
                .filter(player -> player.slice().legendaries() > 0)
                .count();
        lines.add("-# Slices with a wormhole: " + wormholes + " · with a legendary planet: " + legendaries);
        return String.join("\n", lines) + missing;
    }

    private static String bands(List<PlayerSlice> players) {
        List<PlayerSlice> sorted = players.stream()
                .sorted(Comparator.comparingInt(player -> player.slice().optimalValue()))
                .toList();
        int third = Math.max(1, sorted.size() / 3);
        List<List<PlayerSlice>> bands = List.of(
                sorted.subList(0, Math.min(third, sorted.size())),
                sorted.subList(Math.min(third, sorted.size()), Math.min(2 * third, sorted.size())),
                sorted.subList(Math.min(2 * third, sorted.size()), sorted.size()));
        List<String> parts = new ArrayList<>();
        List<String> names = List.of("low", "middle", "high");
        for (int i = 0; i < bands.size(); i++) {
            List<PlayerSlice> band = bands.get(i);
            if (band.isEmpty()) continue;
            parts.add(names.get(i) + " " + band.getFirst().slice().optimalValue() + "–"
                    + band.getLast().slice().optimalValue() + ": "
                    + oneDecimal(average(band.stream()
                            .map(player -> player.seat().victoryPoints())
                            .toList()))
                    + " VP");
        }
        return String.join(" · ", parts);
    }

    private static String skipBands(List<PlayerSlice> players) {
        Map<Integer, List<Integer>> byCount = new TreeMap<>();
        for (PlayerSlice player : players) {
            int skips = Math.min(2, player.slice().techSkips());
            byCount.computeIfAbsent(skips, count -> new ArrayList<>())
                    .add(player.seat().victoryPoints());
        }
        List<String> parts = new ArrayList<>();
        byCount.forEach((skips, points) -> parts.add((skips == 2 ? "2+" : String.valueOf(skips)) + " skips ×"
                + points.size() + ": " + oneDecimal(average(points)) + " VP"));
        return String.join(" · ", parts);
    }

    static List<Chart> charts(List<TournamentGameSnapshot> games) {
        int maxRound =
                games.stream().mapToInt(TournamentGameSnapshot::round).max().orElse(0);
        List<Bar> rounds = IntStream.rangeClosed(1, Math.max(1, maxRound))
                .mapToObj(round -> new Bar(
                        "R" + round,
                        (int) games.stream()
                                .filter(game -> game.round() == round && !game.ended())
                                .count(),
                        (int) games.stream()
                                .filter(game -> game.round() == round && game.ended())
                                .count()))
                .toList();
        int maxPoints = games.stream()
                .flatMap(game -> game.seats().stream())
                .mapToInt(Seat::victoryPoints)
                .max()
                .orElse(0);
        int vpGoal =
                games.stream().mapToInt(TournamentGameSnapshot::vpGoal).max().orElse(10);
        List<Bar> victoryPoints = IntStream.rangeClosed(0, Math.max(maxPoints, vpGoal))
                .mapToObj(points -> new Bar(
                        String.valueOf(points),
                        (int) games.stream()
                                .flatMap(game -> game.seats().stream())
                                .filter(seat -> seat.victoryPoints() == points)
                                .count(),
                        0))
                .toList();
        return List.of(
                new Chart("Games by round", "Running", "Ended", rounds),
                new Chart("Players by VP", "Players", null, victoryPoints));
    }

    private static double average(List<Integer> values) {
        return values.stream().mapToInt(Integer::intValue).average().orElse(0);
    }

    private static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
