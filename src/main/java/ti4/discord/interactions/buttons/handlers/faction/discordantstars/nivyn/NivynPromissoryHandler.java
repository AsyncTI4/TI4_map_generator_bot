package ti4.discord.interactions.buttons.handlers.faction.discordantstars.nivyn;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.message.MessageHelper;
import ti4.service.transaction.SendPromissoryService;

@UtilityClass
public class NivynPromissoryHandler {
    public static final String NOTE = "dspnnivy";

    public static void offer(Player player) {
        if (!player.hasPlayablePromissoryInHand(NOTE) || ignoresAnomalies(player)) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing()
                        + ", you may play _Nivyn Guidance_ to ignore anomaly effects during this tactical action.",
                List.of(
                        Buttons.green(player.factionButtonChecker() + "resolvePNPlay_" + NOTE, "Play Nivyn Guidance"),
                        Buttons.DECLINE_DELETE_BUTTONS));
    }

    public static boolean ignoresAnomalies(Player player) {
        return player != null && player.getPromissoryNotesInPlayArea().contains(NOTE);
    }

    public static void returnAtEndOfTacticalAction(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!ignoresAnomalies(player)) return;
        Player owner = game.getPNOwner(NOTE);
        if (owner == null || owner == player) return;
        SendPromissoryService.returnPromissoryFromPlayAreaToOwner(event, game, player, owner, NOTE);
    }
}
