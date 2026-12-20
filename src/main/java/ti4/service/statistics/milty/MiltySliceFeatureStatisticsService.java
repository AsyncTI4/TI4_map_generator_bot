package ti4.service.statistics.milty;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel.AutoArchiveDuration;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.discord.interactions.commands.statistics.GameStatisticsFilterer;
import ti4.discord.utility.DiscordThreadUtility;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.image.chart.BarChart;
import ti4.image.chart.BarChart.Bar;
import ti4.image.chart.Chart;
import ti4.image.chart.ChartColors;
import ti4.image.chart.Charts;
import ti4.image.chart.Series;
import ti4.image.io.EncodedImage;
import ti4.image.io.ImageEncoder;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.MapTemplateModel;
import ti4.model.Mapper;
import ti4.service.statistics.StatisticsPipeline;
import ti4.service.statistics.milty.MiltyDraftRecord.Pick;
import ti4.service.statistics.milty.SliceShapes.Shape;
import ti4.service.statistics.milty.SliceShapes.ValueBand;

@UtilityClass
public class MiltySliceFeatureStatisticsService {

    private static final String THREAD_NAME = "Milty slice features";
    private static final String SPARSE_MARKER = " _(sparse)_";
    private static final double SPARSE_FRACTION_OF_MEDIAN = 0.5;
    private static final Series WIN = new Series("Win %", ChartColors.GREEN);
    private static final Series EXPECTED = new Series("Expected win %", ChartColors.GREY);

    public static void queueReply(SlashCommandInteractionEvent event) {
        Integer playerCount =
                event.getOption(GameStatisticsFilterer.PLAYER_COUNT_FILTER, null, OptionMapping::getAsInt);
        StatisticsPipeline.queue(event, () -> run(event, playerCount));
    }

    private static void run(SlashCommandInteractionEvent event, Integer playerCount) {
        Tally tally = new Tally();
        List<String> gameNames = GameManager.getManagedGames().stream()
                .filter(ManagedGame::isCompetitiveExportEligible)
                .map(ManagedGame::getName)
                .toList();
        ConsumeGameUtility.consumeGames(gameNames, eligible(playerCount), tally::add, ExecutionLockType.READ);
        send(event, report(tally, playerCount), tally.games == 0 ? null : chartFile(tally));
    }

    static Predicate<Game> eligible(Integer playerCount) {
        return GameStatisticsFilterer.getCompetitiveExportGamesFilter()
                .and(game -> playerCount == null
                        || game.getRealAndEliminatedPlayers().size() == playerCount);
    }

    static List<String> buildReport(List<Game> games) {
        return report(tally(games), null);
    }

    static Tally tally(List<Game> games) {
        Tally tally = new Tally();
        games.forEach(tally::add);
        return tally;
    }

    private static void send(SlashCommandInteractionEvent event, List<String> blocks, FileUpload chart) {
        if (event.getChannel() instanceof TextChannel text) {
            text.createThreadChannel(DiscordThreadUtility.fitThreadName(THREAD_NAME))
                    .setAutoArchiveDuration(AutoArchiveDuration.TIME_1_HOUR)
                    .queue(thread -> deliver(thread, blocks, chart), BotLogger::catchRestError);
            return;
        }
        deliver(event.getChannel(), blocks, chart);
    }

    private static void deliver(MessageChannel channel, List<String> blocks, FileUpload chart) {
        MessageHelper.packBlocksIntoMessages(blocks, 2000)
                .forEach(message -> MessageHelper.sendMessageToChannel(channel, message));
        if (chart != null) MessageHelper.sendFileUploadToChannel(channel, chart);
    }

    private static List<String> report(Tally tally, Integer playerCount) {
        List<String> blocks = new ArrayList<>();
        blocks.add(header(tally, playerCount));
        if (tally.games == 0) return blocks;
        for (Shape shape : Shape.values()) {
            blocks.add(featureSection(shape, tally.features.get(shape)));
            blocks.add(valueSection(shape, tally.values.get(shape)));
        }
        return blocks;
    }

    private static String header(Tally tally, Integer playerCount) {
        StringBuilder sb = new StringBuilder("## __**Milty slice features**__\n");
        sb.append("_Finished Thunder's Edge games drafted with the bot's Milty draft, where players picked their"
                + " slice (random setups left out). 3–8 players, 10, 12 or 14 VP, with a winner: no fog,"
                + " homebrew, Twilight's Fall, Galactic Event or Scenario. Slices are read from the draft as"
                + " printed, not from the end-of-game map._\n");
        sb.append("_Expected win % is what an average seat would win at those tables (1 in N per game)."
                + " VP is final VP ÷ the game's goal, capped at 100%. Counting stops when someone wins, so the"
                + " non-winners column is the fairer one. Value is the Milty draft value of that slice shape._\n");
        sb.append("_Each section is shown for three slice shapes:_\n");
        for (Shape shape : Shape.values()) {
            sb.append("- **")
                    .append(shape.label)
                    .append("**: ")
                    .append(shape.description)
                    .append('\n');
        }
        sb.append("Games analysed: ").append(tally.games).append(" | Players: ").append(tally.players);
        if (playerCount != null) sb.append(" | Player count: ").append(playerCount);
        sb.append('\n');
        sb.append("Skipped: ")
                .append(tally.noDraftData)
                .append(" without usable Milty draft data, ")
                .append(tally.randomSetups)
                .append(" random setups, ")
                .append(tally.nonStandardSlices)
                .append(" with slices that are not 5 tiles, ")
                .append(tally.unmatchedPlayers)
                .append(" with players not matching the draft, ")
                .append(tally.failedGames)
                .append(" that could not be read\n");
        if (tally.unknownTiles > 0) {
            sb.append("_Ignored ").append(tally.unknownTiles).append(" unknown tile id(s) in drafted slices._\n");
        }
        if (tally.games > 0) {
            sb.append("**All players**: ").append(rowLine(tally.baseline)).append('\n');
        }
        return sb.toString();
    }

    private static String featureSection(Shape shape, Map<SliceFeature, Row> rows) {
        StringBuilder sb =
                new StringBuilder("### ").append(shape.label).append(": anomalies, wormholes, legendaries\n");
        double sparseBelow = sparseThreshold(rows);
        for (SliceFeature feature : SliceFeature.values()) {
            appendRow(sb, feature.label, rows.get(feature), sparseBelow);
        }
        return sb.toString();
    }

    private static String valueSection(Shape shape, Map<ValueBand, Row> rows) {
        StringBuilder sb = new StringBuilder("### ").append(shape.label).append(": slice value against the table\n");
        double sparseBelow = sparseThreshold(rows);
        for (ValueBand band : ValueBand.values()) {
            appendRow(sb, band.label, rows.get(band), sparseBelow);
        }
        return sb.toString();
    }

    private static void appendRow(StringBuilder sb, String label, Row row, double sparseBelow) {
        if (row == null || row.players == 0) return;
        sb.append("* **").append(label).append("** — ").append(rowLine(row));
        if (row.players < sparseBelow) sb.append(SPARSE_MARKER);
        sb.append('\n');
    }

    private static double sparseThreshold(Map<?, Row> rows) {
        return median(rows.values().stream().mapToInt(row -> row.players).toArray()) * SPARSE_FRACTION_OF_MEDIAN;
    }

    private static String rowLine(Row row) {
        return "win `" + percent(row.winRate()) + "` (" + row.wins + "/" + row.players + ") vs "
                + percent(row.expectedRate()) + " expected ("
                + String.format(Locale.ROOT, "%+.1f", (row.winRate() - row.expectedRate()) * 100)
                + ") · VP " + wholePercent(row.vpShare()) + " · non-winners " + wholePercent(row.nonWinnerVpShare())
                + " · value " + String.format(Locale.ROOT, "%.1f", row.sliceValue());
    }

    static List<Chart> charts(Tally tally) {
        List<Chart> charts = new ArrayList<>();
        for (Shape shape : Shape.values()) {
            List<Bar> bars = new ArrayList<>();
            tally.features.get(shape).forEach((feature, row) -> bars.add(winBar(feature.label, row)));
            charts.add(BarChart.grouped(shape.label + ": win % by feature", List.of(WIN, EXPECTED), bars)
                    .asHorizontal());
        }
        for (Shape shape : Shape.values()) {
            List<Bar> bars = new ArrayList<>();
            tally.values.get(shape).forEach((band, row) -> bars.add(winBar(band.label, row)));
            charts.add(BarChart.grouped(shape.label + ": win % by slice value", List.of(WIN, EXPECTED), bars)
                    .asHorizontal()
                    .withNote("Slice value compared with the average slice at the same table."));
        }
        return charts;
    }

    private static Bar winBar(String label, Row row) {
        return Bar.of(label, row.winRate() * 100, row.expectedRate() * 100)
                .withText(percent(row.winRate()))
                .withFootnote("n " + row.players);
    }

    private static FileUpload chartFile(Tally tally) {
        EncodedImage image = ImageEncoder.forDiscord(Charts.render(charts(tally), Charts.MAX_COLUMNS));
        return FileUpload.fromData(image.bytes(), "milty_slice_features." + image.format());
    }

    private static String percent(double share) {
        return String.format(Locale.ROOT, "%.1f%%", share * 100);
    }

    private static String wholePercent(double share) {
        return Math.round(share * 100) + "%";
    }

    static double median(int... values) {
        if (values.length == 0) return 0;
        int[] sorted = values.clone();
        Arrays.sort(sorted);
        int mid = sorted.length / 2;
        return sorted.length % 2 == 1 ? sorted[mid] : (sorted[mid - 1] + sorted[mid]) / 2.0;
    }

    static final class Tally {
        final Row baseline = new Row();
        final Map<Shape, Map<SliceFeature, Row>> features = new EnumMap<>(Shape.class);
        final Map<Shape, Map<ValueBand, Row>> values = new EnumMap<>(Shape.class);
        int games;
        int players;
        int noDraftData;
        int randomSetups;
        int nonStandardSlices;
        int unmatchedPlayers;
        int failedGames;
        int unknownTiles;

        Tally() {
            for (Shape shape : Shape.values()) {
                features.put(shape, new EnumMap<>(SliceFeature.class));
                values.put(shape, new EnumMap<>(ValueBand.class));
            }
        }

        void add(Game game) {
            try {
                addGame(game);
            } catch (RuntimeException e) {
                failedGames++;
            }
        }

        private void addGame(Game game) {
            List<Player> seated = game.getRealAndEliminatedPlayers();
            Optional<MiltyDraftRecord> parsed = MiltyDraftRecord.parse(game.getMiltyDraftString());
            if (parsed.isEmpty() || parsed.get().picksByUserId().size() != seated.size() || game.getVp() <= 0) {
                noDraftData++;
                return;
            }
            MiltyDraftRecord record = parsed.get();
            if (record.isRandomSetup()) {
                randomSetups++;
                return;
            }
            Map<Player, Pick> picks = matchPicks(seated, record);
            if (picks == null) {
                unmatchedPlayers++;
                return;
            }
            if (picks.values().stream()
                    .anyMatch(pick -> record.slices().get(pick.sliceIndex()).size() != SliceShapes.SLICE_SIZE)) {
                nonStandardSlices++;
                return;
            }

            Map<Integer, List<String>> tilesBySeat = new HashMap<>();
            for (Pick pick : picks.values()) {
                List<String> tiles = record.slices().get(pick.sliceIndex());
                unknownTiles += SliceShapes.unknownTiles(tiles);
                tilesBySeat.put(pick.seat(), tiles);
            }

            MapTemplateModel template = template(record, game, seated.size());
            Map<Player, Map<Shape, SliceProfile>> profiles = new HashMap<>();
            for (Player player : seated) {
                int seat = picks.get(player).seat();
                Integer flank = MiltySeatRing.flankingSeat(seat, seated.size(), template, SliceShapes.FIFTH_TILE_INDEX);
                profiles.put(
                        player, SliceShapes.of(tilesBySeat.get(seat), flank == null ? null : tilesBySeat.get(flank)));
            }

            Set<String> winnerIds =
                    game.getWinners().stream().map(Player::getUserID).collect(Collectors.toSet());
            double expected = 1.0 / seated.size();
            for (Player player : seated) {
                boolean winner = winnerIds.contains(player.getUserID());
                double vpShare = Math.min(1.0, (double) player.getTotalVictoryPoints() / game.getVp());
                Map<Shape, SliceProfile> own = profiles.get(player);
                baseline.record(new Outcome(
                        winner, expected, vpShare, own.get(Shape.DRAFTED).value()));
                for (Shape shape : Shape.values()) {
                    SliceProfile profile = own.get(shape);
                    Outcome outcome = new Outcome(winner, expected, vpShare, profile.value());
                    Map<SliceFeature, Row> featureRows = features.get(shape);
                    for (SliceFeature feature : SliceFeature.withAbsenceRows(profile.features())) {
                        featureRows.computeIfAbsent(feature, _ -> new Row()).record(outcome);
                    }
                    List<Double> table = seated.stream()
                            .map(other -> profiles.get(other).get(shape).value())
                            .toList();
                    Map<ValueBand, Row> valueRows = values.get(shape);
                    for (ValueBand band : SliceShapes.bands(profile.value(), table)) {
                        valueRows.computeIfAbsent(band, _ -> new Row()).record(outcome);
                    }
                }
            }
            games++;
            players += seated.size();
        }

        private static MapTemplateModel template(MiltyDraftRecord record, Game game, int playerCount) {
            for (String alias : new String[] {record.templateAlias(), game.getMapTemplateID()}) {
                if (Mapper.isValidMapTemplate(alias)) return Mapper.getMapTemplate(alias);
            }
            return Mapper.getDefaultMapTemplateForPlayerCount(playerCount);
        }

        private static Map<Player, Pick> matchPicks(List<Player> seated, MiltyDraftRecord record) {
            Map<Player, Pick> matched = new HashMap<>();
            Set<Pick> used = new HashSet<>();
            for (Player player : seated) {
                Pick pick = record.picksByUserId().get(player.getUserID());
                if (pick != null && used.add(pick)) matched.put(player, pick);
            }
            for (Player player : seated) {
                if (matched.containsKey(player)) continue;
                Pick byFaction = record.picksByUserId().values().stream()
                        .filter(pick -> !used.contains(pick) && sameFaction(pick.faction(), player.getFaction()))
                        .findFirst()
                        .orElse(null);
                if (byFaction == null) return null;
                used.add(byFaction);
                matched.put(player, byFaction);
            }
            return matched;
        }

        private static boolean sameFaction(String drafted, String played) {
            if (drafted == null || played == null) return false;
            return drafted.equalsIgnoreCase(played) || (drafted.startsWith("keleres") && played.startsWith("keleres"));
        }
    }

    record Outcome(boolean winner, double expectedWin, double vpShare, double sliceValue) {}

    static final class Row {
        int players;
        int wins;
        int nonWinners;
        double expectedWins;
        double vpShareSum;
        double nonWinnerVpShareSum;
        double sliceValueSum;

        void record(Outcome outcome) {
            players++;
            expectedWins += outcome.expectedWin();
            vpShareSum += outcome.vpShare();
            sliceValueSum += outcome.sliceValue();
            if (outcome.winner()) {
                wins++;
            } else {
                nonWinners++;
                nonWinnerVpShareSum += outcome.vpShare();
            }
        }

        double winRate() {
            return players == 0 ? 0 : (double) wins / players;
        }

        double expectedRate() {
            return players == 0 ? 0 : expectedWins / players;
        }

        double vpShare() {
            return players == 0 ? 0 : vpShareSum / players;
        }

        double nonWinnerVpShare() {
            return nonWinners == 0 ? 0 : nonWinnerVpShareSum / nonWinners;
        }

        double sliceValue() {
            return players == 0 ? 0 : sliceValueSum / players;
        }
    }
}
