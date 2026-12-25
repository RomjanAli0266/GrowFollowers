
package com.growfollowers.analytics.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class GrowthGoalRequest {

    @NotNull(message = "Social account ID is required")
    @Positive(message = "Social account ID must be positive")
    private Long socialAccountId;

    @NotBlank(message = "Goal title is required")
    @Size(max = 100, message = "Goal title cannot exceed 100 characters")
    private String title;

    @NotNull(message = "Target followers are required")
    @Positive(message = "Target followers must be greater than zero")
    private Long targetFollowers;

    @NotNull(message = "Target date is required")
    @FutureOrPresent(message = "Target date cannot be in the past")
    private LocalDate targetDate;

    public Long getSocialAccountId() {
        return socialAccountId;
    }

    public void setSocialAccountId(Long socialAccountId) {
        this.socialAccountId = socialAccountId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Long getTargetFollowers() {
        return targetFollowers;
    }

    public void setTargetFollowers(Long targetFollowers) {
        this.targetFollowers = targetFollowers;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    public void setTargetDate(LocalDate targetDate) {
        this.targetDate = targetDate;
    }
}
