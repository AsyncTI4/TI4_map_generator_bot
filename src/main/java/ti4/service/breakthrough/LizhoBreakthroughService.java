package ti4.service.breakthrough;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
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
                target.getRepresentation()
                        + ", if you ended coexistence against the player with **Professional Intrigue**, you must discard one action card, if able.",
                List.of(
                        Buttons.red(target.factionButtonChecker() + "lizhoBtDiscard", "Discard AC"),
                        Buttons.gray("deleteButtons", "Cancel")));
    }

    @ButtonHandler("lizhoBtDiscard")
    public static void discard(ButtonInteractionEvent event, Player player) {
        if (player.getActionCards().isEmpty()) {
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "You have no action cards to discard.");
        } else {
            ActionCardHelper.sendACDiscardButtons(player);
        }
        ButtonHelper.deleteMessage(event);
    }
}
