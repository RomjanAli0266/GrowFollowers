package com.growfollowers.socialmedia.oauth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class InstagramOAuthService {

    private final InstagramOAuthStateService stateService;

    @Value("${meta.app-id}")
    private String appId;

    @Value("${meta.config-id}")
    private String configId;

    @Value("${meta.redirect-uri}")
    private String redirectUri;

    public InstagramOAuthService(
            InstagramOAuthStateService stateService) {
        this.stateService = stateService;
    }

    public String createAuthorizationUrl(Long userId) {
        String state = stateService.createState(userId);

        return UriComponentsBuilder
                .fromUriString("https://www.facebook.com/dialog/oauth")
                .queryParam("client_id", appId)
                .queryParam("config_id", configId)
                .queryParam("display", "popup")
                .queryParam("override_default_response_type", "true")
                .queryParam("redirect_uri", redirectUri)
                .queryParam("response_type", "code")
                .queryParam("state", state)
                .queryParam("prompt", "login")
                .build()
                .encode()
                .toUriString();
    }
}