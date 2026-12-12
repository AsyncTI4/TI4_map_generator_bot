package ti4.service.tournament;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.container.Container;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.mediagallery.MediaGallery;
import net.dv8tion.jda.api.components.mediagallery.MediaGalleryItem;
import net.dv8tion.jda.api.components.separator.Separator;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.image.io.ImageEncoder;
import ti4.logging.BotLogger;
import ti4.message.componentsV2.ComponentPanel;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.tournament.TournamentFactionTable.Row;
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
    private static final int HIGHLIGHTS = 3;
    private static final double CLOSE_TO_TABLE = 1.0;
    private static final int TEXT_BUDGET = Message.MAX_CONTENT_LENGTH_COMPONENT_V2 - 200;
    private static final String CHART_FILE = "tournament_stats.png";
    private static final String FACTIONS_FILE = "tournament_factions.png";
    private static final TournamentJobGuard<Long> RUNNING = new TournamentJobGuard<>();
    private static final Map<Long, Report> CACHE = new ConcurrentHashMap<>();
    private static final Comparator<TournamentGameSnapshot> BY_ROUND = Comparator.comparingInt(
                    TournamentGameSnapshot::round)
            .thenComparingInt(TournamentGameSnapshot::phaseRank)
            .thenComparing(Comparator.comparingLong(TournamentGameSnapshot::onTurnMillis)
                    .reversed());

    public record Report(long createdAt, List<String> sections, byte[] chart, byte[] factionTable) {}

    record PlayerSlice(TournamentGameSnapshot game, Seat seat, Slice slice, double versusTable, int rank) {}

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
        List<String> sections = sections(tournament, snapshots, games.size(), now);
        BufferedImage chart = TournamentStatsImage.draw(charts(snapshots));
        List<Row> factions = factionRows(snapshots, playerSlices(snapshots));
        byte[] factionTable = factions.isEmpty() ? null : ImageEncoder.png(TournamentFactionTable.draw(factions));
        return new Report(now, sections, ImageEncoder.png(chart), factionTable);
    }

    private static void deliver(Tournament tournament, ButtonInteractionEvent event, Report report) {
        List<List<ContainerChildComponent>> pages = pages(report.sections());
        pages.getLast().addAll(images(report));
        for (List<ContainerChildComponent> page : pages) {
            MessageCreateData message = new MessageCreateBuilder()
                    .useComponentsV2()
                    .setComponents(Container.of(page).withAccentColor(ComponentPanel.ACCENT))
                    .build();
            if (tournament.isFogMode()) {
                event.getHook()
                        .sendMessage(message)
                        .setEphemeral(true)
                        .queue(Consumers.nop(), BotLogger::catchRestError);
            } else {
                event.getMessageChannel().sendMessage(message).queue(Consumers.nop(), BotLogger::catchRestError);
            }
        }
    }

    static List<List<ContainerChildComponent>> pages(List<String> sections) {
        List<List<ContainerChildComponent>> pages = new ArrayList<>();
        List<ContainerChildComponent> page = new ArrayList<>();
        int used = 0;
        for (String section : sections) {
            String text = StringUtils.abbreviate(section, TEXT_BUDGET);
            if (!page.isEmpty() && used + text.length() > TEXT_BUDGET) {
                pages.add(page);
                page = new ArrayList<>();
                used = 0;
            }
            if (!page.isEmpty()) page.add(Separator.createDivider(Separator.Spacing.SMALL));
            page.add(TextDisplay.of(text));
            used += text.length();
        }
        if (!page.isEmpty()) pages.add(page);
        return pages;
    }

    private static List<ContainerChildComponent> images(Report report) {
        List<ContainerChildComponent> images = new ArrayList<>();
        images.add(gallery(report.chart(), CHART_FILE));
        if (report.factionTable() != null) images.add(gallery(report.factionTable(), FACTIONS_FILE));
        return images;
    }

    private static MediaGallery gallery(byte[] png, String fileName) {
        return MediaGallery.of(MediaGalleryItem.fromFile(FileUpload.fromData(png, fileName)));
    }

    static List<String> sections(
            Tournament tournament, List<TournamentGameSnapshot> games, int expectedGames, long now) {
        List<String> sections = new ArrayList<>();
        sections.add("## Tournament stats · " + tournament.displayName() + "\n-# As of <t:" + now / 1000 + ":t> · "
                + games.size() + " of " + expectedGames + " games loaded.");
        if (games.isEmpty()) return sections;
        List<PlayerSlice> slices = playerSlices(games);
        sections.add(progress(games));
        sections.add(gameList("Furthest along", BY_ROUND.reversed(), games));
        sections.add(gameList("Furthest behind", BY_ROUND, games));
        sections.add(victoryPoints(games));
        sections.add(factions(factionRows(games, slices)));
        sections.add(pace(games));
        sections.add(slices(games, slices));
        return sections;
    }

    static List<PlayerSlice> playerSlices(List<TournamentGameSnapshot> games) {
        List<PlayerSlice> players = new ArrayList<>();
        for (TournamentGameSnapshot game : games) {
            List<Slice> table = game.seats().stream()
                    .map(seat -> game.slices().get(seat.userId()))
                    .filter(Objects::nonNull)
                    .toList();
            if (table.isEmpty()) continue;
            double tableAverage =
                    table.stream().mapToDouble(Slice::value).average().orElse(0);
            for (Seat seat : game.seats()) {
                Slice slice = game.slices().get(seat.userId());
                if (slice == null) continue;
                int rank = 1
                        + (int) table.stream()
                                .filter(other -> other.value() > slice.value())
                                .count();
                players.add(new PlayerSlice(game, seat, slice, slice.value() - tableAverage, rank));
            }
        }
        return players;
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

    static List<Row> factionRows(List<TournamentGameSnapshot> games, List<PlayerSlice> slices) {
        Map<String, List<Seat>> seatsByFaction = new TreeMap<>();
        for (TournamentGameSnapshot game : games) {
            for (Seat seat : game.seats()) {
                if (seat.faction() != null) {
                    seatsByFaction
                            .computeIfAbsent(seat.faction(), faction -> new ArrayList<>())
                            .add(seat);
                }
            }
        }
        Map<String, List<PlayerSlice>> slicesByFaction = slices.stream()
                .filter(player -> player.seat().faction() != null)
                .collect(Collectors.groupingBy(player -> player.seat().faction()));
        return seatsByFaction.entrySet().stream()
                .map(faction -> factionRow(
                        faction.getKey(),
                        faction.getValue(),
                        slicesByFaction.getOrDefault(faction.getKey(), List.of())))
                .sorted(Comparator.comparingInt(Row::picks).reversed().thenComparing(Row::name))
                .toList();
    }

    private static Row factionRow(String faction, List<Seat> seats, List<PlayerSlice> slices) {
        return new Row(
                faction,
                seats.getFirst().factionEmoji(),
                factionName(faction),
                seats.size(),
                seats.stream().mapToInt(Seat::victoryPoints).average().orElse(0),
                slices.isEmpty()
                        ? null
                        : slices.stream()
                                .mapToDouble(player -> player.slice().value())
                                .average()
                                .orElse(0),
                slices.isEmpty()
                        ? null
                        : slices.stream()
                                .mapToDouble(PlayerSlice::versusTable)
                                .average()
                                .orElse(0));
    }

    private static String factions(List<Row> factions) {
        if (factions.isEmpty()) return "**Factions:** none picked yet.";
        int picks = factions.stream().mapToInt(Row::picks).sum();
        List<String> lines = new ArrayList<>();
        lines.add("**Factions:** " + factions.size() + " different factions in " + picks
                + " seats. Every faction is in the table image below.");
        lines.add("-# Most picked: "
                + factions.stream()
                        .limit(HIGHLIGHTS)
                        .map(row -> factionLabel(row) + " ×" + row.picks())
                        .collect(Collectors.joining(" · ")));
        List<Row> often = factions.stream()
                .filter(row -> row.picks() >= TournamentFactionTable.FEW_PICKS)
                .sorted(Comparator.comparingDouble(Row::averageVictoryPoints).reversed())
                .limit(HIGHLIGHTS)
                .toList();
        if (!often.isEmpty()) {
            lines.add("-# Highest average VP (" + TournamentFactionTable.FEW_PICKS + "+ picks): "
                    + often.stream()
                            .map(row -> factionLabel(row) + " " + oneDecimal(row.averageVictoryPoints()) + " VP")
                            .collect(Collectors.joining(" · ")));
        }
        return String.join("\n", lines);
    }

    private static String factionLabel(Row row) {
        return StringUtils.isBlank(row.emoji()) ? row.name() : row.emoji() + " " + row.name();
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

    private static String slices(List<TournamentGameSnapshot> games, List<PlayerSlice> players) {
        long withoutData =
                games.stream().filter(game -> game.slices().isEmpty()).count();
        String missing = withoutData == 0 ? "" : "\n-# Slice data unavailable for " + withoutData + " game(s).";
        if (players.isEmpty()) return "**Slices:** no slice data." + missing;
        List<String> lines = new ArrayList<>();
        lines.add("**Slices** (" + players.size() + " players)");
        lines.add("-# Value as the slice generator scores it: resources ×0.8, influence ×0.9, flex ×1,"
                + " legendary +1.5, tech skip +1, alpha/beta wormhole +0.5, other wormhole +1.5,"
                + " gravity rift +0.5, supernova −1.");
        String bestSlice = bestSlice(players);
        if (bestSlice != null) lines.add("-# Best slice at the table: " + bestSlice);
        lines.add("-# Average VP by slice rank at the table: " + rankAverages(players));
        String winners = winnersByRank(players);
        if (winners != null) lines.add("-# Winners by slice rank: " + winners);
        lines.add("-# Slice vs table average: " + versusBands(players));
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

    private static String bestSlice(List<PlayerSlice> players) {
        Map<String, List<PlayerSlice>> tables = players.stream()
                .collect(Collectors.groupingBy(
                        player -> player.game().gameName(), LinkedHashMap::new, Collectors.toList()));
        int running = 0;
        int leading = 0;
        int ended = 0;
        int won = 0;
        for (List<PlayerSlice> table : tables.values()) {
            TournamentGameSnapshot game = table.getFirst().game();
            List<PlayerSlice> best =
                    table.stream().filter(player -> player.rank() == 1).toList();
            if (game.ended()) {
                ended++;
                if (best.stream()
                        .anyMatch(player ->
                                game.winnerUserIds().contains(player.seat().userId()))) won++;
            } else if (game.leaderVictoryPoints() > 0) {
                running++;
                if (best.stream().anyMatch(player -> player.seat().victoryPoints() == game.leaderVictoryPoints())) {
                    leading++;
                }
            }
        }
        List<String> parts = new ArrayList<>();
        if (running > 0) parts.add("leads or shares the lead in " + leading + " of " + running + " running games");
        if (ended > 0) parts.add("won " + won + " of " + ended + " ended games");
        return parts.isEmpty() ? null : String.join(" · ", parts);
    }

    private static String rankAverages(List<PlayerSlice> players) {
        Map<Integer, List<Integer>> byRank = new TreeMap<>();
        for (PlayerSlice player : players) {
            byRank.computeIfAbsent(player.rank(), rank -> new ArrayList<>())
                    .add(player.seat().victoryPoints());
        }
        List<String> parts = new ArrayList<>();
        byRank.forEach((rank, points) -> parts.add(ordinal(rank) + " " + oneDecimal(average(points))));
        return String.join(" · ", parts);
    }

    private static String winnersByRank(List<PlayerSlice> players) {
        List<PlayerSlice> ended =
                players.stream().filter(player -> player.game().ended()).toList();
        if (ended.isEmpty()) return null;
        Map<Integer, Integer> wins = new TreeMap<>();
        for (PlayerSlice player : ended) {
            boolean winner =
                    player.game().winnerUserIds().contains(player.seat().userId());
            wins.merge(player.rank(), winner ? 1 : 0, Integer::sum);
        }
        List<String> parts = new ArrayList<>();
        wins.forEach((rank, count) -> parts.add(ordinal(rank) + " " + count));
        return String.join(" · ", parts);
    }

    private static String versusBands(List<PlayerSlice> players) {
        Map<String, List<Integer>> bands = new LinkedHashMap<>();
        String below = "more than " + oneDecimal(CLOSE_TO_TABLE) + " below";
        String close = "within " + oneDecimal(CLOSE_TO_TABLE);
        String above = "more than " + oneDecimal(CLOSE_TO_TABLE) + " above";
        List.of(below, close, above).forEach(band -> bands.put(band, new ArrayList<>()));
        for (PlayerSlice player : players) {
            double versus = player.versusTable();
            String band = versus < -CLOSE_TO_TABLE ? below : versus > CLOSE_TO_TABLE ? above : close;
            bands.get(band).add(player.seat().victoryPoints());
        }
        List<String> parts = new ArrayList<>();
        bands.forEach((band, points) -> {
            if (!points.isEmpty()) {
                parts.add(band + " ×" + points.size() + ": " + oneDecimal(average(points)) + " VP");
            }
        });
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
        byCount.forEach((skips, points) ->
                parts.add(skipLabel(skips) + " ×" + points.size() + ": " + oneDecimal(average(points)) + " VP"));
        return String.join(" · ", parts);
    }

    private static String skipLabel(int skips) {
        return switch (skips) {
            case 0 -> "no skips";
            case 1 -> "1 skip";
            default -> "2+ skips";
        };
    }

    private static String ordinal(int rank) {
        int lastTwo = rank % 100;
        if (lastTwo >= 11 && lastTwo <= 13) return rank + "th";
        return switch (rank % 10) {
            case 1 -> rank + "st";
            case 2 -> rank + "nd";
            case 3 -> rank + "rd";
            default -> rank + "th";
        };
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
