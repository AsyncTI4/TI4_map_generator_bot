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
                EnglishLeakReportCron.class, EnglishLeakReportCron::reportOnSchedule, 1, 1, TimeUnit.HOURS);
    }

    private static void reportOnSchedule() {
        if (!ActiveLeaseService.shouldCurrentProcessRunScheduledWork()) return;
        reportEnglishLeaks();
    }

    public static void reportEnglishLeaks() {
        EnglishLeakCounter.drainReport().ifPresent(BotLogger::error);
    }
}
