package ti4.service.statistics.game;

import java.util.concurrent.atomic.AtomicInteger;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.statistics.GameStatisticsFilterer;
import ti4.executors.ExecutionLockType;
import ti4.game.persistence.ConsumeGameUtility;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
class GameCountStatisticsService {

    static void getGameCount(SlashCommandInteractionEvent event) {
        AtomicInteger count = new AtomicInteger();

        ConsumeGameUtility.consumeAllGames(
                GameStatisticsFilterer.getGamesFilter(event), game -> count.getAndIncrement(), ExecutionLockType.READ);

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.gameCountStatistics.gameCount")
                                        .with("count", String.valueOf(count.get())),
                                Lang.of(event, null),
                                null));
    }
}
