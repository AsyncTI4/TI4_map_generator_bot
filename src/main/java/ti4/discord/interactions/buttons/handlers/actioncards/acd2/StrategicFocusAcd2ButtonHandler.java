package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.thundersedge.TeHelperActionCards;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class StrategicFocusAcd2ButtonHandler {

    @ButtonHandler("resolveStrategicFocus")
    public static void resolveStrategicFocus(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = TeHelperActionCards.getReadiedStrategyCardSecondaryButtons(game, player);
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.strategicFocusAcd2.chooseSecondary")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }
}
