package ti4.service.breakthrough;

import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

public class KyroBreakthroughService {
    @ButtonHandler("kyroBtDiscard")
    public static void discard(ButtonInteractionEvent event, Player player) {
        if (!player.hasUnlockedBreakthrough("kyrobt") || player.getActionCards().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    "You need _Strain Dispersal_ and an action card in hand to use this effect.");
            return;
        }
        ActionCardHelper.sendACDiscardButtons(player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " is using _Strain Dispersal_ to discard an action card to ignore any 1 prerequisite on the recently researched technology.");
        ButtonHelper.deleteTheOneButton(event);
    }

    public static void sendCombatReminder(Player player, Player opponent) {
        if (!player.hasUnlockedBreakthrough("kyrobt") || opponent == player) return;
        long count = opponent.getTechs().stream()
                .filter(tech -> !player.getTechs().contains(tech))
                .count();
        List<Button> buttons = List.of(
                Buttons.blue(
                        player.factionButtonChecker() + "gainComms_1_stay", "Gain 1 Commodity", FactionEmojis.kyro),
                Buttons.green(
                        player.factionButtonChecker() + "convertComms_1_stay",
                        "Convert 1 Commodity",
                        FactionEmojis.kyro),
                Buttons.DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation() + ", your opponent has " + count
                        + " technologies you do not own. If you **WIN** this combat, You may gain 1 commodity or convert 1 commodity to a trade good for each of those technologies.",
                buttons);
    }
}
