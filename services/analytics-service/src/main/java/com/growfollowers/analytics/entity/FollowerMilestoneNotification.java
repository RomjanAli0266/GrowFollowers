
package com.growfollowers.analytics.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "follower_milestone_notifications",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_follower_milestone_account",
                        columnNames = {
                                "social_account_id",
                                "milestone"
                        }
                )
        }
)
public class FollowerMilestoneNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "social_account_id", nullable = false)
    private Long socialAccountId;

    @Column(nullable = false)
    private Long milestone;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "is_read", nullable = false)
    private boolean read = false;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted = false;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public FollowerMilestoneNotification() {
    }

    public FollowerMilestoneNotification(
            Long userId,
            Long socialAccountId,
            Long milestone,
            String title,
            String message
    ) {
        this.userId = userId;
        this.socialAccountId = socialAccountId;
        this.milestone = milestone;
        this.title = title;
        this.message = message;
        this.read = false;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getSocialAccountId() {
        return socialAccountId;
    }

    public Long getMilestone() {
        return milestone;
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

    public void setRead(boolean read) {
        this.read = read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isDeleted() { return deleted; }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }
}
