package ti4.service.breakthrough;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

public final class LizhoBreakthroughService {
    private LizhoBreakthroughService() {}

    public static void offerDiscardOnEngage(Player first, Player second) {
        if (first.hasUnlockedBreakthrough("lizhobt") && second.isRealPlayer()) offerDiscard(second);
        if (second.hasUnlockedBreakthrough("lizhobt") && first.isRealPlayer()) offerDiscard(first);
    }

    private static void offerDiscard(Player target) {
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCorrectChannel(),
                Msg.of("homebrew.professionalIntrigue.discard")
                        .withPlayer(target)
                        .build(target),
                List.of(
                        Buttons.red(
                                target.factionButtonChecker() + "lizhoBtDiscard",
                                Msg.of("common.discardActionCard.button"),
                                target),
                        Buttons.cancel(Lang.of(target))));
    }

    @ButtonHandler("lizhoBtDiscard")
    public static void discard(ButtonInteractionEvent event, Player player) {
        if (player.getActionCards().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("homebrew.professionalIntrigue.noCards").build(player));
        } else {
            ActionCardHelper.sendACDiscardButtons(player);
        }
        ButtonHelper.deleteMessage(event);
    }
}
