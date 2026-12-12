package com.growfollowers.analytics.dto;

public class FollowerGrowthResponse {

    private Long socialAccountId;
    private Long previousFollowers;
    private Long currentFollowers;
    private Long followerIncrease;
    private Double growthPercentage;

    public FollowerGrowthResponse() {
    }

    public FollowerGrowthResponse(
            Long socialAccountId,
            Long previousFollowers,
            Long currentFollowers,
            Long followerIncrease,
            Double growthPercentage
    ) {
        this.socialAccountId = socialAccountId;
        this.previousFollowers = previousFollowers;
        this.currentFollowers = currentFollowers;
        this.followerIncrease = followerIncrease;
        this.growthPercentage = growthPercentage;
    }

    public Long getSocialAccountId() {
        return socialAccountId;
    }

    public Long getPreviousFollowers() {
        return previousFollowers;
    }

    public Long getCurrentFollowers() {
        return currentFollowers;
    }

    public Long getFollowerIncrease() {
        return followerIncrease;
    }

    public Double getGrowthPercentage() {
        return growthPercentage;
    }
}
