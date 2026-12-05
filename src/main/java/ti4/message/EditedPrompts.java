package ti4.message;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Message;
import ti4.game.Game;

@UtilityClass
public class EditedPrompts {

    public static boolean wasEdited(Game game, Message message) {
        return GameMessageManager.getOne(game.getName(), GameMessageType.EDITED_PROMPT, message.getId())
                .isPresent();
    }

    public static void markEdited(Game game, Message message) {
        TaggedMessages.tag(game, GameMessageType.EDITED_PROMPT, message.getId(), message);
    }
}
