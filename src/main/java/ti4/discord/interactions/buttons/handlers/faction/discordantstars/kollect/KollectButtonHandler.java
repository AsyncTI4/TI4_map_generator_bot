package ti4.discord.interactions.buttons.handlers.faction.discordantstars.kollect;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

@UtilityClass
class KollectButtonHandler {

    @ButtonHandler("shroudOfLithStart")
    public static void shroudOfLithStart(ButtonInteractionEvent event, Player player, Game game) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.kollect.selectUp2ShipsAnd"), Lang.of(game), game),
                ButtonHelperFactionSpecific.getKolleccReleaseButtons(player, game));
    }
}
