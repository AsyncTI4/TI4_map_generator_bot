package ti4.discord.interactions.buttons.handlers.phases;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.service.turn.StartTurnService;
import ti4.service.turn.TurnMessages;

@UtilityClass
class DoAnotherActionButtonHandler {

    @ButtonHandler("doAnotherAction")
    @ButtonHandler("finishComponentAction")
    public static void doAnotherAction(ButtonInteractionEvent event, Player player, Game game) {
        List<Button> systemButtons = StartTurnService.getStartOfTurnButtons(player, game, true, event);
        TurnMessages.sendEndTurnPrompt(
                event.getMessageChannel(), player, TurnMessages.endTurnPromptAnotherAction(), systemButtons);
        ButtonHelper.deleteMessage(event);
    }
}
