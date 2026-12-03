package ti4.service.objectives;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.apache.commons.lang3.function.Consumers;
import ti4.game.Game;
import ti4.logging.BotLogger;
import ti4.message.GameMessageManager;
import ti4.message.GameMessageType;
import ti4.message.TaggedMessages;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;

@UtilityClass
public class PinnedObjectiveMessages {

    public static Consumer<Message> pinAndRemember(Game game, String... objectiveKeys) {
        List<String> keys = List.of(objectiveKeys);
        return message -> {
            message.pin().queue(Consumers.nop(), BotLogger::catchRestError);
            remember(game, message, keys);
        };
    }

    private static void remember(Game game, Message message, Collection<String> objectiveKeys) {
        for (String objectiveKey : objectiveKeys) {
            if (objectiveKey != null) {
                TaggedMessages.tag(game, GameMessageType.PUBLIC_OBJECTIVE_PIN, objectiveKey, message);
            }
        }
    }

    public static void unpin(Game game, String objectiveKey) {
        String storedMessageId = GameMessageManager.remove(
                        game.getName(), GameMessageType.PUBLIC_OBJECTIVE_PIN, objectiveKey)
                .orElse(null);
        String legacyTitleFragment = legacyEmbedTitleFragment(objectiveKey);
        game.getActionsChannel()
                .retrievePinnedMessages()
                .queue(
                        pins -> pins.stream()
                                .map(pin -> pin.getMessage())
                                .filter(message -> isPinFor(
                                        message.getId(), embedTitles(message), storedMessageId, legacyTitleFragment))
                                .forEach(message -> message.unpin().queue(Consumers.nop(), BotLogger::catchRestError)),
                        BotLogger::catchRestError);
    }

    static boolean isPinFor(
            String messageId, List<String> embedTitles, @Nullable String storedMessageId, String legacyTitleFragment) {
        if (storedMessageId != null) {
            return storedMessageId.equals(messageId);
        }
        return legacyTitleMatches(embedTitles, legacyTitleFragment);
    }

    private static boolean legacyTitleMatches(List<String> embedTitles, String legacyTitleFragment) {
        return embedTitles.stream().anyMatch(title -> title.contains(legacyTitleFragment));
    }

    static String legacyEmbedTitleFragment(String objectiveKey) {
        PublicObjectiveModel publicObjective = Mapper.getPublicObjective(objectiveKey);
        String name = publicObjective == null ? objectiveKey : publicObjective.getName();
        return "__**" + name + "**__";
    }

    private static List<String> embedTitles(Message message) {
        return message.getEmbeds().stream()
                .map(MessageEmbed::getTitle)
                .filter(Objects::nonNull)
                .toList();
    }
}
