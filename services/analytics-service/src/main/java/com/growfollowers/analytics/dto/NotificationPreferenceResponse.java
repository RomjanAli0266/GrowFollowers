package com.growfollowers.analytics.dto;

import com.growfollowers.analytics.entity.NotificationPreference;
import java.time.LocalDateTime;

public record NotificationPreferenceResponse(
        boolean notificationsEnabled,
        boolean goalCompletionEnabled,
        LocalDateTime updatedAt
) {
    public NotificationPreferenceResponse(NotificationPreference preference) {
        this(
                preference.isNotificationsEnabled(),
                preference.isGoalCompletionEnabled(),
                preference.getUpdatedAt()
        );
    }
}