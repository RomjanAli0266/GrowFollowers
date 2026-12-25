package com.growfollowers.analytics.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "notification_preferences",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_notification_preference_user",
                        columnNames = {"user_id"}
                )
        }
)
public class NotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "notifications_enabled", nullable = false)
    private boolean notificationsEnabled = true;

    @Column(name = "goal_completion_enabled", nullable = false)
    private boolean goalCompletionEnabled = true;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public NotificationPreference() {
    }

    public NotificationPreference(Long userId) {
        this.userId = userId;
        this.notificationsEnabled = true;
        this.goalCompletionEnabled = true;
    }

    @PrePersist
    @PreUpdate
    protected void updateTimestamp() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public boolean isNotificationsEnabled() {
        return notificationsEnabled;
    }

    public void setNotificationsEnabled(boolean notificationsEnabled) {
        this.notificationsEnabled = notificationsEnabled;
    }

    public boolean isGoalCompletionEnabled() {
        return goalCompletionEnabled;
    }

    public void setGoalCompletionEnabled(boolean goalCompletionEnabled) {
        this.goalCompletionEnabled = goalCompletionEnabled;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}