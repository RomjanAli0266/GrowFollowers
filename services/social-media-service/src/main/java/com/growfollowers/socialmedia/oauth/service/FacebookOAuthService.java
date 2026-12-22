
package com.growfollowers.socialmedia.oauth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class FacebookOAuthService {

    private final InstagramOAuthStateService stateService;

    @Value("${meta.app-id}")
    private String appId;

    @Value("${meta.facebook.redirect-uri}")
    private String redirectUri;

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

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
                null
        );

        return UriComponentsBuilder
                .fromUriString(
                        "https://www.facebook.com/"
                                + graphApiVersion
                                + "/dialog/oauth"
                )
                .queryParam("client_id", appId)
                .queryParam("redirect_uri", redirectUri)
                .queryParam(
                        "scope",
                        "pages_show_list,pages_read_engagement"
                )
                .queryParam("response_type", "code")
                .queryParam("state", state)
                .queryParam("auth_type", "rerequest")
                .build()
                .encode()
                .toUriString();
    }
}
