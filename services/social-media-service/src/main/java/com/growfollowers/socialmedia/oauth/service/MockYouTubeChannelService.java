
package com.growfollowers.socialmedia.oauth.service;

import com.growfollowers.socialmedia.dto.SocialAccountRequest;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.service.SocialAccountService;
import com.growfollowers.socialmedia.oauth.dto.MockYouTubeChannelResponse;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class MockYouTubeChannelService {

    private final SocialAccountService socialAccountService;

    public MockYouTubeChannelService(
            SocialAccountService socialAccountService) {
        this.socialAccountService = socialAccountService;
    }

    public MockYouTubeChannelResponse getAuthorizedChannel(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException("User ID is required");
        }

        String channelId = "UC" +
                UUID.randomUUID().toString().replace("-", "");

        String channelTitle = "GrowFollowers Demo Channel";
        String username = "growfollowers_demo";

        String channelUrl =
                "https://www.youtube.com/channel/" + channelId;

        // Prepare social account data
        SocialAccountRequest request = new SocialAccountRequest();

        request.setPlatform(Platform.YOUTUBE);
        request.setUsername(username);
        request.setProfileUrl(channelUrl);
        request.setDisplayName(channelTitle);

        // Save the YouTube account in MySQL
        socialAccountService.connectAccount(userId, request);

        return new MockYouTubeChannelResponse(
                channelId,
                channelTitle,
                channelUrl,
                username,
                "Mock YouTube channel authorized and saved successfully"
        );
    }
}
