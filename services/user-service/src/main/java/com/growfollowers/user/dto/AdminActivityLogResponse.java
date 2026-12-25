package com.growfollowers.user.dto;

import java.time.LocalDateTime;

public record AdminActivityLogResponse(
        Long id,
        String actorEmail,
        Long targetUserId,
        String targetUserEmail,
        String actionType,
        String oldValue,
        String newValue,
        LocalDateTime createdAt
) {
}