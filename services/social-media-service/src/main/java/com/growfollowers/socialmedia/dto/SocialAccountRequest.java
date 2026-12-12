
package com.growfollowers.socialmedia.dto;

import com.growfollowers.socialmedia.entity.Platform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class SocialAccountRequest {

    @NotNull(message = "Platform is required")
    private Platform platform;

    @NotBlank(message = "Username is required")
    @Size(max = 100, message = "Username cannot exceed 100 characters")
    private String username;

    @Size(max = 500, message = "Profile URL cannot exceed 500 characters")
    private String profileUrl;

    @Size(max = 150, message = "Display name cannot exceed 150 characters")
    private String displayName;

    public SocialAccountRequest() {
    }

    public Platform getPlatform() {
        return platform;
    }

    public void setPlatform(Platform platform) {
        this.platform = platform;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getProfileUrl() {
        return profileUrl;
    }

    public void setProfileUrl(String profileUrl) {
        this.profileUrl = profileUrl;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }
}
