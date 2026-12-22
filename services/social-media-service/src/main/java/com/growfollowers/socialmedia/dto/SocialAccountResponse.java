
package com.growfollowers.socialmedia.dto;

import com.growfollowers.socialmedia.entity.Platform;
import java.time.LocalDateTime;

public class SocialAccountResponse {

    private Long id;
    private Long userId;
    private Platform platform;
    private String platformAccountId;
    private String username;
    private String profileUrl;
    private String displayName;
    private String status;
    private LocalDateTime createdAt;

    public SocialAccountResponse() {
    }

    public SocialAccountResponse(
            Long id,
            Long userId,
            Platform platform,
            String username,
            String profileUrl,
            String displayName,
            String status,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.platform = platform;
        this.username = username;
        this.profileUrl = profileUrl;
        this.displayName = displayName;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Platform getPlatform() {
        return platform;
    }

    public String getPlatformAccountId() {
        return platformAccountId;
    }

    public void setPlatformAccountId(String platformAccountId) {
        this.platformAccountId = platformAccountId;
    }

    public String getUsername() {
        return username;
    }

    public String getProfileUrl() {
        return profileUrl;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
