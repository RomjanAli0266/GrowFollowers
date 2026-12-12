
package com.growfollowers.socialmedia.oauth.dto;

public class MockYouTubeAuthorizationResponse {

    private String authorizationUrl;
    private String state;
    private long expiresIn;

    public MockYouTubeAuthorizationResponse() {
    }

    public MockYouTubeAuthorizationResponse(
            String authorizationUrl,
            String state,
            long expiresIn) {

        this.authorizationUrl = authorizationUrl;
        this.state = state;
        this.expiresIn = expiresIn;
    }

    public String getAuthorizationUrl() {
        return authorizationUrl;
    }

    public void setAuthorizationUrl(String authorizationUrl) {
        this.authorizationUrl = authorizationUrl;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(long expiresIn) {
        this.expiresIn = expiresIn;
    }
}
