
package com.growfollowers.analytics.dto;

public class SocialAccountResponse {

    private Long id;
    private Long userId;
    private String platform;
    private String username;
    private String status;

    public SocialAccountResponse() {
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getPlatform() {
        return platform;
    }

    public String getUsername() {
        return username;
    }

    public String getStatus() {
        return status;
    }
}
