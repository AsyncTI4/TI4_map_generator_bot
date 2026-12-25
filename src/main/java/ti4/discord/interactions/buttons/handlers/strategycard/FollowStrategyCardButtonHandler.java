package ti4.discord.interactions.buttons.handlers.strategycard;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.strategycard.StrategyCardCompletionService;

@UtilityClass
class FollowStrategyCardButtonHandler {

    @ButtonHandler("requestAllFollow_")
    public static void requestAllFollow(ButtonInteractionEvent event, Game game, String buttonID) {
        int sc = NumberUtils.toInt(StringUtils.substringAfter(buttonID, "requestAllFollow_"));
        if (StrategyCardCompletionService.hasEveryoneFollowed(game, sc)) {
            event.getMessage()
                    .reply(Msg.of("common.allReacted").build(game))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        StrategyCardCompletionService.pausePingsUntilAllReact(game, sc);
        event.getMessage()
                .reply(Msg.of("scs.follow.pause")
                        .with("ping", MegagameGroupService.pingForSc(game, sc))
                        .build(game))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
