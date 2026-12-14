package ti4.service.statistics.player;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.statistics.PlayerStatTypes;
import ti4.service.statistics.StatisticsPipeline;

@UtilityClass
public class PlayerStatisticsService {

    public static void queueReply(SlashCommandInteractionEvent event) {
        String statisticToShow = event.getOption(Constants.PLAYER_STATISTIC, null, OptionMapping::getAsString);
        PlayerStatTypes statType = PlayerStatTypes.fromString(statisticToShow);
        if (statType == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.playerStatistics.unknownStatistic")
                                            .with("statisticToShow", String.valueOf(statisticToShow)),
                                    Lang.of(event, null),
                                    null));
            return;
        }
        StatisticsPipeline.queue(event, () -> getPlayerStatistics(event, statType));
    }

    private void getPlayerStatistics(SlashCommandInteractionEvent event, PlayerStatTypes statType) {
        switch (statType) {
            case PLAYER_WIN_PERCENT -> PlayerWinPercentStatisticsService.showPlayerWinPercent(event);
            case PLAYER_WIN_PERFORMANCE -> PlayerExpectedWinDeltaStatisticsService.showPlayerExpectedWinDelta(event);
            case PLAYER_GAME_COUNT -> PlayerGameCountStatisticsService.showPlayerGameCount(event);
            case PLAYER_AVERAGE_OPPONENT_MMR ->
                PlayerAverageOpponentMmrStatisticsService.showPlayerAverageOpponentMmr(event);
            default ->
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.gameStatistics.unknownStatistic")
                                                .with("statType", String.valueOf(statType)),
                                        Lang.of(event, null),
                                        null));
        }
    }
}
