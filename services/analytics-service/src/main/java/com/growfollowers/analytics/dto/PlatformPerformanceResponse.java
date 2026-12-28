
package com.growfollowers.analytics.dto;

public class PlatformPerformanceResponse {

    private String platform;
    private Long totalAccounts;
    private Long totalFollowers;
    private Long totalLikes;
    private Long totalEngagements;
    private Long totalViews;

    public PlatformPerformanceResponse() {
    }

    // Backward-compatible constructor
    public PlatformPerformanceResponse(
            String platform,
            Long totalAccounts,
            Long totalFollowers,
            Long totalLikes,
            Long totalViews
    ) {
        this(
                platform,
                totalAccounts,
                totalFollowers,
                totalLikes,
                null,
                totalViews
        );
    }

    // Constructor including engagement
    public PlatformPerformanceResponse(
            String platform,
            Long totalAccounts,
            Long totalFollowers,
            Long totalLikes,
            Long totalEngagements,
            Long totalViews
    ) {
        this.platform = platform;
        this.totalAccounts = totalAccounts;
        this.totalFollowers = totalFollowers;
        this.totalLikes = totalLikes;
        this.totalEngagements = totalEngagements;
        this.totalViews = totalViews;
    }

    public String getPlatform() {
        return platform;
    }

    public Long getTotalAccounts() {
        return totalAccounts;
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
}
