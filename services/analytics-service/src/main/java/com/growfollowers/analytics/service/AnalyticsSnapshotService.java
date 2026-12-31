
package com.growfollowers.analytics.service;

import com.growfollowers.analytics.client.SocialAccountClient;
import com.growfollowers.analytics.dto.*;
import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.repository.AnalyticsSnapshotRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AnalyticsSnapshotService {

    private static final String LIVE_API_SOURCE = "LIVE_API";
    private static final String MANUAL_SOURCE = "MANUAL";

    private final AnalyticsSnapshotRepository repository;
    private final SocialAccountClient socialAccountClient;
    private final ScheduledAnalyticsService scheduledAnalyticsService;

    public AnalyticsSnapshotService(
            AnalyticsSnapshotRepository repository,
            SocialAccountClient socialAccountClient,
            ScheduledAnalyticsService scheduledAnalyticsService) {

        this.repository = repository;
        this.socialAccountClient = socialAccountClient;
        this.scheduledAnalyticsService = scheduledAnalyticsService;
    }

    private Set<Long> getConnectedAccountIds(Long userId) {

        return scheduledAnalyticsService.getConnectedAccounts()
                .stream()
                .filter(account -> userId.equals(account.getUserId()))
                .filter(account -> account.getId() != null)
                .map(SocialAccountResponse::getId)
                .collect(Collectors.toSet());
    }

    private void requireConnectedAccount(
            Long userId,
            Long socialAccountId) {

        if (socialAccountId == null ||
                !getConnectedAccountIds(userId).contains(socialAccountId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Connected social media account not found"
            );
        }
    }

    /*
     * Only verified live API snapshots are exposed through analytics.
     * Historical records with NULL source and manually submitted records
     * remain in the database but are excluded from live analytics.
     */
    private List<AnalyticsSnapshot> getConnectedUserSnapshots(Long userId) {

        Set<Long> connectedAccountIds = getConnectedAccountIds(userId);

        return repository.findByUserIdOrderByRecordedAtDesc(userId)
                .stream()
                .filter(snapshot ->
                        connectedAccountIds.contains(
                                snapshot.getSocialAccountId()
                        ))
                .filter(snapshot ->
                        LIVE_API_SOURCE.equals(snapshot.getSource()))
                .toList();
    }

    private List<AnalyticsSnapshot> getConnectedAccountSnapshots(
            Long userId,
            Long socialAccountId) {

        requireConnectedAccount(userId, socialAccountId);

        return getConnectedUserSnapshots(userId)
                .stream()
                .filter(snapshot ->
                        socialAccountId.equals(snapshot.getSocialAccountId()))
                .toList();
    }

    /*
     * Authenticated manual submissions are explicitly marked MANUAL.
     * They must never be treated as verified live API snapshots.
     */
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

        snapshot.setSource(MANUAL_SOURCE);

        return repository.save(snapshot);
    }

    /*
     * This method is retained for compatibility with existing callers.
     * The active scheduler writes LIVE_API snapshots directly.
     */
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
                metrics.getTotalEngagements(),
                metrics.getTotalViews(),
                metrics.getReach()
        );

        snapshot.setSource(LIVE_API_SOURCE);

        return repository.save(snapshot);
    }

    public List<AnalyticsSnapshot> getUserAnalytics(Long userId) {
        return getConnectedUserSnapshots(userId);
    }

    public List<AnalyticsSnapshot> getAccountAnalytics(
            Long userId,
            Long socialAccountId) {

        return getConnectedAccountSnapshots(userId, socialAccountId);
    }

    public List<AnalyticsSnapshot> getPlatformAnalytics(
            Long userId,
            String platform) {

        String normalizedPlatform = platform.trim().toUpperCase();

        return getConnectedUserSnapshots(userId)
                .stream()
                .filter(snapshot ->
                        normalizedPlatform.equals(snapshot.getPlatform()))
                .toList();
    }

    public AnalyticsSummaryResponse getAnalyticsSummary(Long userId) {

        List<AnalyticsSnapshot> snapshots =
                getConnectedUserSnapshots(userId);

        Map<Long, AnalyticsSnapshot> latestByAccount =
                new LinkedHashMap<>();

        for (AnalyticsSnapshot snapshot : snapshots) {
            latestByAccount.putIfAbsent(
                    snapshot.getSocialAccountId(),
                    snapshot
            );
        }

        List<AnalyticsSnapshot> latest =
                new ArrayList<>(latestByAccount.values());

        return new AnalyticsSummaryResponse(
                sumMetric(latest, AnalyticsSnapshot::getFollowers),
                sumMetric(latest, AnalyticsSnapshot::getFollowing),
                sumMetric(latest, AnalyticsSnapshot::getTotalPosts),
                sumMetric(latest, AnalyticsSnapshot::getTotalLikes),
                sumMetric(latest, AnalyticsSnapshot::getTotalComments),
                sumMetric(latest, AnalyticsSnapshot::getTotalShares),
                sumMetric(latest, AnalyticsSnapshot::getTotalEngagements),
                sumMetric(latest, AnalyticsSnapshot::getTotalViews),
                (long) snapshots.size()
        );
    }

    public List<AnalyticsSnapshot> getAccountAnalyticsHistory(
            Long userId,
            Long socialAccountId) {

        return getConnectedAccountSnapshots(userId, socialAccountId)
                .stream()
                .sorted(Comparator.comparing(
                        AnalyticsSnapshot::getRecordedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .toList();
    }

    public FollowerGrowthResponse getFollowerGrowth(
            Long userId,
            Long socialAccountId) {

        List<AnalyticsSnapshot> availableSnapshots =
                getAccountAnalyticsHistory(userId, socialAccountId)
                        .stream()
                        .filter(snapshot ->
                                snapshot.getFollowers() != null)
                        .toList();

        if (availableSnapshots.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Follower metrics are not available for this account"
            );
        }

        AnalyticsSnapshot latest =
                availableSnapshots.get(availableSnapshots.size() - 1);

        long currentFollowers = latest.getFollowers();

        long previousFollowers = availableSnapshots.size() > 1
                ? availableSnapshots.get(availableSnapshots.size() - 2)
                .getFollowers()
                : currentFollowers;

        long increase = currentFollowers - previousFollowers;

        double percentage = previousFollowers == 0
                ? 0.0
                : (increase * 100.0) / previousFollowers;

        return new FollowerGrowthResponse(
                socialAccountId,
                previousFollowers,
                currentFollowers,
                increase,
                Math.round(percentage * 100.0) / 100.0
        );
    }

    public List<PlatformComparisonResponse> getPlatformComparison(
            Long userId) {

        List<AnalyticsSnapshot> snapshots =
                getConnectedUserSnapshots(userId);

        Map<Long, AnalyticsSnapshot> latestByAccount =
                new LinkedHashMap<>();

        for (AnalyticsSnapshot snapshot : snapshots) {
            latestByAccount.putIfAbsent(
                    snapshot.getSocialAccountId(),
                    snapshot
            );
        }

        Map<String, List<AnalyticsSnapshot>> platformAccounts =
                new LinkedHashMap<>();

        for (AnalyticsSnapshot snapshot : latestByAccount.values()) {
            platformAccounts.computeIfAbsent(
                    snapshot.getPlatform(),
                    key -> new ArrayList<>()
            ).add(snapshot);
        }

        List<PlatformComparisonResponse> comparison =
                new ArrayList<>();

        for (Map.Entry<String, List<AnalyticsSnapshot>> entry
                : platformAccounts.entrySet()) {

            List<AnalyticsSnapshot> accounts = entry.getValue();

            LocalDateTime latestRecordedAt = accounts.stream()
                    .map(AnalyticsSnapshot::getRecordedAt)
                    .filter(java.util.Objects::nonNull)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            comparison.add(new PlatformComparisonResponse(
                    entry.getKey(),
                    sumMetric(accounts, AnalyticsSnapshot::getFollowers),
                    sumMetric(accounts, AnalyticsSnapshot::getFollowing),
                    sumMetric(accounts, AnalyticsSnapshot::getTotalPosts),
                    sumMetric(accounts, AnalyticsSnapshot::getTotalLikes),
                    sumMetric(accounts, AnalyticsSnapshot::getTotalComments),
                    sumMetric(accounts, AnalyticsSnapshot::getTotalShares),
                    sumMetric(accounts, AnalyticsSnapshot::getTotalEngagements),
                    sumMetric(accounts, AnalyticsSnapshot::getTotalViews),
                    latestRecordedAt
            ));
        }

        return comparison;
    }

    public AnalyticsDashboardResponse getAnalyticsDashboard(Long userId) {

        List<AnalyticsSnapshot> snapshots =
                getConnectedUserSnapshots(userId);

        Map<Long, AnalyticsSnapshot> latestByAccount =
                new LinkedHashMap<>();

        for (AnalyticsSnapshot snapshot : snapshots) {
            latestByAccount.putIfAbsent(
                    snapshot.getSocialAccountId(),
                    snapshot
            );
        }

        List<AnalyticsSnapshot> latest =
                new ArrayList<>(latestByAccount.values());

        String bestPlatform = null;
        Long bestFollowers = null;

        Map<String, List<AnalyticsSnapshot>> platformAccounts =
                new LinkedHashMap<>();

        for (AnalyticsSnapshot snapshot : latest) {

            platformAccounts.computeIfAbsent(
                    snapshot.getPlatform(),
                    key -> new ArrayList<>()
            ).add(snapshot);

            Long followers = snapshot.getFollowers();

            if (followers != null &&
                    (bestFollowers == null || followers > bestFollowers)) {
                bestFollowers = followers;
                bestPlatform = snapshot.getPlatform();
            }
        }

        List<AccountPerformanceResponse> accountPerformances =
                latest.stream()
                        .map(snapshot -> new AccountPerformanceResponse(
                                snapshot.getSocialAccountId(),
                                snapshot.getPlatform(),
                                snapshot.getFollowers(),
                                snapshot.getTotalLikes(),
                                snapshot.getTotalEngagements(),
                                snapshot.getTotalViews(),
                                snapshot.getRecordedAt()
                        ))
                        .toList();

        List<PlatformPerformanceResponse> platformPerformances =
                platformAccounts.entrySet().stream()
                        .map(entry -> {
                            List<AnalyticsSnapshot> accounts = entry.getValue();

                            return new PlatformPerformanceResponse(
                                    entry.getKey(),
                                    (long) accounts.size(),
                                    sumMetric(accounts, AnalyticsSnapshot::getFollowers),
                                    sumMetric(accounts, AnalyticsSnapshot::getTotalLikes),
                                    sumMetric(accounts, AnalyticsSnapshot::getTotalEngagements),
                                    sumMetric(accounts, AnalyticsSnapshot::getTotalViews)
                            );
                        })
                        .toList();

        return new AnalyticsDashboardResponse(
                (long) latestByAccount.size(),
                sumMetric(latest, AnalyticsSnapshot::getFollowers),
                sumMetric(latest, AnalyticsSnapshot::getTotalLikes),
                sumMetric(latest, AnalyticsSnapshot::getTotalEngagements),
                sumMetric(latest, AnalyticsSnapshot::getTotalViews),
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

        validateDateRange(startDate, endDate);

        return getConnectedUserSnapshots(userId)
                .stream()
                .filter(snapshot ->
                        snapshot.getRecordedAt() != null &&
                                !snapshot.getRecordedAt().isBefore(startDate) &&
                                !snapshot.getRecordedAt().isAfter(endDate))
                .sorted(Comparator.comparing(
                        AnalyticsSnapshot::getRecordedAt))
                .toList();
    }

    public PeriodGrowthResponse getPeriodGrowth(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        validateDateRange(startDate, endDate);

        List<AnalyticsSnapshot> periodSnapshots =
                getAccountAnalyticsHistory(userId, socialAccountId)
                        .stream()
                        .filter(snapshot ->
                                snapshot.getRecordedAt() != null &&
                                        !snapshot.getRecordedAt().isBefore(startDate) &&
                                        !snapshot.getRecordedAt().isAfter(endDate))
                        .filter(snapshot ->
                                snapshot.getFollowers() != null)
                        .toList();

        if (periodSnapshots.size() < 2) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "At least two live snapshots with follower metrics are required"
            );
        }

        AnalyticsSnapshot first = periodSnapshots.get(0);
        AnalyticsSnapshot last =
                periodSnapshots.get(periodSnapshots.size() - 1);

        long startingFollowers = first.getFollowers();
        long endingFollowers = last.getFollowers();

        long increase = endingFollowers - startingFollowers;

        double percentage = startingFollowers == 0
                ? 0.0
                : (increase * 100.0) / startingFollowers;

        return new PeriodGrowthResponse(
                socialAccountId,
                last.getPlatform(),
                startDate,
                endDate,
                startingFollowers,
                endingFollowers,
                increase,
                Math.round(percentage * 100.0) / 100.0
        );
    }

    public Page<AnalyticsTrendResponse> getAnalyticsTrends(
            Long userId,
            Long socialAccountId,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable) {

        validateDateRange(startDate, endDate);

        List<AnalyticsSnapshot> filteredSnapshots =
                getAccountAnalyticsHistory(userId, socialAccountId)
                        .stream()
                        .filter(snapshot ->
                                snapshot.getRecordedAt() != null &&
                                        !snapshot.getRecordedAt().isBefore(startDate) &&
                                        !snapshot.getRecordedAt().isAfter(endDate))
                        .toList();

        long total = filteredSnapshots.size();

        int start = (int) Math.min(pageable.getOffset(), total);
        int end = (int) Math.min(
                (long) start + pageable.getPageSize(),
                total
        );

        List<AnalyticsTrendResponse> content =
                filteredSnapshots.subList(start, end)
                        .stream()
                        .map(snapshot -> new AnalyticsTrendResponse(
                                snapshot.getSocialAccountId(),
                                snapshot.getPlatform(),
                                snapshot.getFollowers(),
                                snapshot.getTotalLikes(),
                                snapshot.getTotalEngagements(),
                                snapshot.getTotalViews(),
                                snapshot.getTotalReach(),
                                snapshot.getRecordedAt()
                        ))
                        .toList();

        return new PageImpl<>(content, pageable, total);
    }

    private void validateDateRange(
            LocalDateTime startDate,
            LocalDateTime endDate) {

        if (startDate == null || endDate == null ||
                startDate.isAfter(endDate)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date must be before or equal to end date"
            );
        }
    }

    private Long sumMetric(
            List<AnalyticsSnapshot> snapshots,
            Function<AnalyticsSnapshot, Long> metricGetter) {

        long total = 0;
        boolean hasValue = false;

        for (AnalyticsSnapshot snapshot : snapshots) {
            Long value = metricGetter.apply(snapshot);

            if (value != null) {
                total += value;
                hasValue = true;
            }
        }

        return hasValue ? total : null;
    }
}
