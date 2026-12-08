package ti4.service.transaction;

import lombok.experimental.UtilityClass;
import ti4.game.Game;
import ti4.game.Player;

@UtilityClass
public class HubrisAllianceRule {

    private static final String HUBRIS = "hubris";
    private static final String ALLIANCE_SUFFIX = "_an";

    // TODO: normal games only hide the Alliance button; a send by other paths (e.g. /send_pn) still reaches a
    //  Hubris holder. Drop the fog check to enforce it there too.
    public static boolean refuses(Player receiver, String promissoryNoteId) {
        return receiver.getGame().isFowMode() && forbids(receiver, promissoryNoteId);
    }

    public static boolean hidesFromSender(Game game, Player receiver, String promissoryNoteId) {
        return !game.isFowMode() && forbids(receiver, promissoryNoteId);
    }

    private static boolean forbids(Player receiver, String promissoryNoteId) {
        return receiver.hasAbility(HUBRIS) && promissoryNoteId.endsWith(ALLIANCE_SUFFIX);
    }

    public static String refusal(Player sender, Player receiver) {
        return sender.getRepresentation() + ", " + receiver.getColorIfCanSeeStats(sender)
                + " cannot receive this _Alliance_ promissory note, so it stays with you. Please choose another.";
    }
}
