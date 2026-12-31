
package com.growfollowers.analytics.dto;

public class SocialMetrics {

    private Long followers;
    private Long following;
    private Long totalPosts;
    private Long totalLikes;
    private Long totalComments;
    private Long totalShares;
    private Long totalEngagements;
    private Long totalViews;
    private Long reach;

    public SocialMetrics() {
    }

    // Existing constructor preserved for backward compatibility.
    public SocialMetrics(
            Long followers,
            Long following,
            Long totalPosts,
            Long totalLikes,
            Long totalComments,
            Long totalShares,
            Long totalViews
    ) {
        this(
                followers,
                following,
                totalPosts,
                totalLikes,
                totalComments,
                totalShares,
                null,
                totalViews,
                null
        );
    }

    // Existing constructor supporting totalEngagements.
    public SocialMetrics(
            Long followers,
            Long following,
            Long totalPosts,
            Long totalLikes,
            Long totalComments,
            Long totalShares,
            Long totalEngagements,
            Long totalViews
    ) {
        this(
                followers,
                following,
                totalPosts,
                totalLikes,
                totalComments,
                totalShares,
                totalEngagements,
                totalViews,
                null
        );
    }

    // New constructor supporting reach.
    public SocialMetrics(
            Long followers,
            Long following,
            Long totalPosts,
            Long totalLikes,
            Long totalComments,
            Long totalShares,
            Long totalEngagements,
            Long totalViews,
            Long reach
    ) {
        this.followers = followers;
        this.following = following;
        this.totalPosts = totalPosts;
        this.totalLikes = totalLikes;
        this.totalComments = totalComments;
        this.totalShares = totalShares;
        this.totalEngagements = totalEngagements;
        this.totalViews = totalViews;
        this.reach = reach;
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

    public Long getTotalEngagements() {
        return totalEngagements;
    }

    public Long getTotalViews() {
        return totalViews;
    }

    public Long getReach() {
        return reach;
    }
}
