
package com.growfollowers.socialmedia.oauth.dto;

public class MockYouTubeChannelResponse {

    private String channelId;
    private String channelTitle;
    private String channelUrl;
    private String username;
    private String message;

    public MockYouTubeChannelResponse() {
    }

    public MockYouTubeChannelResponse(
            String channelId,
            String channelTitle,
            String channelUrl,
            String username,
            String message) {

        this.channelId = channelId;
        this.channelTitle = channelTitle;
        this.channelUrl = channelUrl;
        this.username = username;
        this.message = message;
    }

    public String getChannelId() {
        return channelId;
    }

    public void setChannelId(String channelId) {
        this.channelId = channelId;
    }

    public String getChannelTitle() {
        return channelTitle;
    }

    public void setChannelTitle(String channelTitle) {
        this.channelTitle = channelTitle;
    }

    public String getChannelUrl() {
        return channelUrl;
    }

    public void setChannelUrl(String channelUrl) {
        this.channelUrl = channelUrl;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
