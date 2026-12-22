package ti4.discord.interactions.buttons.handlers.map;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.map.SystemPickerService;

@UtilityClass
class RingSelectionButtonHandler {

    @ButtonHandler("ring_")
    public static void ring(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        List<Button> ringButtons = ButtonHelper.getTileInARing(player, game, buttonID);
        SystemPickerService.dropUnknownSystems(ringButtons, player, game);
        String num = buttonID.replace("ring_", "");
        Msg prompt = Msg.of("fow.fOWPlus.chooseSystemWishActivate");
        if (!"corners".equalsIgnoreCase(num)) {
            // TODO: reads only the first digit, so rings 10+ skip the left/right message (SystemPickerService fixes
            // this for fog)
            int ring = Integer.parseInt(num.charAt(0) + "");
            if (ring > 4 && !num.contains("left") && !num.contains("right")) {
                prompt = Msg.of("tactical.activate.chooseHalf");
            }
        }

        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), prompt.build(game), ringButtons);
        ButtonHelper.deleteMessage(event);
    }
}
