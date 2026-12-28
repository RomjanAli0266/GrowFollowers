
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
                totalViews
        );
    }

    // New constructor supporting totalEngagements.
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
        this.followers = followers;
        this.following = following;
        this.totalPosts = totalPosts;
        this.totalLikes = totalLikes;
        this.totalComments = totalComments;
        this.totalShares = totalShares;
        this.totalEngagements = totalEngagements;
        this.totalViews = totalViews;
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
}
