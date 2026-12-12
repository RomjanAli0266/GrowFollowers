
package com.growfollowers.socialmedia.oauth.controller;

import com.growfollowers.socialmedia.oauth.dto.MockYouTubeAuthorizationResponse;
import com.growfollowers.socialmedia.oauth.dto.MockYouTubeChannelResponse;
import com.growfollowers.socialmedia.oauth.service.MockYouTubeChannelService;
import com.growfollowers.socialmedia.oauth.service.MockYouTubeOAuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/social-accounts/youtube/mock")
public class MockYouTubeOAuthController {

    private final MockYouTubeOAuthService mockYouTubeOAuthService;
    private final MockYouTubeChannelService mockYouTubeChannelService;

    public MockYouTubeOAuthController(
            MockYouTubeOAuthService mockYouTubeOAuthService,
            MockYouTubeChannelService mockYouTubeChannelService) {

        this.mockYouTubeOAuthService = mockYouTubeOAuthService;
        this.mockYouTubeChannelService = mockYouTubeChannelService;
    }

    @PostMapping("/connect")
    public ResponseEntity<MockYouTubeAuthorizationResponse> connectYouTube(
            @AuthenticationPrincipal Long userId) {

        MockYouTubeAuthorizationResponse response =
                mockYouTubeOAuthService.generateAuthorizationUrl(userId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/authorize")
    public ResponseEntity<MockYouTubeChannelResponse> authorizeYouTube(
            @RequestParam String state) {

        Long userId =
                mockYouTubeOAuthService.consumeAuthorizationState(state);

        MockYouTubeChannelResponse response =
                mockYouTubeChannelService.getAuthorizedChannel(userId);

        return ResponseEntity.ok(response);
    }
}
