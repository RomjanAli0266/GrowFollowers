
package com.growfollowers.socialmedia.oauth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class FacebookOAuthService {

    private final InstagramOAuthStateService stateService;

    @Value("${meta.app-id}")
    private String appId;

    @Value("${meta.facebook.config-id}")
    private String configId;

    @Value("${meta.facebook.redirect-uri}")
    private String redirectUri;

    public FacebookOAuthService(
            InstagramOAuthStateService stateService) {
        this.stateService = stateService;
    }

    public String createAuthorizationUrl(
            Long userId,
            String facebookPageId) {

        if (userId == null) {
            throw new IllegalArgumentException(
                    "User ID is required to connect Facebook."
            );
        }

        String state = stateService.createFacebookState(
                userId,
                facebookPageId
        );

        return UriComponentsBuilder
                .fromUriString(
                        "https://www.facebook.com/dialog/oauth"
                )
                .queryParam("client_id", appId)
                .queryParam("config_id", configId)
                .queryParam("display", "popup")
                .queryParam("override_default_response_type", "true")
                .queryParam("redirect_uri", redirectUri)
                .queryParam("response_type", "code")
                .queryParam("state", state)
                .build()
                .encode()
                .toUriString();
    }
}
