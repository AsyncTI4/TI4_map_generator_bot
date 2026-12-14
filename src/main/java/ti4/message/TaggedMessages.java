package ti4.message;

import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Message;
import ti4.game.Game;

@UtilityClass
public class TaggedMessages {

    public static Set<String> taggedIds(String gameName, GameMessageType type) {
        return GameMessageManager.getAll(gameName, type).stream()
                .map(GameMessage::messageId)
                .collect(Collectors.toUnmodifiableSet());
    }

    public static Predicate<Message> taggedOr(Set<String> taggedIds, Predicate<Message> legacyMatch) {
        return message -> taggedIds.contains(message.getId()) || legacyMatch.test(message);
    }

    public static void tag(Game game, GameMessageType type, @Nullable String key, Message message) {
        GameMessageManager.replace(
                game.getName(), new GameMessage(message.getId(), type, game.getLastModifiedDate(), key));
    }

    public static void untag(Game game, Message message) {
        GameMessageManager.remove(game.getName(), message.getId());
    }
}
