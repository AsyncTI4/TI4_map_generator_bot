package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class RetiredPredictionButtonHandler {

    @ButtonHandler(value = "resolvePublicOutrage", save = false)
    @ButtonHandler(value = "resolveSettlements", save = false)
    static void closeRetiredPredictionButton(ButtonInteractionEvent event, Game game) {
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("ac.play.retiredPrediction"), game);
    }
}
