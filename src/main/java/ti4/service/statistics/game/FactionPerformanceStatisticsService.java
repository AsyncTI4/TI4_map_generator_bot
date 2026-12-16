package ti4.service.statistics.game;

import java.util.HashMap;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.commands.statistics.GameStatisticsFilterer;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.statistics.FactionStatisticsHelper;

@UtilityClass
class FactionPerformanceStatisticsService {

    static void showFactionPerformance(SlashCommandInteractionEvent event) {
        Map<String, Double> actualWins = new HashMap<>();
        Map<String, Double> expectedWins = new HashMap<>();
        Map<String, Integer> gameCount = new HashMap<>();

        ConsumeGameUtility.consumeAllGames(
                GameStatisticsFilterer.getGamesFilterForWonGame(event),
                game -> calculate(game, actualWins, expectedWins, gameCount),
                ExecutionLockType.READ);

        StringBuilder sb = new StringBuilder();
        sb.append("Faction Performance (vs expected win rate):\n");
        gameCount.keySet().stream()
                .map(faction -> {
                    double factionWins = actualWins.getOrDefault(faction, 0.0);
                    double factionExpectedWins = expectedWins.getOrDefault(faction, 0.0);
                    double performance = factionExpectedWins == 0 ? 0 : ((factionWins / factionExpectedWins) - 1) * 100;
                    return Map.entry(faction, performance);
                })
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(entry -> {
                    FactionModel factionModel = Mapper.getFaction(entry.getKey());
                    String factionName =
                            factionModel != null ? factionModel.getFactionNameWithSourceEmoji() : entry.getKey();
                    String factionEmoji = FactionStatisticsHelper.getFactionEmoji(entry.getKey());
                    sb.append('`')
                            .append(StringUtils.leftPad(String.format("%.2f", entry.getValue()), 6))
                            .append("%` (")
                            .append(gameCount.getOrDefault(entry.getKey(), 0))
                            .append(" games) ")
                            .append(factionEmoji)
                            .append(' ')
                            .append(factionName)
                            .append('\n');
                });

        MessageHelper.sendMessageToThread(
                (MessageChannelUnion) event.getMessageChannel(),
                Msg.of("common.factionPerformanceStatistics.factionPerformance"),
                Lang.of(event, null),
                sb.toString());
    }

    private static void calculate(
            Game game,
            Map<String, Double> actualWins,
            Map<String, Double> expectedWins,
            Map<String, Integer> gameCount) {
        if (game.getWinners().isEmpty()) {
            return;
        }
        int playerCount = game.getRealAndEliminatedPlayers().size();
        double expectedWinPerFaction = 1.0 / playerCount;

        game.getWinners().forEach(winner -> {
            String winningFaction = winner.getFaction();
            FactionStatisticsHelper.incrementFactionsDoubleValue(actualWins, winningFaction);
        });
        for (Player player : game.getRealAndEliminatedPlayers()) {
            String faction = player.getFaction();
            FactionStatisticsHelper.incrementFactionsIntValue(gameCount, faction);
            FactionStatisticsHelper.incrementFactionsDoubleValue(expectedWins, faction, expectedWinPerFaction);
        }
    }
}
