package com.growfollowers.analytics.dto;

public record NotificationPreferenceRequest(
        boolean notificationsEnabled,
        boolean goalCompletionEnabled
) {
}