package com.growfollowers.analytics.dto;

public class AnalyticsSummaryResponse {

    private Long totalFollowers;
    private Long totalFollowing;
    private Long totalPosts;
    private Long totalLikes;
    private Long totalComments;
    private Long totalShares;
    private Long totalViews;
    private Long totalSnapshots;

    public AnalyticsSummaryResponse() {
    }

    public AnalyticsSummaryResponse(
            Long totalFollowers,
            Long totalFollowing,
            Long totalPosts,
            Long totalLikes,
            Long totalComments,
            Long totalShares,
            Long totalViews,
            Long totalSnapshots
    ) {
        this.totalFollowers = totalFollowers;
        this.totalFollowing = totalFollowing;
        this.totalPosts = totalPosts;
        this.totalLikes = totalLikes;
        this.totalComments = totalComments;
        this.totalShares = totalShares;
        this.totalViews = totalViews;
        this.totalSnapshots = totalSnapshots;
    }

    public Long getTotalFollowers() {
        return totalFollowers;
    }

    public Long getTotalFollowing() {
        return totalFollowing;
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

    public Long getTotalSnapshots() {
        return totalSnapshots;
    }
}
