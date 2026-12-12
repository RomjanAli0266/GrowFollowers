
package com.growfollowers.analytics.dto;

import java.time.LocalDateTime;

public class AccountPerformanceResponse {

    private Long socialAccountId;
    private String platform;
    private Long followers;
    private Long totalLikes;
    private Long totalViews;
    private LocalDateTime recordedAt;

    public AccountPerformanceResponse() {
    }

    public AccountPerformanceResponse(
            Long socialAccountId,
            String platform,
            Long followers,
            Long totalLikes,
            Long totalViews,
            LocalDateTime recordedAt
    ) {
        this.socialAccountId = socialAccountId;
        this.platform = platform;
        this.followers = followers;
        this.totalLikes = totalLikes;
        this.totalViews = totalViews;
        this.recordedAt = recordedAt;
    }

    public Long getSocialAccountId() {
        return socialAccountId;
    }

    public String getPlatform() {
        return platform;
    }

    public Long getFollowers() {
        return followers;
    }

    public Long getTotalLikes() {
        return totalLikes;
    }

    public Long getTotalViews() {
        return totalViews;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }
}
