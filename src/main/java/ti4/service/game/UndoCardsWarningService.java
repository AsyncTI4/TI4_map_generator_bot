package ti4.service.game;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;

@UtilityClass
public class UndoCardsWarningService {

    private static final int MAX_PENDING_REQUESTERS = 500;
    private static final Map<String, String> REQUESTERS = new ConcurrentHashMap<>();

    public static String registerRequester(String requesterId) {
        while (REQUESTERS.size() >= MAX_PENDING_REQUESTERS) {
            Iterator<String> tokens = REQUESTERS.keySet().iterator();
            if (!tokens.hasNext()) break;
            REQUESTERS.remove(tokens.next());
        }
        String token = UUID.randomUUID().toString().substring(0, 8);
        REQUESTERS.put(token, requesterId);
        return token;
    }

    public static boolean isRequester(String token, String requesterId) {
        return requesterId.equals(REQUESTERS.get(token));
    }

    public static String warning(String requester) {
        return "Undo requested by " + requester
                + ". This undo changes action cards or secret objectives, so a card that someone already saw would be "
                + "taken back. By table convention a turn that revealed a card is not undone. Only the player who requested "
                + "it can press the button, and only if the whole table agrees.";
    }

    public static Button confirmLatest(int targetUndoIndex, String token) {
        return Buttons.red("undoCardsConfirmLatest_" + targetUndoIndex + "_" + token, "Undo anyway");
    }

    public static Button confirmToSave(int targetUndoIndex, String token) {
        return Buttons.red("undoCardsConfirmSave_" + targetUndoIndex + "_" + token, "Undo anyway");
    }
}
