
package com.growfollowers.analytics.dto;

import com.growfollowers.analytics.entity.FollowerMilestoneNotification;
import com.growfollowers.analytics.entity.GoalNotification;

import java.time.LocalDateTime;

public class GoalNotificationResponse {

    private Long id;
    private Long goalId;
    private String title;
    private String message;
    private boolean read;
    private LocalDateTime createdAt;

    public GoalNotificationResponse(GoalNotification notification) {
        this.id = notification.getId();
        this.goalId = notification.getGoalId();
        this.title = notification.getTitle();
        this.message = notification.getMessage();
        this.read = notification.isRead();
        this.createdAt = notification.getCreatedAt();
    }

    public GoalNotificationResponse(
            FollowerMilestoneNotification notification
    ) {
        // Negative IDs identify milestone notifications in existing APIs.
        this.id = -notification.getId();
        this.goalId = null;
        this.title = notification.getTitle();
        this.message = notification.getMessage();
        this.read = notification.isRead();
        this.createdAt = notification.getCreatedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getGoalId() {
        return goalId;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public boolean isRead() {
        return read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
