package com.growfollowers.analytics.scheduler;

import com.growfollowers.analytics.dto.SocialAccountResponse;
import com.growfollowers.analytics.dto.SocialMetrics;
import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.provider.SocialMetricsProvider;
import com.growfollowers.analytics.service.ScheduledAnalyticsService;
import com.growfollowers.analytics.service.AnalyticsSnapshotService;
import com.growfollowers.analytics.repository.AnalyticsSnapshotRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
@ConditionalOnProperty(
        name = "growfollowers.analytics.scheduler.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class AnalyticsScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(AnalyticsScheduler.class);

    private final ScheduledAnalyticsService scheduledAnalyticsService;
    private final SocialMetricsProvider socialMetricsProvider;
    private final AnalyticsSnapshotService analyticsSnapshotService;
    private final AnalyticsSnapshotRepository analyticsSnapshotRepository;

    public AnalyticsScheduler(
            ScheduledAnalyticsService scheduledAnalyticsService,
            SocialMetricsProvider socialMetricsProvider,
            AnalyticsSnapshotService analyticsSnapshotService,
            AnalyticsSnapshotRepository analyticsSnapshotRepository
    ) {
        this.scheduledAnalyticsService = scheduledAnalyticsService;
        this.socialMetricsProvider = socialMetricsProvider;
        this.analyticsSnapshotService = analyticsSnapshotService;
        this.analyticsSnapshotRepository = analyticsSnapshotRepository;
    }

    @Scheduled(
            fixedRateString =
                    "${growfollowers.analytics.scheduler.fixed-rate:60000}"
    )
    public void runScheduledAnalytics() {

        logger.info(
                "Scheduled analytics task started at: {}",
                LocalDateTime.now()
        );

        int processedAccounts = 0;
        int savedSnapshots = 0;
        int skippedSnapshots = 0;

        try {
            List<SocialAccountResponse> accounts =
                    scheduledAnalyticsService.getConnectedAccounts();

            for (SocialAccountResponse account : accounts) {

                try {
                    Long userId = account.getUserId();
                    Long accountId = account.getId();
                    String platform = account.getPlatform();

                    logger.info(
                            "Processing accountId={}, userId={}, platform={}",
                            accountId,
                            userId,
                            platform
                    );

                    processedAccounts++;

                    SocialMetrics metrics =
                            socialMetricsProvider.fetchMetrics(
                                    userId,
                                    accountId,
                                    platform
                            );

                    if (metrics == null) {
                        logger.warn(
                                "No metrics returned for accountId={}",
                                accountId
                        );
                        continue;
                    }

                    Optional<AnalyticsSnapshot> latestSnapshot =
                            analyticsSnapshotRepository
                                    .findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                                            userId,
                                            accountId
                                    );

                    if (latestSnapshot.isPresent()
                            && isMetricsUnchanged(
                            latestSnapshot.get(),
                            metrics
                    )
                            && Duration.between(
                            latestSnapshot.get().getRecordedAt(),
                            LocalDateTime.now()
                    ).toHours() < 24) {
                        skippedSnapshots++;

                        logger.info(
                                "Skipping duplicate snapshot for accountId={}. Metrics unchanged.",
                                accountId
                        );

                        continue;
                    }

                    analyticsSnapshotService.saveScheduledSnapshot(
                            userId,
                            accountId,
                            platform,
                            metrics
                    );

                    savedSnapshots++;

                    logger.info(
                            "Snapshot saved successfully for accountId={}",
                            accountId
                    );

                } catch (Exception exception) {
                    logger.error(
                            "Failed processing accountId={}",
                            account.getId(),
                            exception
                    );
                }
            }

            logger.info(
                    "Scheduled analytics completed. Users: {}, Accounts: {}, Snapshots saved: {}, Snapshots skipped: {}",
                    accounts.stream()
                            .map(SocialAccountResponse::getUserId)
                            .distinct()
                            .count(),
                    processedAccounts,
                    savedSnapshots,
                    skippedSnapshots
            );

        } catch (Exception exception) {
            logger.error(
                    "Scheduled analytics task failed",
                    exception
            );
        }
    }

    private boolean isMetricsUnchanged(
            AnalyticsSnapshot previous,
            SocialMetrics current
    ) {

        return equal(previous.getFollowers(), current.getFollowers())
                && equal(previous.getFollowing(), current.getFollowing())
                && equal(previous.getTotalPosts(), current.getTotalPosts())
                && equal(previous.getTotalLikes(), current.getTotalLikes())
                && equal(previous.getTotalComments(), current.getTotalComments())
                && equal(previous.getTotalShares(), current.getTotalShares())
                && equal(previous.getTotalViews(), current.getTotalViews());
    }

    private boolean equal(Long previous, Long current) {
        return java.util.Objects.equals(previous, current);
    }
}
