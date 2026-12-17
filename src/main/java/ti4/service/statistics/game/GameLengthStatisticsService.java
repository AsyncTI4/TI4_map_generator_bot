package ti4.service.statistics.game;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.statistics.GameStatisticsFilterer;
import ti4.executors.ExecutionLockType;
import ti4.game.Game;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.helpers.Helper;
import ti4.helpers.SortHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class GameLengthStatisticsService {

    static void showGameLengths(SlashCommandInteractionEvent event, int pastDays) {
        AtomicInteger atomicNum = new AtomicInteger();
        AtomicInteger atomicTotal = new AtomicInteger();
        Map<String, Integer> endedGames = new HashMap<>();

        ConsumeGameUtility.consumeAllGames(
                GameStatisticsFilterer.getGamesFilter(event),
                game -> calculate(game, pastDays, atomicNum, atomicTotal, endedGames),
                ExecutionLockType.READ);

        int num = atomicNum.get();
        int total = atomicTotal.get();

        StringBuilder longMsg = new StringBuilder("The number of games that finished in the last " + pastDays
                + " days is " + num + ". They are listed below based on the number of days it took to complete\n");
        if (num != 0) {
            Map<String, Integer> sortedMapAsc = SortHelper.sortByValue(endedGames, false);
            int num2 = 0;
            for (Map.Entry<String, Integer> entry : sortedMapAsc.entrySet()) {
                num2++;
                longMsg.append(num2)
                        .append(". ")
                        .append(entry.getKey())
                        .append(": ")
                        .append(entry.getValue())
                        .append(" \n");
            }
            longMsg.append("\n The average completion time of these games is: ")
                    .append(total / num)
                    .append('\n');
        }
        MessageHelper.sendMessageToThread(
                (MessageChannelUnion) event.getMessageChannel(),
                Msg.of("common.gameLengthStatistics.gameLengths"),
                Lang.of(event, null),
                longMsg.toString());
    }

    private void calculate(
            Game game, int pastDays, AtomicInteger num, AtomicInteger total, Map<String, Integer> endedGames) {
        if (game.isHasEnded()
                && game.getWinner().isPresent()
                && game.getRealAndEliminatedPlayers().size() > 2
                && Helper.getDateDifference(
                                game.getEndedDateString(), Helper.getDateRepresentation(System.currentTimeMillis()))
                        < pastDays) {
            num.getAndIncrement();

            long creationDateTime = game.getCreationDateTime();
            long endedDateTime = game.getEndedDate();
            int daysPlayed =
                    (int) Duration.ofMillis(endedDateTime - creationDateTime).toDays();
            endedGames.put(
                    game.getName() + " (" + game.getRealAndEliminatedPlayers().size() + "p, " + game.getVp() + "pt)",
                    daysPlayed);
            total.addAndGet(daysPlayed);
        }
    }
}
