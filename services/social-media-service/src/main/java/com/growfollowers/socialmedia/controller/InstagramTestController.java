
package com.growfollowers.socialmedia.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.growfollowers.socialmedia.service.instagram.InstagramApiService;
import com.growfollowers.socialmedia.service.instagram.oauth.InstagramOAuthApiTestService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/social-accounts/instagram")
public class InstagramTestController {

    private final InstagramApiService instagramApiService;
    private final InstagramOAuthApiTestService oauthApiTestService;

    public InstagramTestController(
            InstagramApiService instagramApiService,
            InstagramOAuthApiTestService oauthApiTestService) {

        this.instagramApiService = instagramApiService;
        this.oauthApiTestService = oauthApiTestService;
    }

    // Existing test endpoint — preserved
    @GetMapping("/test-profile")
    public ResponseEntity<JsonNode> testInstagramProfile() {
        return ResponseEntity.ok(
                instagramApiService.getMyInstagramProfile()
        );
    }

    // New test endpoint — uses the saved OAuth token
    @GetMapping("/oauth-profile/{accountId}")
    public ResponseEntity<String> getOAuthInstagramProfile(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long accountId) {

        JsonNode profile =
                oauthApiTestService.getInstagramProfile(userId, accountId);

        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(profile.toString());
    }



    @GetMapping("/oauth-insights/{accountId}")
    public ResponseEntity<String> getOAuthInstagramInsights(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long accountId) {

        JsonNode insights =
                oauthApiTestService.getInstagramAccountInsights(
                        userId,
                        accountId
                );

        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(insights.toString());
    }


    @GetMapping("/oauth-reach/{accountId}")
    public ResponseEntity<String> getInstagramReach(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long accountId) {

        JsonNode reach = oauthApiTestService.getInstagramReach(
                userId,
                accountId
        );

        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(reach.toString());
    }


}
