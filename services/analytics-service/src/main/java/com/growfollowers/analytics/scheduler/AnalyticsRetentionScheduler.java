
package com.growfollowers.analytics.scheduler;

import com.growfollowers.analytics.service.AnalyticsRetentionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AnalyticsRetentionScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(AnalyticsRetentionScheduler.class);

    private final AnalyticsRetentionService retentionService;

    public AnalyticsRetentionScheduler(
            AnalyticsRetentionService retentionService
    ) {
        this.retentionService = retentionService;
    }

    @Scheduled(
            cron = "${growfollowers.analytics.retention.cron:0 0 2 * * *}"
    )
    public void runRetentionCleanup() {

        logger.info("Starting analytics retention cleanup...");

        try {
            int deletedRecords = retentionService.deleteOldSnapshots();

            logger.info(
                    "Analytics retention cleanup completed successfully. Deleted records: {}",
                    deletedRecords
            );

        } catch (Exception exception) {

            logger.error(
                    "Analytics retention cleanup failed.",
                    exception
            );
        }
    }
}
