
package com.growfollowers.analytics.dto;

import java.time.LocalDateTime;

public class AnalyticsTrendResponse {

    private Long socialAccountId;
    private String platform;
    private Long followers;
    private Long totalLikes;
    private Long totalEngagements;
    private Long totalViews;
    private Long totalReach;
    private LocalDateTime recordedAt;

    public AnalyticsTrendResponse() {
    }

    // Backward-compatible constructor
    public AnalyticsTrendResponse(
            Long socialAccountId,
            String platform,
            Long followers,
            Long totalLikes,
            Long totalViews,
            LocalDateTime recordedAt
    ) {
        this(
                socialAccountId,
                platform,
                followers,
                totalLikes,
                null,
                totalViews,
                recordedAt
        );
    }

    public AnalyticsTrendResponse(
            Long socialAccountId,
            String platform,
            Long followers,
            Long totalLikes,
            Long totalEngagements,
            Long totalViews,
            LocalDateTime recordedAt
    ) {
        this.socialAccountId = socialAccountId;
        this.platform = platform;
        this.followers = followers;
        this.totalLikes = totalLikes;
        this.totalEngagements = totalEngagements;
        this.totalViews = totalViews;
        this.recordedAt = recordedAt;
    }

    public AnalyticsTrendResponse(
            Long socialAccountId,
            String platform,
            Long followers,
            Long totalLikes,
            Long totalEngagements,
            Long totalViews,
            Long totalReach,
            LocalDateTime recordedAt
    ) {
        this.socialAccountId = socialAccountId;
        this.platform = platform;
        this.followers = followers;
        this.totalLikes = totalLikes;
        this.totalEngagements = totalEngagements;
        this.totalViews = totalViews;
        this.totalReach = totalReach;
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

    public Long getTotalEngagements() {
        return totalEngagements;
    }

    public Long getTotalViews() {
        return totalViews;
    }

    public Long getTotalReach() {
        return totalReach;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }
}
