package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

@UtilityClass
class LiquidationAcd2ButtonHandler {

    @ButtonHandler("resolveLiquidation")
    public static void resolveLiquidation(Player player, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (int reduce = 1; reduce <= 3; reduce++) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "liquidationReduce_" + reduce,
                    Msg.of("ac.liquidationAcd2.reduce.button")
                            .with("reduce", reduce)
                            .with("cost", reduce * 2),
                    player));
        }
        buttons.add(Buttons.cancelDeleteButtons(Lang.of(player)));
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.liquidationAcd2.choose")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player.getGame()),
                buttons);
    }

    @ButtonHandler("liquidationReduce_")
    public static void resolveLiquidationReduce(Player player, ButtonInteractionEvent event, String buttonID) {
        int reduce;
        try {
            reduce = Integer.parseInt(buttonID.replace("liquidationReduce_", ""));
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        ButtonHelper.deleteMessage(event);
        player.addSpentThing("liquidation" + reduce);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.liquidationAcd2.reduced")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("reduce", reduce)
                        .with("cost", reduce * 2)
                        .build(player.getGame()));
    }
}
