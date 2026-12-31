package ti4.helpers;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import ti4.logging.BotLogger;
import ti4.service.game.GameThreadNames;
import ti4.settings.GlobalSettings;

@UtilityClass
public class ThreadArchiveHelper {

    private static final int DEFAULT_MAX_THREAD_COUNT = 950;
    private static final int DEFAULT_CLOSE_COUNT = 25;
    private static final int COOLDOWN_MS = 30_000; // 30 seconds
    private static final Map<Long, Long> guildIdToLastCheckTimeMs = new ConcurrentHashMap<>();

    public static void checkThreadLimitAndArchive(Guild guild) {
        if (guild == null) return;

        long nowMs = System.currentTimeMillis();
        long lastCheck = guildIdToLastCheckTimeMs.getOrDefault(guild.getIdLong(), 0L);
        if (nowMs - lastCheck < COOLDOWN_MS) return;

        guildIdToLastCheckTimeMs.put(guild.getIdLong(), nowMs);

        guild.retrieveActiveThreads().queue(activeThreads -> {
            int maxThreadCount = GlobalSettings.getSetting(
                    GlobalSettings.ImplementedSettings.MAX_THREAD_COUNT.toString(),
                    Integer.class,
                    DEFAULT_MAX_THREAD_COUNT);
            long threadCount = activeThreads.size();
            if (threadCount < maxThreadCount) return;

            archiveOldThreads(guild.getName(), activeThreads);
        });
    }

    public static void archiveOldThreads(Guild guild, int numberToClose) {
        List<ThreadChannel> threads = guild.retrieveActiveThreads().complete();
        archiveOldThreads(guild.getName(), threads, numberToClose);
    }

    private static void archiveOldThreads(String guildName, List<ThreadChannel> threads) {
        int numberToClose = GlobalSettings.getSetting(
                GlobalSettings.ImplementedSettings.THREAD_AUTOCLOSE_COUNT.toString(),
                Integer.class,
                DEFAULT_CLOSE_COUNT);
        archiveOldThreads(guildName, threads, numberToClose);
    }

    private static void archiveOldThreads(String guildName, List<ThreadChannel> threads, int numberToClose) {
        // Sort by archive priority, then by latest message ID (oldest first)
        List<ThreadChannel> targets = threads.stream()
                .filter(c -> !c.isArchived())
                .sorted(Comparator.comparingInt(ThreadArchiveHelper::getArchivePriority)
                        .thenComparingLong(ThreadArchiveHelper::getSafeLatestMessageId))
                .limit(numberToClose)
                .toList();

        for (ThreadChannel thread : targets) {
            thread.getManager()
                    .setArchived(true)
                    .queue(null, e -> BotLogger.error("Failed to archive thread " + thread.getName(), e));
        }

        if (!targets.isEmpty()) {
            BotLogger.info("**" + guildName + "** Cleaned up " + targets.size() + " threads.");
        }
    }

    private static int getArchivePriority(ThreadChannel channel) {
        String name = channel.getName();
        // 1 = normal threads (neither bot-suffix nor cards-info), 2 = cards-info, 3 = bot-suffix
        if (GameThreadNames.isBotMap(name)) return 3;
        if (GameThreadNames.isCardsInfo(name)) return 2;
        if (name.toLowerCase().contains("admin")) return 2;
        return 1; // Archive first
    }

    private static long getSafeLatestMessageId(ThreadChannel channel) {
        // If no message exists, use the creation time (ID) as a fallback
        return channel.getLatestMessageIdLong() != 0 ? channel.getLatestMessageIdLong() : channel.getIdLong();
    }
}
