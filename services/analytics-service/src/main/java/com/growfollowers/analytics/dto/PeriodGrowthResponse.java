package com.growfollowers.analytics.dto;

import java.time.LocalDateTime;

public class PeriodGrowthResponse {

    private Long socialAccountId;
    private String platform;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Long startingFollowers;
    private Long endingFollowers;
    private Long followerIncrease;
    private Double growthPercentage;

    public PeriodGrowthResponse() {
    }

    public PeriodGrowthResponse(
            Long socialAccountId,
            String platform,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Long startingFollowers,
            Long endingFollowers,
            Long followerIncrease,
            Double growthPercentage
    ) {
        this.socialAccountId = socialAccountId;
        this.platform = platform;
        this.startDate = startDate;
        this.endDate = endDate;
        this.startingFollowers = startingFollowers;
        this.endingFollowers = endingFollowers;
        this.followerIncrease = followerIncrease;
        this.growthPercentage = growthPercentage;
    }

    public Long getSocialAccountId() { return socialAccountId; }
    public String getPlatform() { return platform; }
    public LocalDateTime getStartDate() { return startDate; }
    public LocalDateTime getEndDate() { return endDate; }
    public Long getStartingFollowers() { return startingFollowers; }
    public Long getEndingFollowers() { return endingFollowers; }
    public Long getFollowerIncrease() { return followerIncrease; }
    public Double getGrowthPercentage() { return growthPercentage; }
}