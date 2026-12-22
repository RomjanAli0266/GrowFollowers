
package com.growfollowers.analytics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public class AnalyticsRequest {

    @NotNull(message = "Social account ID is required")
    @Positive(message = "Social account ID must be positive")
    private Long socialAccountId;

    @NotBlank(message = "Platform is required")
    private String platform;

    @PositiveOrZero(message = "Followers cannot be negative")
    private Long followers;

    @PositiveOrZero(message = "Following cannot be negative")
    private Long following;

    @PositiveOrZero(message = "Total posts cannot be negative")
    private Long totalPosts;

    @PositiveOrZero(message = "Total likes cannot be negative")
    private Long totalLikes;

    @PositiveOrZero(message = "Total comments cannot be negative")
    private Long totalComments;

    @PositiveOrZero(message = "Total shares cannot be negative")
    private Long totalShares;

    @PositiveOrZero(message = "Total views cannot be negative")
    private Long totalViews;

    public AnalyticsRequest() {
    }

    public Long getSocialAccountId() {
        return socialAccountId;
    }

    public void setSocialAccountId(Long socialAccountId) {
        this.socialAccountId = socialAccountId;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public Long getFollowers() {
        return followers;
    }

    public void setFollowers(Long followers) {
        this.followers = followers;
    }

    public Long getFollowing() {
        return following;
    }

    public void setFollowing(Long following) {
        this.following = following;
    }

    public Long getTotalPosts() {
        return totalPosts;
    }

    public void setTotalPosts(Long totalPosts) {
        this.totalPosts = totalPosts;
    }

    public Long getTotalLikes() {
        return totalLikes;
    }

    public void setTotalLikes(Long totalLikes) {
        this.totalLikes = totalLikes;
    }

    public Long getTotalComments() {
        return totalComments;
    }

    public void setTotalComments(Long totalComments) {
        this.totalComments = totalComments;
    }

    public Long getTotalShares() {
        return totalShares;
    }

    public void setTotalShares(Long totalShares) {
        this.totalShares = totalShares;
    }

    public Long getTotalViews() {
        return totalViews;
    }

    public void setTotalViews(Long totalViews) {
        this.totalViews = totalViews;
    }
}
