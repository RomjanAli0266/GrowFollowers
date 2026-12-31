package com.growfollowers.analytics.scheduler;

import com.growfollowers.analytics.dto.SocialAccountResponse;
import com.growfollowers.analytics.dto.SocialMetrics;
import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.provider.SocialMetricsProvider;
import com.growfollowers.analytics.repository.AnalyticsSnapshotRepository;
import com.growfollowers.analytics.service.GoalNotificationService;
import com.growfollowers.analytics.service.ScheduledAnalyticsService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Component
@ConditionalOnProperty(
        name = "growfollowers.analytics.scheduler.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class AnalyticsScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(AnalyticsScheduler.class);

    private static final String LIVE_API_SOURCE = "LIVE_API";

    private final ScheduledAnalyticsService scheduledAnalyticsService;
    private final SocialMetricsProvider socialMetricsProvider;
    private final AnalyticsSnapshotRepository analyticsSnapshotRepository;
    private final GoalNotificationService goalNotificationService;

    @Value("${growfollowers.analytics.scheduler.snapshot-interval-minutes:1440}")
    private long snapshotIntervalMinutes;

    public AnalyticsScheduler(
            ScheduledAnalyticsService scheduledAnalyticsService,
            SocialMetricsProvider socialMetricsProvider,
            AnalyticsSnapshotRepository analyticsSnapshotRepository,
            GoalNotificationService goalNotificationService
    ) {
        this.scheduledAnalyticsService = scheduledAnalyticsService;
        this.socialMetricsProvider = socialMetricsProvider;
        this.analyticsSnapshotRepository = analyticsSnapshotRepository;
        this.goalNotificationService = goalNotificationService;
    }

    @Scheduled(
            fixedRateString =
                    "${growfollowers.analytics.scheduler.fixed-rate:300000}"
    )
    public void collectAnalytics() {

        logger.info("Starting scheduled analytics collection");

        try {
            List<SocialAccountResponse> accounts =
                    scheduledAnalyticsService.getConnectedAccounts();

            if (accounts == null || accounts.isEmpty()) {
                logger.info("No connected social accounts found");
                return;
            }

            for (SocialAccountResponse account : accounts) {
                processAccount(account);
            }

        } catch (Exception exception) {
            logger.error(
                    "Scheduled analytics collection failed",
                    exception
            );
        }
    }

    private void processAccount(SocialAccountResponse account) {

        if (account == null
                || account.getUserId() == null
                || account.getId() == null
                || account.getPlatform() == null) {

            logger.warn("Skipping invalid social account");
            return;
        }

        try {
            Long userId = account.getUserId();
            Long accountId = account.getId();
            String platform = account.getPlatform();

            SocialMetrics metrics =
                    socialMetricsProvider.fetchMetrics(
                            userId,
                            accountId,
                            platform
                    );

            if (metrics == null || !hasMetrics(metrics)) {
                logger.warn(
                        "No metrics returned for accountId={}, platform={}. Skipping snapshot.",
                        accountId,
                        platform
                );
                return;
            }

            var latestSnapshot =
                    analyticsSnapshotRepository
                            .findFirstByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                                    userId,
                                    accountId
                            );

            AnalyticsSnapshot previous = latestSnapshot.orElse(null);

            var latestLiveSnapshot =
                    analyticsSnapshotRepository
                            .findFirstByUserIdAndSocialAccountIdAndSourceOrderByRecordedAtDesc(
                                    userId,
                                    accountId,
                                    LIVE_API_SOURCE
                            );

            Long currentFollowers = metrics.getFollowers();

            if (currentFollowers == null) {
                currentFollowers = latestLiveSnapshot
                        .map(AnalyticsSnapshot::getFollowers)
                        .orElse(null);
            }

            // Check goal completion even when no new snapshot is required.
            goalNotificationService.checkCompletedGoals(
                    userId,
                    accountId,
                    currentFollowers
            );

            goalNotificationService.checkFollowerMilestones(
                    userId,
                    accountId,
                    currentFollowers
            );

            boolean previousIsLive =
                    previous != null
                            && LIVE_API_SOURCE.equals(previous.getSource());

            if (previousIsLive) {

                boolean unchanged =
                        metricsUnchanged(previous, metrics);

                boolean recentlyRecorded =
                        previous.getRecordedAt() != null
                                && previous.getRecordedAt().isAfter(
                                LocalDateTime.now().minusMinutes(
                                        snapshotIntervalMinutes
                                )
                        );

                if (unchanged && recentlyRecorded) {
                    logger.info(
                            "Live metrics unchanged for accountId={}. " +
                                    "Skipping snapshot. Next snapshot eligible after {} minutes.",
                            accountId,
                            snapshotIntervalMinutes
                    );
                    return;
                }
            } else if (previous != null) {
                logger.info(
                        "Previous snapshot for accountId={} is not verified live data. Saving a new live snapshot.",
                        accountId
                );
            }

            AnalyticsSnapshot snapshot = new AnalyticsSnapshot(
                    userId,
                    accountId,
                    platform,
                    resolveMetric(
                            metrics.getFollowers(),
                            previousIsLive ? previous.getFollowers() : null
                    ),
                    resolveMetric(
                            metrics.getFollowing(),
                            previousIsLive ? previous.getFollowing() : null
                    ),
                    resolveMetric(
                            metrics.getTotalPosts(),
                            previousIsLive ? previous.getTotalPosts() : null
                    ),
                    resolveMetric(
                            metrics.getTotalLikes(),
                            previousIsLive ? previous.getTotalLikes() : null
                    ),
                    resolveMetric(
                            metrics.getTotalComments(),
                            previousIsLive ? previous.getTotalComments() : null
                    ),
                    resolveMetric(
                            metrics.getTotalShares(),
                            previousIsLive ? previous.getTotalShares() : null
                    ),

                    resolveMetric(
                            metrics.getTotalEngagements(),
                            previousIsLive ? previous.getTotalEngagements() : null
                    ),

                    resolveMetric(
                            metrics.getTotalViews(),
                            previousIsLive ? previous.getTotalViews() : null
                    ),
                    resolveMetric(
                            metrics.getReach(),
                            previousIsLive ? previous.getTotalReach() : null
                    )
            );

            snapshot.setSource(LIVE_API_SOURCE);

            analyticsSnapshotRepository.save(snapshot);

            logger.info(
                    "Live API snapshot saved successfully for accountId={}, platform={}",
                    accountId,
                    platform
            );

        } catch (Exception exception) {
            logger.error(
                    "Failed to process analytics for accountId={}",
                    account.getId(),
                    exception
            );
        }
    }

    private Long resolveMetric(Long current, Long previous) {
        return current != null ? current : previous;
    }

    private boolean hasMetrics(SocialMetrics metrics) {
        return metrics.getFollowers() != null
                || metrics.getFollowing() != null
                || metrics.getTotalPosts() != null
                || metrics.getTotalLikes() != null
                || metrics.getTotalComments() != null
                || metrics.getTotalShares() != null
                || metrics.getTotalEngagements() != null
                || metrics.getTotalViews() != null
                || metrics.getReach() != null;
    }

    private boolean metricsUnchanged(
            AnalyticsSnapshot previous,
            SocialMetrics current
    ) {
        return (current.getFollowers() == null
                || Objects.equals(previous.getFollowers(), current.getFollowers()))
                && (current.getFollowing() == null
                || Objects.equals(previous.getFollowing(), current.getFollowing()))
                && (current.getTotalPosts() == null
                || Objects.equals(previous.getTotalPosts(), current.getTotalPosts()))
                && (current.getTotalLikes() == null
                || Objects.equals(previous.getTotalLikes(), current.getTotalLikes()))
                && (current.getTotalComments() == null
                || Objects.equals(previous.getTotalComments(), current.getTotalComments()))
                && (current.getTotalShares() == null
                || Objects.equals(previous.getTotalShares(), current.getTotalShares()))
                && (current.getTotalEngagements() == null
                || Objects.equals(previous.getTotalEngagements(), current.getTotalEngagements()))
                && (current.getTotalViews() == null
                || Objects.equals(previous.getTotalViews(), current.getTotalViews()))
                && (current.getReach() == null
                || Objects.equals(previous.getTotalReach(), current.getReach()));
    }
}