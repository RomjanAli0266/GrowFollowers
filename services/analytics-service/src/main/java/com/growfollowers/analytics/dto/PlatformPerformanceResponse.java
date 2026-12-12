
package com.growfollowers.analytics.dto;

public class PlatformPerformanceResponse {

    private String platform;
    private Long totalAccounts;
    private Long totalFollowers;
    private Long totalLikes;
    private Long totalViews;

    public PlatformPerformanceResponse() {
    }

    public PlatformPerformanceResponse(
            String platform,
            Long totalAccounts,
            Long totalFollowers,
            Long totalLikes,
            Long totalViews
    ) {
        this.platform = platform;
        this.totalAccounts = totalAccounts;
        this.totalFollowers = totalFollowers;
        this.totalLikes = totalLikes;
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

    public Long getTotalViews() {
        return totalViews;
    }
}
