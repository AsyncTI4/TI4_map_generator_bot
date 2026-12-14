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
import ti4.game.persistence.ConsumeGameUtility;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.statistics.FactionStatisticsHelper;

@UtilityClass
class MostWinningFactionsStatisticsService {

    static void getMostWinningFactions(SlashCommandInteractionEvent event) {
        Map<String, Integer> factionToWinCount = new HashMap<>();

        ConsumeGameUtility.consumeAllGames(
                GameStatisticsFilterer.getGamesFilterForWonGame(event),
                game -> countFactionWins(game, factionToWinCount),
                ExecutionLockType.READ);

        StringBuilder sb = new StringBuilder();
        sb.append("Wins per Faction:").append('\n');
        factionToWinCount.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .forEach(entry -> {
                    FactionModel factionModel = Mapper.getFaction(entry.getKey());
                    String factionName =
                            factionModel != null ? factionModel.getFactionNameWithSourceEmoji() : entry.getKey();
                    String factionEmoji = FactionStatisticsHelper.getFactionEmoji(entry.getKey());
                    sb.append('`')
                            .append(StringUtils.leftPad(entry.getValue().toString(), 4))
                            .append("x` ")
                            .append(factionEmoji)
                            .append(' ')
                            .append(factionName)
                            .append('\n');
                });

        MessageHelper.sendMessageToThread(
                (MessageChannelUnion) event.getMessageChannel(),
                Msg.of("common.mostWinningFactionsStatistics.winsPerFaction"),
                Lang.of(event, null),
                sb.toString());
    }

    private void countFactionWins(Game game, Map<String, Integer> factionToWinCount) {
        game.getWinners()
                .forEach(player ->
                        FactionStatisticsHelper.incrementFactionsIntValue(factionToWinCount, player.getFaction()));
    }
}
