
package com.growfollowers.analytics.dto;

import java.util.List;

public class AnalyticsDashboardResponse {

    private Long totalPlatformsTracked;
    private Long totalFollowers;
    private Long totalLikes;
    private Long totalViews;
    private String bestPerformingPlatform;
    private Long bestPlatformFollowers;

    private List<AccountPerformanceResponse> accountPerformances;
    private List<PlatformPerformanceResponse> platformPerformances;

    public AnalyticsDashboardResponse() {
    }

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
        this.totalPlatformsTracked = totalPlatformsTracked;
        this.totalFollowers = totalFollowers;
        this.totalLikes = totalLikes;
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
