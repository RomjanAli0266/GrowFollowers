package com.growfollowers.analytics.service;

import com.growfollowers.analytics.client.SocialAccountClient;
import com.growfollowers.analytics.dto.*;
import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.repository.AnalyticsSnapshotRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsSnapshotService {

    private final AnalyticsSnapshotRepository repository;
    private final SocialAccountClient socialAccountClient;

    public AnalyticsSnapshotService(
            AnalyticsSnapshotRepository repository,
            SocialAccountClient socialAccountClient) {

        this.repository = repository;
        this.socialAccountClient = socialAccountClient;
    }

    public AnalyticsSnapshot saveSnapshot(
            Long userId,
            String authorizationHeader,
            AnalyticsRequest request) {

        socialAccountClient.verifyAccountOwnership(
                request.getSocialAccountId(),
                authorizationHeader
        );

        AnalyticsSnapshot snapshot = new AnalyticsSnapshot(
                userId,
                request.getSocialAccountId(),
                request.getPlatform().trim().toUpperCase(),
                request.getFollowers(),
                request.getFollowing(),
                request.getTotalPosts(),
                request.getTotalLikes(),
                request.getTotalComments(),
                request.getTotalShares(),
                request.getTotalViews()
        );

        return repository.save(snapshot);
    }

    public AnalyticsSnapshot saveScheduledSnapshot(
            Long userId,
            Long socialAccountId,
            String platform,
            SocialMetrics metrics) {

        if (metrics == null) {
            throw new IllegalArgumentException(
                    "Social metrics cannot be null"
            );
        }

        AnalyticsSnapshot snapshot = new AnalyticsSnapshot(
                userId,
                socialAccountId,
                platform.trim().toUpperCase(),
                metrics.getFollowers(),
                metrics.getFollowing(),
                metrics.getTotalPosts(),
                metrics.getTotalLikes(),
                metrics.getTotalComments(),
                metrics.getTotalShares(),
                metrics.getTotalViews()
        );

        return repository.save(snapshot);
    }

    public List<AnalyticsSnapshot> getUserAnalytics(Long userId) {
        return repository.findByUserIdOrderByRecordedAtDesc(userId);
    }

    public List<AnalyticsSnapshot> getAccountAnalytics(
            Long userId,
            Long socialAccountId) {

        return repository
                .findByUserIdAndSocialAccountIdOrderByRecordedAtDesc(
                        userId,
                        socialAccountId
                );
    }

    public List<AnalyticsSnapshot> getPlatformAnalytics(
            Long userId,
            String platform) {

        return repository.findByUserIdAndPlatform(
                userId,
                platform.trim().toUpperCase()
        );
    }

    // Summary uses only the latest snapshot for each account.
    public AnalyticsSummaryResponse getAnalyticsSummary(Long userId) {

        List<AnalyticsSnapshot> snapshots =
                repository.findByUserIdOrderByRecordedAtDesc(userId);

        Map<Long, AnalyticsSnapshot> latestByAccount =
                new LinkedHashMap<>();

        for (AnalyticsSnapshot snapshot : snapshots) {
            latestByAccount.putIfAbsent(
                    snapshot.getSocialAccountId(),
                    snapshot
            );
        }

        long totalFollowers = 0;
        long totalFollowing = 0;
        long totalPosts = 0;
        long totalLikes = 0;
        long totalComments = 0;
        long totalShares = 0;
        long totalViews = 0;

        for (AnalyticsSnapshot snapshot : latestByAccount.values()) {
            totalFollowers += snapshot.getFollowers();
            totalFollowing += snapshot.getFollowing();
            totalPosts += snapshot.getTotalPosts();
            totalLikes += snapshot.getTotalLikes();
            totalComments += snapshot.getTotalComments();
            totalShares += snapshot.getTotalShares();
            totalViews += snapshot.getTotalViews();
        }

        return new AnalyticsSummaryResponse(
                totalFollowers,
                totalFollowing,
                totalPosts,
                totalLikes,
                totalComments,
                totalShares,
                totalViews,
                (long) latestByAccount.size()
        );
    }

    public List<AnalyticsSnapshot> getAccountAnalyticsHistory(
            Long userId,
            Long socialAccountId) {

        return repository
                .findByUserIdAndSocialAccountIdOrderByRecordedAtAsc(
                        userId,
                        socialAccountId
                );
    }

    public FollowerGrowthResponse getFollowerGrowth(
            Long userId,
            Long socialAccountId) {

        List<AnalyticsSnapshot> snapshots =
                repository
                        .findByUserIdAndSocialAccountIdOrderByRecordedAtAsc(
                                userId,
                                socialAccountId
                        );

        if (snapshots.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No analytics history found for this account"
            );
        }

        AnalyticsSnapshot latest =
                snapshots.get(snapshots.size() - 1);

        long currentFollowers = latest.getFollowers();

        long previousFollowers = snapshots.size() > 1
                ? snapshots.get(snapshots.size() - 2).getFollowers()
                : currentFollowers;

        long followerIncrease = currentFollowers - previousFollowers;

        double growthPercentage = previousFollowers == 0
                ? 0.0
                : (followerIncrease * 100.0) / previousFollowers;

        return new FollowerGrowthResponse(
                socialAccountId,
                previousFollowers,
                currentFollowers,
                followerIncrease,
                Math.round(growthPercentage * 100.0) / 100.0
        );
    }




    public List<PlatformComparisonResponse> getPlatformComparison(Long userId) {

        List<AnalyticsSnapshot> snapshots =
                repository.findByUserIdOrderByRecordedAtDesc(userId);

        Map<String, AnalyticsSnapshot> latestByPlatform =
                new LinkedHashMap<>();

        for (AnalyticsSnapshot snapshot : snapshots) {
            latestByPlatform.putIfAbsent(
                    snapshot.getPlatform(),
                    snapshot
            );
        }

        List<PlatformComparisonResponse> comparison = new ArrayList<>();

        for (AnalyticsSnapshot snapshot : latestByPlatform.values()) {
            comparison.add(new PlatformComparisonResponse(
                    snapshot.getPlatform(),
                    snapshot.getFollowers(),
                    snapshot.getFollowing(),
                    snapshot.getTotalPosts(),
                    snapshot.getTotalLikes(),
                    snapshot.getTotalComments(),
                    snapshot.getTotalShares(),
                    snapshot.getTotalViews(),
                    snapshot.getRecordedAt()
            ));
        }

        return comparison;
    }



    public AnalyticsDashboardResponse getAnalyticsDashboard(Long userId) {

        List<AnalyticsSnapshot> snapshots =
                repository.findByUserIdOrderByRecordedAtDesc(userId);

        Map<Long, AnalyticsSnapshot> latestByAccount =
                new LinkedHashMap<>();

        // Get latest snapshot for each social account
        for (AnalyticsSnapshot snapshot : snapshots) {
            latestByAccount.putIfAbsent(
                    snapshot.getSocialAccountId(),
                    snapshot
            );
        }

        long totalFollowers = 0;
        long totalLikes = 0;
        long totalViews = 0;

        String bestPlatform = null;
        long bestFollowers = 0;

        // Aggregate metrics by platform
        Map<String, long[]> platformStats = new LinkedHashMap<>();

        for (AnalyticsSnapshot snapshot : latestByAccount.values()) {

            totalFollowers += snapshot.getFollowers();
            totalLikes += snapshot.getTotalLikes();
            totalViews += snapshot.getTotalViews();

            if (bestPlatform == null ||
                    snapshot.getFollowers() > bestFollowers) {

                bestFollowers = snapshot.getFollowers();
                bestPlatform = snapshot.getPlatform();
            }

            long[] stats = platformStats.computeIfAbsent(
                    snapshot.getPlatform(),
                    key -> new long[4]
            );

            stats[0]++; // Account count
            stats[1] += snapshot.getFollowers();
            stats[2] += snapshot.getTotalLikes();
            stats[3] += snapshot.getTotalViews();
        }

        // Account-wise performance
        List<AccountPerformanceResponse> accountPerformances =
                latestByAccount.values().stream()
                        .map(snapshot -> new AccountPerformanceResponse(
                                snapshot.getSocialAccountId(),
                                snapshot.getPlatform(),
                                snapshot.getFollowers(),
                                snapshot.getTotalLikes(),
                                snapshot.getTotalViews(),
                                snapshot.getRecordedAt()
                        ))
                        .toList();

        // Platform-wise performance
        List<PlatformPerformanceResponse> platformPerformances =
                platformStats.entrySet().stream()
                        .map(entry -> new PlatformPerformanceResponse(
                                entry.getKey(),
                                platformStats.get(entry.getKey())[0],
                                platformStats.get(entry.getKey())[1],
                                platformStats.get(entry.getKey())[2],
                                platformStats.get(entry.getKey())[3]
                        ))
                        .toList();

        return new AnalyticsDashboardResponse(
                (long) latestByAccount.size(),
                totalFollowers,
                totalLikes,
                totalViews,
                bestPlatform,
                bestFollowers,
                accountPerformances,
                platformPerformances
        );
    }

    public List<AnalyticsSnapshot> getAnalyticsByDateRange(
            Long userId,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date must be before or equal to end date"
            );
        }

        return repository.findByUserIdAndRecordedAtBetweenOrderByRecordedAtAsc(
                userId,
                startDate,
                endDate
        );
    }

    public PeriodGrowthResponse getPeriodGrowth(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date must be before or equal to end date"
            );
        }

        List<AnalyticsSnapshot> snapshots =
                repository.findByUserIdAndSocialAccountIdOrderByRecordedAtAsc(
                        userId,
                        socialAccountId
                );

        List<AnalyticsSnapshot> periodSnapshots = snapshots.stream()
                .filter(snapshot ->
                        !snapshot.getRecordedAt().isBefore(startDate)
                                && !snapshot.getRecordedAt().isAfter(endDate))
                .toList();

        if (periodSnapshots.size() < 2) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "At least two snapshots are required for period growth calculation"
            );
        }

        AnalyticsSnapshot first = periodSnapshots.get(0);
        AnalyticsSnapshot last =
                periodSnapshots.get(periodSnapshots.size() - 1);

        long startingFollowers = first.getFollowers();
        long endingFollowers = last.getFollowers();

        long followerIncrease = endingFollowers - startingFollowers;

        double growthPercentage = startingFollowers == 0
                ? 0.0
                : (followerIncrease * 100.0) / startingFollowers;

        return new PeriodGrowthResponse(
                socialAccountId,
                last.getPlatform(),
                startDate,
                endDate,
                startingFollowers,
                endingFollowers,
                followerIncrease,
                Math.round(growthPercentage * 100.0) / 100.0
        );
    }

    public Page<AnalyticsTrendResponse> getAnalyticsTrends(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable
    ) {
        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date must be before or equal to end date"
            );
        }

        Page<AnalyticsSnapshot> snapshots =
                repository.findByUserIdAndSocialAccountIdAndRecordedAtBetweenOrderByRecordedAtAsc(
                        userId,
                        socialAccountId,
                        startDate,
                        endDate,
                        pageable
                );

        return snapshots.map(snapshot -> new AnalyticsTrendResponse(
                snapshot.getSocialAccountId(),
                snapshot.getPlatform(),
                snapshot.getFollowers(),
                snapshot.getTotalLikes(),
                snapshot.getTotalViews(),
                snapshot.getRecordedAt()
        ));
    }


}
