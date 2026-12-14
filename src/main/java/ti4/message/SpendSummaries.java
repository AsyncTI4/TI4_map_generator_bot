package ti4.message;

import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Message;
import ti4.game.Game;

@UtilityClass
public class SpendSummaries {

    static boolean shouldTag(@Nullable GameMessageType managedType, boolean sentAsOneMessage) {
        return managedType == GameMessageType.SPEND_SUMMARY && sentAsOneMessage;
    }

    static void tag(String gameName, Message message, long gameSaveTime) {
        GameMessageManager.replace(
                gameName,
                new GameMessage(message.getId(), GameMessageType.SPEND_SUMMARY, gameSaveTime, message.getId()));
    }

    public static void untag(Game game, Message message) {
        GameMessageManager.remove(game.getName(), message.getId());
    }

    public static boolean isSpendSummary(Game game, Message message) {
        return GameMessageManager.getOne(game.getName(), GameMessageType.SPEND_SUMMARY, message.getId())
                .isPresent();
    }
}
