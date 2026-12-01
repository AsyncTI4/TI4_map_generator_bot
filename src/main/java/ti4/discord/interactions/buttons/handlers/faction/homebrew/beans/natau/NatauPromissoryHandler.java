package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.service.transaction.SendPromissoryService;

@UtilityClass
public class NatauPromissoryHandler {
    private static final String RUPTURE = "bepnnatau";

    public static void offerRupture(Game game, Player player) {
        if (!player.hasPlayablePromissoryInHand(RUPTURE)) {
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ", you may play _Rupture_ to ignore anomaly effects for this tactical action.",
                List.of(Buttons.green("resolvePNPlay_" + RUPTURE, "Play Rupture"), Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static boolean ignoresAnomalies(Player player) {
        return player.getPromissoryNotesInPlayArea().contains(RUPTURE);
    }

    public static void returnRupture(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!ignoresAnomalies(player)) {
            return;
        }
        Player owner = game.getPNOwner(RUPTURE);
        if (owner == null || owner == player) {
            return;
        }
        SendPromissoryService.returnPromissoryFromPlayAreaToOwner(event, game, player, owner, RUPTURE);
    }
}
