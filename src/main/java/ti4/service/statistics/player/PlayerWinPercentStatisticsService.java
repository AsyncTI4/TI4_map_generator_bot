package ti4.service.statistics.player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.commands.statistics.GameStatisticsFilterer;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class PlayerWinPercentStatisticsService {

    static void showPlayerWinPercent(SlashCommandInteractionEvent event) {
        Map<String, Integer> playerWinCount = new HashMap<>();
        Map<String, Integer> playerGameCount = new HashMap<>();
        Map<String, String> playerUserIdToUsername = new HashMap<>();

        ConsumeGameUtility.consumeAllGames(
                GameStatisticsFilterer.getGamesFilterForWonGame(event),
                game -> getPlayerWinPercent(game, playerWinCount, playerGameCount, playerUserIdToUsername),
                ExecutionLockType.READ);

        int maximumListedPlayers = event.getOption("max_list_size", 50, OptionMapping::getAsInt);
        int minimumGameCountFilter = event.getOption("min_game_count", 10, OptionMapping::getAsInt);
        List<Map.Entry<String, Double>> entries = playerUserIdToUsername.keySet().stream()
                .filter(userId -> playerGameCount.get(userId) >= minimumGameCountFilter)
                .map(userId -> {
                    double winCount = playerWinCount.getOrDefault(userId, 0);
                    double gameCount = playerGameCount.get(userId);
                    return Map.entry(userId, 100 * winCount / gameCount);
                })
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .toList();

        StringBuilder sb = new StringBuilder();
        sb.append("__**Player Win Percent:**__").append('\n');
        if (entries.isEmpty()) {
            sb.append("No players found for the given filters!");
        }
        for (int i = 0; i < entries.size() && i < maximumListedPlayers; i++) {
            Map.Entry<String, Double> entry = entries.get(i);
            sb.append(i + 1)
                    .append(". `")
                    .append(StringUtils.leftPad(playerUserIdToUsername.get(entry.getKey()), 4))
                    .append("` ")
                    .append(Math.round(entry.getValue()))
                    .append("% (")
                    .append(playerGameCount.get(entry.getKey()))
                    .append(" games) ")
                    .append('\n');
        }

        MessageHelper.sendMessageToThread(
                (MessageChannelUnion) event.getMessageChannel(),
                Msg.of("stats.playerWinPercentStatistics.playerWinPercent"),
                Lang.of(event, null),
                sb.toString());
    }

    private static void getPlayerWinPercent(
            Game game,
            Map<String, Integer> playerWinCount,
            Map<String, Integer> playerGameCount,
            Map<String, String> playerUserIdToUsername) {
        if (game.getWinners().isEmpty()) {
            return;
        }

        for (Player winner : game.getWinners()) {
            String winningUserId = winner.getStatsTrackedUserID();
            playerWinCount.put(winningUserId, 1 + playerWinCount.getOrDefault(winningUserId, 0));
        }

        game.getRealAndEliminatedPlayers().forEach(player -> {
            String userId = player.getStatsTrackedUserID();
            playerUserIdToUsername.put(userId, player.getStatsTrackedUserName());
            playerGameCount.put(userId, 1 + playerGameCount.getOrDefault(userId, 0));
        });
    }
}
