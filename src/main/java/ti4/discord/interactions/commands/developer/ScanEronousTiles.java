package ti4.discord.interactions.commands.developer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.Subcommand;
import ti4.executors.ExecutionLockType;
import ti4.executors.ExecutorServiceManager;
import ti4.game.Game;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.game.persistence.GameManager;
import ti4.game.persistence.ManagedGame;
import ti4.helpers.EronousTiles;
import ti4.helpers.StringHelper;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

class ScanEronousTiles extends Subcommand {

    private static final int EXECUTION_TIME_WARNING_THRESHOLD_SECONDS = 300;

    ScanEronousTiles() {
        super("scan_eronous_tiles", "List the active games that use Eronous tiles on their map.");
    }

    record EronousGame(String name, int round, int highestVp, int vpGoal, Long weeksRunning, List<String> tiles) {

        static EronousGame of(Game game, List<String> tiles, long nowMillis) {
            return new EronousGame(
                    game.getName(),
                    game.getRound(),
                    game.getHighestScore(),
                    game.getVp(),
                    weeksBetween(game.getCreationDateTime(), nowMillis),
                    tiles);
        }

        private static Long weeksBetween(long startMillis, long nowMillis) {
            if (startMillis <= 0 || startMillis > nowMillis) return null;
            return Duration.ofMillis(nowMillis - startMillis).toDays() / 7;
        }

        String csvRow() {
            return String.join(
                    ",",
                    name,
                    String.valueOf(tiles.size()),
                    String.valueOf(round),
                    highestVp + "/" + vpGoal,
                    weeksRunning == null ? "" : String.valueOf(weeksRunning),
                    String.join(" ", tiles));
        }
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        MessageChannel channel = event.getChannel();
        MessageHelper.sendMessageToEventChannel(event, "Scanning every active game for Eronous tiles...");
        ExecutorServiceManager.runAsync(
                "scan eronous tiles", EXECUTION_TIME_WARNING_THRESHOLD_SECONDS, () -> scanAndReport(channel));
    }

    private static void scanAndReport(MessageChannel channel) {
        try {
            List<String> activeGames = GameManager.getManagedGames().stream()
                    .filter(ManagedGame::isActive)
                    .map(ManagedGame::getName)
                    .toList();
            report(channel, activeGames.size(), scan(activeGames));
        } catch (Exception e) {
            BotLogger.error("The Eronous tile scan failed.", e);
            MessageHelper.sendMessageToChannel(channel, "The Eronous tile scan failed. See the bot log.");
        }
    }

    private static List<EronousGame> scan(List<String> activeGames) {
        long now = System.currentTimeMillis();
        ConcurrentLinkedQueue<EronousGame> eronousGames = new ConcurrentLinkedQueue<>();
        ConsumeGameUtility.consumeGames(
                activeGames,
                game -> {
                    List<String> tiles = eronousTiles(game);
                    if (!tiles.isEmpty()) eronousGames.add(EronousGame.of(game, tiles, now));
                },
                ExecutionLockType.READ);
        return eronousGames.stream()
                .sorted(Comparator.comparing(EronousGame::name))
                .toList();
    }

    static List<String> eronousTiles(Game game) {
        return game.getTileMap().values().stream()
                .filter(EronousTiles::isEronous)
                .map(tile -> tile.getPosition() + ":" + tile.getTileID())
                .sorted()
                .toList();
    }

    private static void report(MessageChannel channel, int activeGameCount, List<EronousGame> eronousGames) {
        String checked = "Checked " + StringHelper.pluralize(activeGameCount, "active game") + ". ";
        if (eronousGames.isEmpty()) {
            MessageHelper.sendMessageToChannel(channel, checked + "None of them use Eronous tiles.");
            return;
        }
        int totalTiles =
                eronousGames.stream().mapToInt(game -> game.tiles().size()).sum();
        String summary = checked + "Found " + StringHelper.pluralize(totalTiles, "Eronous tile") + " in "
                + StringHelper.pluralize(eronousGames.size(), "game") + ".\n"
                + gamesPerTileCountTable(eronousGames);
        FileUpload list = FileUpload.fromData(
                gameListCsv(eronousGames).getBytes(StandardCharsets.UTF_8), "eronous_tiles_in_running_games.csv");
        channel.sendMessage(summary).addFiles(list).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    static String gamesPerTileCountTable(List<EronousGame> eronousGames) {
        Map<Integer, Long> gamesPerTileCount = eronousGames.stream()
                .collect(Collectors.groupingBy(game -> game.tiles().size(), TreeMap::new, Collectors.counting()));
        String rows = gamesPerTileCount.entrySet().stream()
                .map(entry -> String.format("%5d | %5d", entry.getKey(), entry.getValue()))
                .collect(Collectors.joining("\n"));
        return "```\ntiles | games\n------+------\n" + rows + "\n```";
    }

    static String gameListCsv(List<EronousGame> eronousGames) {
        String rows = eronousGames.stream().map(EronousGame::csvRow).collect(Collectors.joining("\n"));
        return "game,eronous_tiles,round,vp,weeks_running,tiles\n" + rows + "\n";
    }
}
