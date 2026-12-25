
package com.growfollowers.analytics.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class GrowthGoalResponse {

    private Long id;
    private Long socialAccountId;
    private String platform;
    private String username;
    private String title;
    private Long currentFollowers;
    private Long targetFollowers;
    private Long remainingFollowers;
    private Double progressPercentage;
    private LocalDate targetDate;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public GrowthGoalResponse(
            Long id,
            Long socialAccountId,
            String platform,
            String username,
            String title,
            Long currentFollowers,
            Long targetFollowers,
            Long remainingFollowers,
            Double progressPercentage,
            LocalDate targetDate,
            String status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.socialAccountId = socialAccountId;
        this.platform = platform;
        this.username = username;
        this.title = title;
        this.currentFollowers = currentFollowers;
        this.targetFollowers = targetFollowers;
        this.remainingFollowers = remainingFollowers;
        this.progressPercentage = progressPercentage;
        this.targetDate = targetDate;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getSocialAccountId() {
        return socialAccountId;
    }

    public String getPlatform() {
        return platform;
    }

    public String getUsername() {
        return username;
    }

    public String getTitle() {
        return title;
    }

    public Long getCurrentFollowers() {
        return currentFollowers;
    }

    public Long getTargetFollowers() {
        return targetFollowers;
    }

    public Long getRemainingFollowers() {
        return remainingFollowers;
    }

    public Double getProgressPercentage() {
        return progressPercentage;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
