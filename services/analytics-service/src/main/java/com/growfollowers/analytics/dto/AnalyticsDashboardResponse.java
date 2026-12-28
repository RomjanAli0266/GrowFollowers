
package com.growfollowers.analytics.dto;

import java.util.List;

public class AnalyticsDashboardResponse {

    private Long totalPlatformsTracked;
    private Long totalFollowers;
    private Long totalLikes;
    private Long totalEngagements;
    private Long totalViews;
    private String bestPerformingPlatform;
    private Long bestPlatformFollowers;

    private List<AccountPerformanceResponse> accountPerformances;
    private List<PlatformPerformanceResponse> platformPerformances;

    public AnalyticsDashboardResponse() {
    }

    // Backward-compatible constructor
    public AnalyticsDashboardResponse(
            Long totalPlatformsTracked,
            Long totalFollowers,
            Long totalLikes,
            Long totalViews,
            String bestPerformingPlatform,
            Long bestPlatformFollowers,
            List<AccountPerformanceResponse> accountPerformances,
            List<PlatformPerformanceResponse> platformPerformances
    ) {
        this(
                totalPlatformsTracked,
                totalFollowers,
                totalLikes,
                null,
                totalViews,
                bestPerformingPlatform,
                bestPlatformFollowers,
                accountPerformances,
                platformPerformances
        );
    }

    public AnalyticsDashboardResponse(
            Long totalPlatformsTracked,
            Long totalFollowers,
            Long totalLikes,
            Long totalEngagements,
            Long totalViews,
            String bestPerformingPlatform,
            Long bestPlatformFollowers,
            List<AccountPerformanceResponse> accountPerformances,
            List<PlatformPerformanceResponse> platformPerformances
    ) {
        this.totalPlatformsTracked = totalPlatformsTracked;
        this.totalFollowers = totalFollowers;
        this.totalLikes = totalLikes;
        this.totalEngagements = totalEngagements;
        this.totalViews = totalViews;
        this.bestPerformingPlatform = bestPerformingPlatform;
        this.bestPlatformFollowers = bestPlatformFollowers;
        this.accountPerformances = accountPerformances;
        this.platformPerformances = platformPerformances;
    }

    public Long getTotalPlatformsTracked() {
        return totalPlatformsTracked;
    }

    public Long getTotalFollowers() {
        return totalFollowers;
    }

    public Long getTotalLikes() {
        return totalLikes;
    }

    public Long getTotalEngagements() {
        return totalEngagements;
    }

    public Long getTotalViews() {
        return totalViews;
    }

    public String getBestPerformingPlatform() {
        return bestPerformingPlatform;
    }

    public Long getBestPlatformFollowers() {
        return bestPlatformFollowers;
    }

    public List<AccountPerformanceResponse> getAccountPerformances() {
        return accountPerformances;
    }

    public List<PlatformPerformanceResponse> getPlatformPerformances() {
        return platformPerformances;
    }
}
