
package com.growfollowers.analytics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.NotEmpty;

public class AnalyticsRequest {

    @NotNull(message = "Social account ID is required")
    @PositiveOrZero(message = "Social account ID must be positive")
    private Long socialAccountId;

    @NotBlank(message = "Platform is required")
    private String platform;

    @NotNull(message = "Followers count is required")
    @PositiveOrZero(message = "Followers cannot be negative")
    private Long followers;

    @NotNull(message = "Following count is required")
    @PositiveOrZero(message = "Following cannot be negative")
    private Long following;

    @NotNull(message = "Total posts is required")
    @PositiveOrZero(message = "Total posts cannot be negative")
    private Long totalPosts;

    @NotNull(message = "Total likes is required")
    @PositiveOrZero(message = "Total likes cannot be negative")
    private Long totalLikes;

    @NotNull(message = "Total comments is required")
    @PositiveOrZero(message = "Total comments cannot be negative")
    private Long totalComments;

    @NotNull(message = "Total shares is required")
    @PositiveOrZero(message = "Total shares cannot be negative")
    private Long totalShares;

    @NotNull(message = "Total views is required")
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
