package ti4.cron;

import java.util.concurrent.TimeUnit;
import lombok.experimental.UtilityClass;
import ti4.i18n.leak.EnglishLeakCounter;
import ti4.logging.BotLogger;
import ti4.spring.service.deploy.ActiveLeaseService;

@UtilityClass
public class EnglishLeakReportCron {

    public static void register() {
        CronManager.schedulePeriodically(
                EnglishLeakReportCron.class, EnglishLeakReportCron::logEnglishLeaks, 6, 6, TimeUnit.HOURS);
    }

    private static void logEnglishLeaks() {
        if (!ActiveLeaseService.shouldCurrentProcessRunScheduledWork()) return;
        EnglishLeakCounter.drainReport().ifPresent(BotLogger::info);
    }
}
