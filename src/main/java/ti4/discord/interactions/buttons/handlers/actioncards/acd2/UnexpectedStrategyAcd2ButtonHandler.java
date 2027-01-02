package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class UnexpectedStrategyAcd2ButtonHandler {

    @ButtonHandler("resolveUnexpectedStrategy")
    public static void resolveUnexpectedStrategy(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = ButtonHelper.getButtonsToRemoveYourCC(player, game, event, "unexpectedstrategy");
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.unexpectedStrategyAcd2.noTokens")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.unexpectedStrategyAcd2.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }
}
