package ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament;

import lombok.experimental.UtilityClass;
import ti4.game.Player;
import ti4.message.MessageHelper;

@UtilityClass
public class ObsidianPromissoryHandler {

    private static final String MALEVOLENCY = "malevolency";

    public static void notifyMalevolencyReceived(Player receiver, String pnAlias) {
        if (!MALEVOLENCY.equals(pnAlias) || receiver.ownsPromissoryNote(MALEVOLENCY)) return;
        MessageHelper.sendMessageToChannel(
                receiver.getCardsInfoThread(),
                "## " + receiver.getRepresentationUnfogged() + ", you received _Malevolency_. At the end of the"
                        + " status phase, you will remove 1 command token from your fleet pool. At the end of one of"
                        + " your tactical actions, you may spend 1 influence to give it to one of your neighbors.");
    }
}
