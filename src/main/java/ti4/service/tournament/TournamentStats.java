package ti4.service.tournament;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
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
import ti4.image.chart.Chart;
import ti4.image.chart.Charts;
import ti4.image.chart.IconTableRenderer;
import ti4.image.io.EncodedImage;
import ti4.image.io.ImageEncoder;
import ti4.logging.BotLogger;
import ti4.message.componentsV2.ComponentPanel;
import ti4.service.tournament.TournamentFactionPlay.PlayerPlay;
import ti4.service.tournament.TournamentFactionTable.Row;
import ti4.service.tournament.TournamentGameSnapshot.Seat;
import ti4.service.tournament.TournamentSliceValue.Slice;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.tournament.Tournament;
import ti4.spring.service.tournament.TournamentEntry;
import ti4.spring.service.tournament.TournamentService;

@UtilityClass
public class TournamentStats {

    private static final long CACHE_MILLIS = 5 * 60_000;
    private static final long DAY_MILLIS = 24 * 3600_000L;
    private static final int LIST_SIZE = 5;
    private static final int HIGHLIGHTS = 3;
    private static final double NOISE_LEADER_POINTS = 4;
    private static final double NOISE_RANK_GAP = 1;
    private static final int TEXT_BUDGET = Message.MAX_CONTENT_LENGTH_COMPONENT_V2 - 200;
    private static final TournamentJobGuard<Long> RUNNING = new TournamentJobGuard<>();
    private static final Map<Long, Report> CACHE = new ConcurrentHashMap<>();
    private static final Comparator<TournamentGameSnapshot> BY_ROUND = Comparator.comparingInt(
                    TournamentGameSnapshot::round)
            .thenComparingInt(TournamentGameSnapshot::phaseRank)
            .thenComparing(Comparator.comparingLong(TournamentGameSnapshot::onTurnMillis)
                    .reversed());

    public record Report(long createdAt, List<String> sections, List<Picture> pictures) {}

    public record Picture(String fileName, byte[] bytes) {

        static Picture of(String name, BufferedImage image) {
            EncodedImage encoded = ImageEncoder.forDiscord(image);
            return new Picture(name + "." + encoded.format(), encoded.bytes());
        }
    }

    record Chance(int hits, int of, double expected) {}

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
            evictOld(report.createdAt());
            CACHE.put(id, report);
            deliver(tournament, event, report);
        });
        TournamentDiscord.ephemeral(
                event,
                started
                        ? "Gathering the stats of every game. This can take a moment."
                        : "The stats are already being gathered. They show up here when done.");
    }

    private static void evictOld(long now) {
        CACHE.values().removeIf(report -> now - report.createdAt() >= CACHE_MILLIS);
    }

    private static Report gather(Tournament tournament) {
        List<TournamentEntry> entries = TournamentService.getBean().entries(tournament.getId());
        Map<Integer, String> games = new TreeMap<>();
        TournamentService.groups(entries).forEach((group, members) -> {
            String gameName = members.getFirst().getGameName();
            if (gameName != null) games.put(group, gameName);
        });
        List<TournamentGameSnapshot> snapshots = TournamentGameSnapshot.load(games, true);
        Map<String, TournamentPlayStats> plays = plays(snapshots);
        long now = System.currentTimeMillis();
        List<String> sections = sections(tournament, snapshots, plays, games.size(), now);
        return new Report(now, sections, pictures(snapshots, plays));
    }

    private static Map<String, TournamentPlayStats> plays(List<TournamentGameSnapshot> games) {
        Map<String, TournamentPlayStats> plays = new HashMap<>();
        for (TournamentGameSnapshot game : games) {
            try {
                plays.put(
                        game.gameName(),
                        TournamentPlayStats.of(GameEventService.getBean()
                                .statEvents(game.gameName(), game.eventCounter(), TournamentPlayStats.ARCHETYPES)));
            } catch (RuntimeException e) {
                BotLogger.error("Tournament stats could not read the events of " + game.gameName(), e);
            }
        }
        return plays;
    }

    private static List<Picture> pictures(List<TournamentGameSnapshot> games, Map<String, TournamentPlayStats> plays) {
        List<PlayerSlice> slices = playerSlices(games);
        List<PlayerPlay> players = TournamentFactionPlay.players(games, plays);
        List<TournamentFactionPlay> factionPlay = TournamentFactionPlay.of(players);
        List<Picture> pictures = new ArrayList<>();
        pictures.add(chartPicture("tournament_overview", TournamentStatCharts.overview(games, plays)));
        if (!slices.isEmpty()) {
            pictures.add(chartPicture("tournament_slices", TournamentStatCharts.slices(slices)));
        }
        if (factionPlay.stream().anyMatch(TournamentFactionPlay::enoughPicks)) {
            pictures.add(chartPicture("tournament_factions", TournamentStatCharts.factions(factionPlay)));
        }
        pictures.add(chartPicture("tournament_games", TournamentStatCharts.games(games, plays, players)));
        List<Row> factions = factionRows(games, slices);
        if (!factions.isEmpty()) {
            pictures.add(Picture.of("tournament_faction_results", TournamentFactionTable.draw(factions)));
            pictures.add(Picture.of(
                    "tournament_play_style", IconTableRenderer.draw(TournamentStatCharts.playStyle(factionPlay))));
        }
        return pictures;
    }

    private static Picture chartPicture(String name, List<Chart> charts) {
        return Picture.of(name, Charts.render(charts, Charts.MAX_COLUMNS));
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
        for (Picture picture : report.pictures()) {
            images.add(MediaGallery.of(
                    MediaGalleryItem.fromFile(FileUpload.fromData(picture.bytes(), picture.fileName()))));
        }
        return images;
    }

    static List<String> sections(
            Tournament tournament, List<TournamentGameSnapshot> games, int expectedGames, long now) {
        return sections(tournament, games, Map.of(), expectedGames, now);
    }

    static List<String> sections(
            Tournament tournament,
            List<TournamentGameSnapshot> games,
            Map<String, TournamentPlayStats> plays,
            int expectedGames,
            long now) {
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
        sections.add(play(games, plays));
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
                TournamentFactionPlay.name(faction),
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
        String bestSlice = bestSlice(players);
        if (bestSlice != null) lines.add("-# " + bestSlice);
        Map<Integer, Double> ranks = rankAverages(players);
        List<String> rankParts = new ArrayList<>();
        ranks.forEach((rank, points) -> rankParts.add(ordinal(rank) + " " + oneDecimal(points)));
        double everyone = players.stream()
                .mapToInt(player -> player.seat().victoryPoints())
                .average()
                .orElse(0);
        lines.add("-# **Average VP by slice rank at the table:** " + String.join(" · ", rankParts) + " · everyone "
                + oneDecimal(everyone) + "."
                + (stillNoise(games, ranks) ? " Differences this small are still noise." : ""));
        lines.add("-# The Slices picture below has the details. Slice value = how the slice generator scores a slice:"
                + " resources ×0.8, influence ×0.9, flex ×1, legendary +1.5, tech skip +1, alpha/beta wormhole +0.5,"
                + " other wormhole +1.5, gravity rift +0.5, supernova −1.");
        return String.join("\n", lines) + missing;
    }

    private static boolean stillNoise(List<TournamentGameSnapshot> games, Map<Integer, Double> ranks) {
        double leaders = games.stream()
                .mapToInt(TournamentGameSnapshot::leaderVictoryPoints)
                .average()
                .orElse(0);
        double spread = ranks.values().stream()
                        .mapToDouble(Double::doubleValue)
                        .max()
                        .orElse(0)
                - ranks.values().stream().mapToDouble(Double::doubleValue).min().orElse(0);
        return leaders < NOISE_LEADER_POINTS && spread < NOISE_RANK_GAP;
    }

    private static String bestSlice(List<PlayerSlice> players) {
        Map<String, List<PlayerSlice>> tables = players.stream()
                .collect(Collectors.groupingBy(
                        player -> player.game().gameName(), LinkedHashMap::new, Collectors.toList()));
        Chance leading = bestSliceChance(tables.values(), false);
        Chance won = bestSliceChance(tables.values(), true);
        List<String> parts = new ArrayList<>();
        if (leading.of() > 0) {
            parts.add("leads or shares the lead in " + leading.hits() + " of " + leading.of() + " running games"
                    + " (by chance about " + oneDecimal(leading.expected()) + ")");
        }
        if (won.of() > 0) {
            parts.add("won " + won.hits() + " of " + won.of() + " ended games (by chance about "
                    + oneDecimal(won.expected()) + ")");
        }
        return parts.isEmpty() ? null : "**Best slice at the table** " + String.join(" and ", parts) + ".";
    }

    static Chance bestSliceChance(Iterable<List<PlayerSlice>> tables, boolean ended) {
        int hits = 0;
        int of = 0;
        double expected = 0;
        for (List<PlayerSlice> table : tables) {
            TournamentGameSnapshot game = table.getFirst().game();
            if (game.ended() != ended || (!ended && game.leaderVictoryPoints() == 0)) continue;
            List<PlayerSlice> best =
                    table.stream().filter(player -> player.rank() == 1).toList();
            long tops = table.stream().filter(player -> isTop(player, ended)).count();
            if (tops == 0) continue;
            of++;
            if (best.stream().anyMatch(player -> isTop(player, ended))) hits++;
            expected += chanceOfOverlap(table.size(), best.size(), (int) tops);
        }
        return new Chance(hits, of, expected);
    }

    private static boolean isTop(PlayerSlice player, boolean ended) {
        TournamentGameSnapshot game = player.game();
        if (ended) return game.winnerUserIds().contains(player.seat().userId());
        return player.seat().victoryPoints() == game.leaderVictoryPoints();
    }

    static double chanceOfOverlap(int players, int best, int tops) {
        double noneOfTheBest = 1;
        for (int i = 0; i < tops; i++) {
            noneOfTheBest *= Math.max(0, players - best - i) / (double) (players - i);
        }
        return 1 - noneOfTheBest;
    }

    private static Map<Integer, Double> rankAverages(List<PlayerSlice> players) {
        Map<Integer, List<Integer>> byRank = new TreeMap<>();
        for (PlayerSlice player : players) {
            byRank.computeIfAbsent(player.rank(), rank -> new ArrayList<>())
                    .add(player.seat().victoryPoints());
        }
        Map<Integer, Double> averages = new TreeMap<>();
        byRank.forEach((rank, points) -> averages.put(rank, average(points)));
        return averages;
    }

    private static String play(List<TournamentGameSnapshot> games, Map<String, TournamentPlayStats> plays) {
        long withEvents = games.stream()
                .filter(game -> plays.getOrDefault(game.gameName(), TournamentPlayStats.NONE)
                        .hasEvents())
                .count();
        List<TournamentFactionPlay> factions = TournamentFactionPlay.of(TournamentFactionPlay.players(games, plays));
        List<String> lines = new ArrayList<>();
        lines.add("**Play** (" + TournamentFactionTable.FEW_PICKS + "+ picks, per round played)");
        addTopThree(lines, "Most VP", factions, TournamentFactionPlay::victoryPointsPerRound, row -> true);
        addTopThree(
                lines,
                "Most combats",
                factions,
                row -> row.combatsPerRound() == null ? 0 : row.combatsPerRound(),
                row -> row.combatsPerRound() != null);
        addTopThree(lines, "Most spent", factions, TournamentFactionPlay::spentPerRound, row -> true);
        if (withEvents < games.size()) {
            lines.add("-# No game log for " + (games.size() - withEvents) + " of " + games.size()
                    + " games: combats, techs, trades and pace leave those out.");
        }
        return String.join("\n", lines);
    }

    private static void addTopThree(
            List<String> lines,
            String title,
            List<TournamentFactionPlay> factions,
            ToDoubleFunction<TournamentFactionPlay> value,
            Predicate<TournamentFactionPlay> include) {
        String top = TournamentStatCharts.topThree(
                factions,
                value,
                row -> StringUtils.isBlank(row.emoji()) ? row.name() : row.emoji() + " " + row.name(),
                include.and(TournamentFactionPlay::enoughPicks));
        if (top != null) lines.add("-# " + title + ": " + top);
    }

    static String ordinal(int rank) {
        int lastTwo = rank % 100;
        if (lastTwo >= 11 && lastTwo <= 13) return rank + "th";
        return switch (rank % 10) {
            case 1 -> rank + "st";
            case 2 -> rank + "nd";
            case 3 -> rank + "rd";
            default -> rank + "th";
        };
    }

    private static double average(List<Integer> values) {
        return values.stream().mapToInt(Integer::intValue).average().orElse(0);
    }

    private static String oneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
