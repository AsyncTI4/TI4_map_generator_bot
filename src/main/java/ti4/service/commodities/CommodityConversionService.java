package ti4.service.commodities;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
public class CommodityConversionService {

    public static void convertAllComm(ButtonInteractionEvent event, Player player, Game game) {
        int commod = player.getCommodities();
        String message = Msg.of("planet.mallice.converted")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .with("count", commod)
                .with("before", player.getTg())
                .with("after", player.getTg() + commod)
                .build(game);
        player.setTg(player.getTg() + commod);
        player.setCommodities(0);
        if (!game.isFowMode() && event.getMessageChannel() != game.getMainGameChannel()) {
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), message);
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
        ButtonHelper.deleteMessage(event);
    }
}
