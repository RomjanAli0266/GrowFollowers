
package com.growfollowers.analytics.service;

import com.growfollowers.analytics.repository.AnalyticsSnapshotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AnalyticsRetentionService {

    private static final Logger logger =
            LoggerFactory.getLogger(AnalyticsRetentionService.class);

    private final AnalyticsSnapshotRepository repository;

    @Value("${growfollowers.analytics.retention-days:365}")
    private int retentionDays;

    public AnalyticsRetentionService(
            AnalyticsSnapshotRepository repository
    ) {
        this.repository = repository;
    }

    public int deleteOldSnapshots() {

        LocalDateTime cutoffDate =
                LocalDateTime.now().minusDays(retentionDays);

        logger.info(
                "Deleting analytics snapshots older than {} days. Cutoff date: {}",
                retentionDays,
                cutoffDate
        );

        int deletedRecords =
                repository.deleteSnapshotsOlderThan(cutoffDate);

        logger.info(
                "Analytics retention completed. Deleted records: {}",
                deletedRecords
        );

        return deletedRecords;
    }
}
