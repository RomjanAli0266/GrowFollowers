package com.growfollowers.analytics.dto;

public record InternalUserRoleResponse(
        Long userId,
        String role,
        Boolean active
) {
}
