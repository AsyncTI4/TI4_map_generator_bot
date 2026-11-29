package ti4.discord.interactions.commands.developer;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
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
        super("scan_eronous_tiles", "List the games that have not ended and use Eronous tiles on their map.");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        MessageChannel channel = event.getChannel();
        MessageHelper.sendMessageToEventChannel(event, "Scanning every game that has not ended for Eronous tiles...");
        ExecutorServiceManager.runAsync(
                "scan eronous tiles", EXECUTION_TIME_WARNING_THRESHOLD_SECONDS, () -> scanAndReport(channel));
    }

    private static void scanAndReport(MessageChannel channel) {
        try {
            report(channel, scanRunningGames());
        } catch (Exception e) {
            BotLogger.error("The Eronous tile scan failed.", e);
            MessageHelper.sendMessageToChannel(channel, "The Eronous tile scan failed. See the bot log.");
        }
    }

    private static Map<String, List<String>> scanRunningGames() {
        List<String> runningGames = GameManager.getManagedGames().stream()
                .filter(managedGame -> !managedGame.isHasEnded())
                .map(ManagedGame::getName)
                .toList();
        Map<String, List<String>> eronousTilesByGame = new ConcurrentHashMap<>();
        ConsumeGameUtility.consumeGames(
                runningGames,
                game -> {
                    List<String> tiles = eronousTiles(game);
                    if (!tiles.isEmpty()) eronousTilesByGame.put(game.getName(), tiles);
                },
                ExecutionLockType.READ);
        return new TreeMap<>(eronousTilesByGame);
    }

    static List<String> eronousTiles(Game game) {
        return game.getTileMap().values().stream()
                .filter(EronousTiles::isEronous)
                .map(tile -> tile.getPosition() + ":" + tile.getTileID())
                .sorted()
                .toList();
    }

    private static void report(MessageChannel channel, Map<String, List<String>> eronousTilesByGame) {
        if (eronousTilesByGame.isEmpty()) {
            MessageHelper.sendMessageToChannel(channel, "No game that has not ended uses Eronous tiles.");
            return;
        }
        int totalTiles =
                eronousTilesByGame.values().stream().mapToInt(List::size).sum();
        String summary = "Found " + StringHelper.pluralize(totalTiles, "Eronous tile") + " in "
                + StringHelper.pluralize(eronousTilesByGame.size(), "game") + " that have not ended.\n"
                + gamesPerTileCountTable(eronousTilesByGame);
        FileUpload list = FileUpload.fromData(
                gameListCsv(eronousTilesByGame).getBytes(StandardCharsets.UTF_8), "eronous_tiles_in_running_games.csv");
        channel.sendMessage(summary).addFiles(list).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    static String gamesPerTileCountTable(Map<String, List<String>> eronousTilesByGame) {
        Map<Integer, Long> gamesPerTileCount = eronousTilesByGame.values().stream()
                .collect(Collectors.groupingBy(List::size, TreeMap::new, Collectors.counting()));
        String rows = gamesPerTileCount.entrySet().stream()
                .map(entry -> String.format("%5d | %5d", entry.getKey(), entry.getValue()))
                .collect(Collectors.joining("\n"));
        return "```\ntiles | games\n------+------\n" + rows + "\n```";
    }

    static String gameListCsv(Map<String, List<String>> eronousTilesByGame) {
        String rows = eronousTilesByGame.entrySet().stream()
                .map(entry -> entry.getKey() + "," + entry.getValue().size() + "," + String.join(" ", entry.getValue()))
                .collect(Collectors.joining("\n"));
        return "game,eronous_tiles,tiles\n" + rows + "\n";
    }
}
