package ti4.service.statistics.game;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.statistics.StatisticsPipeline;

@UtilityClass
public class GameStatisticsService {

    public static void queueReply(SlashCommandInteractionEvent event) {
        String statisticToShow = event.getOption(Constants.GAME_STATISTIC, null, OptionMapping::getAsString);
        GameStatTypes statType = GameStatTypes.fromString(statisticToShow);
        if (statType == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.gameStatistics.couldNotDetermineStatType"),
                                    Lang.of(event, null),
                                    null));
            return;
        }
        StatisticsPipeline.queue(event, () -> getGameStatistics(event, statType));
    }

    private void getGameStatistics(SlashCommandInteractionEvent event, GameStatTypes statType) {
        try {
            switch (statType) {
                case UNLEASH_THE_NAMES -> AllNamesStatisticsService.sendAllNames(event);
                case HIGHEST_SPENDERS -> SpendToWinCorrelationStatisticsService.calculateSpendToWinCorrelation(event);
                case GAME_LENGTH -> GameLengthStatisticsService.showGameLengths(event, 3650);
                case GAME_LENGTH_4MO -> GameLengthStatisticsService.showGameLengths(event, 120);
                case FACTIONS_PLAYED -> MostPlayedFactionsStatisticsService.showMostPlayedFactions(event);
                case AVERAGE_TURNS -> FactionAverageTurnsInGameStatisticsService.averageTurnsInAGameByFaction(event);
                case COLOURS_PLAYED -> MostPlayerColorService.getMostPlayedColour(event);
                case FACTION_WINS -> MostWinningFactionsStatisticsService.getMostWinningFactions(event);
                case PHASE_TIMES -> RoundTimeStatisticsService.getRoundTimes(event);
                case SOS_SCORED -> VictoryPointsScoredStatisticsService.listScoredVictoryPoints(event);
                case FACTION_WIN_PERCENT -> FactionWinPercentStatisticsService.getFactionWinPercent(event);
                case FACTION_CUSTODIAN_PERCENT ->
                    FactionCustodianPercentStatisticsService.getFactionCustodianPercent(event);
                case FACTION_STYX_PERCENT -> FactionStyxPercentStatisticsService.getFactionStyxPercent(event);
                case FACTION_PERFORMANCE -> FactionPerformanceStatisticsService.showFactionPerformance(event);
                case COLOUR_WINS -> MostWinningColorStatisticsService.showMostWinningColor(event);
                case GAME_COUNT -> GameCountStatisticsService.getGameCount(event);
                case AVERAGE_MMR -> AverageGameMmrStatisticsService.showAverageGameMmr(event);
                case GAME_MODE_COUNT -> GameModeStatisticsService.showModeCounts(event);
                case WINNING_PATH -> WinningPathsStatisticsService.showWinningPaths(event);
                case SECRET_OBJECTIVE_WIN_CHANCE ->
                    SecretObjectiveWinChanceStatisticsService.showSecretObjectiveWinChance(event);
                case ENDING_ROUND_PHASE -> EndingRoundPhaseStatisticsService.showEndingRoundPhaseStatistics(event);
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
        } catch (Exception e) {
            BotLogger.error("Failed to process statistic: " + statType, e);
        }
    }
}
