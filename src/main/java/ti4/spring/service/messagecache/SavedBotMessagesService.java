package ti4.spring.service.messagecache;

import java.time.Duration;
import javax.annotation.Nullable;
import lombok.AllArgsConstructor;
import net.dv8tion.jda.api.entities.Message;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ti4.game.persistence.DatabasePersistenceGate;
import ti4.logging.BotLogger;
import ti4.spring.context.SpringContext;

@AllArgsConstructor
@Service
public class SavedBotMessagesService {

    private static final long RETENTION_MILLIS = Duration.ofHours(12).toMillis();

    private static final String SUS_COMMAND_LOG_MARKER = "```sus";

    private final BotDiscordMessageEntityRepository botDiscordMessageEntityRepository;

    public void cache(Message message) {
        if (message == null || !hasSusCommandLogMarker(message)) return;
        store(message);
    }

    public void cacheImportant(Message message) {
        if (message == null) return;
        store(message);
    }

    private void store(Message message) {
        if (DatabasePersistenceGate.isDisabled()) return;
        if (!isRecentBotMessage(message)) return;

        long createdAtEpochMillis = message.getTimeCreated().toInstant().toEpochMilli();
        var record = new BotDiscordMessageEntity(message.getIdLong(), message.getContentRaw(), createdAtEpochMillis);
        botDiscordMessageEntityRepository.save(record);
    }

    public boolean isImportantMessage(Message message) {
        if (!isRecentBotMessage(message)) return false;
        return hasSusCommandLogMarker(message) || isCached(message.getIdLong());
    }

    private boolean isCached(long messageId) {
        if (DatabasePersistenceGate.isDisabled()) return false;
        return botDiscordMessageEntityRepository.existsById(messageId);
    }

    private static boolean isRecentBotMessage(Message message) {
        if (message == null || message.isEphemeral() || !message.getAuthor().isBot()) return false;

        long cutoff = System.currentTimeMillis() - RETENTION_MILLIS;
        return message.getTimeCreated().toInstant().toEpochMilli() >= cutoff;
    }

    private static boolean hasSusCommandLogMarker(Message message) {
        return message.getContentRaw().contains(SUS_COMMAND_LOG_MARKER);
    }

    @Nullable
    public String getContent(long messageId) {
        if (DatabasePersistenceGate.isDisabled()) return null;
        return botDiscordMessageEntityRepository
                .findById(messageId)
                .map(BotDiscordMessageEntity::getContent)
                .orElse(null);
    }

    @Scheduled(cron = "0 */30 * * * *")
    @Transactional
    public void removeExpiredMessages() {
        if (DatabasePersistenceGate.isDisabled()) {
            BotLogger.info("Skipping bot message cache cleanup because database maintenance mode is active.");
            return;
        }
        long cutoff = System.currentTimeMillis() - RETENTION_MILLIS;
        long deletedRowCount = botDiscordMessageEntityRepository.deleteByCreatedAtEpochMillisLessThan(cutoff);
        BotLogger.info("Deleted " + deletedRowCount + " rows from the `bot_discord_message` table.");
    }

    public void remove(long messageId) {
        if (DatabasePersistenceGate.isDisabled()) return;
        botDiscordMessageEntityRepository.deleteById(messageId);
    }

    public static SavedBotMessagesService getBean() {
        return SpringContext.getBean(SavedBotMessagesService.class);
    }
}
