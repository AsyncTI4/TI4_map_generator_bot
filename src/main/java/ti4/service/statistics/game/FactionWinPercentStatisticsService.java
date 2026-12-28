package ti4.service.statistics.game;

import java.util.HashMap;
import java.util.List;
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
class FactionWinPercentStatisticsService {

    static void getFactionWinPercent(SlashCommandInteractionEvent event) {
        Map<String, Integer> factionWinCount = new HashMap<>();
        Map<String, Integer> factionGameCount = new HashMap<>();

        ConsumeGameUtility.consumeAllGames(
                GameStatisticsFilterer.getGamesFilterForWonGame(event),
                game -> getFactionWinPercent(game, factionWinCount, factionGameCount),
                ExecutionLockType.READ);

        StringBuilder sb = new StringBuilder();
        sb.append("Faction Win Percent:").append('\n');
        factionGameCount.keySet().stream()
                .map(faction -> {
                    double winCount = factionWinCount.getOrDefault(faction, 0);
                    double gameCount = factionGameCount.getOrDefault(faction, 0);
                    return Map.entry(faction, gameCount == 0 ? 0.0 : 100 * winCount / gameCount);
                })
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .forEach(entry -> {
                    FactionModel factionModel = Mapper.getFaction(entry.getKey());
                    String factionName =
                            factionModel != null ? factionModel.getFactionNameWithSourceEmoji() : entry.getKey();
                    String factionEmoji = FactionStatisticsHelper.getFactionEmoji(entry.getKey());
                    sb.append('`')
                            .append(StringUtils.leftPad(String.valueOf(Math.round(entry.getValue())), 4))
                            .append("%` (")
                            .append(factionGameCount.get(entry.getKey()))
                            .append(" games) ")
                            .append(factionEmoji)
                            .append(' ')
                            .append(factionName)
                            .append('\n');
                });

        MessageHelper.sendMessageToThread(
                (MessageChannelUnion) event.getMessageChannel(),
                Msg.of("stats.gameWinsWithOtherFactions.factionWinPercent"),
                Lang.of(event, null),
                sb.toString());
    }

    private static void getFactionWinPercent(
            Game game, Map<String, Integer> factionWinCount, Map<String, Integer> factionGameCount) {
        List<Player> winners = game.getWinners();
        if (winners.isEmpty()) {
            return;
        }

        for (Player winner : winners) {
            String winningFaction = winner.getFaction();

            FactionStatisticsHelper.incrementFactionsIntValue(factionWinCount, winningFaction);
            FactionStatisticsHelper.incrementFactionsIntValue(factionWinCount, "allWinners");
        }

        game.getRealAndEliminatedAndDummyPlayers()
                .forEach(player ->
                        FactionStatisticsHelper.incrementFactionsIntValue(factionGameCount, player.getFaction()));
    }
}
