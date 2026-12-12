
package com.growfollowers.analytics.dto;

import java.time.LocalDateTime;

public class PlatformComparisonResponse {

    private String platform;
    private Long followers;
    private Long following;
    private Long totalPosts;
    private Long totalLikes;
    private Long totalComments;
    private Long totalShares;
    private Long totalViews;
    private LocalDateTime recordedAt;

    public PlatformComparisonResponse() {
    }

    public PlatformComparisonResponse(
            String platform,
            Long followers,
            Long following,
            Long totalPosts,
            Long totalLikes,
            Long totalComments,
            Long totalShares,
            Long totalViews,
            LocalDateTime recordedAt
    ) {
        this.platform = platform;
        this.followers = followers;
        this.following = following;
        this.totalPosts = totalPosts;
        this.totalLikes = totalLikes;
        this.totalComments = totalComments;
        this.totalShares = totalShares;
        this.totalViews = totalViews;
        this.recordedAt = recordedAt;
    }

    public String getPlatform() {
        return platform;
    }

    public Long getFollowers() {
        return followers;
    }

    public Long getFollowing() {
        return following;
    }

    public Long getTotalPosts() {
        return totalPosts;
    }

    public Long getTotalLikes() {
        return totalLikes;
    }

    public Long getTotalComments() {
        return totalComments;
    }

    public Long getTotalShares() {
        return totalShares;
    }

    public Long getTotalViews() {
        return totalViews;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }
}
