
package com.growfollowers.socialmedia.oauth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.oauth.dto.InstagramOAuthTokenResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Service
public class InstagramOAuthTokenService {

    @Value("${meta.app-id}")
    private String appId;

    @Value("${meta.app-secret}")
    private String appSecret;

    @Value("${meta.redirect-uri}")
    private String redirectUri;

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    private final ObjectMapper objectMapper;

    private final HttpClient httpClient =
            HttpClient.newHttpClient();

    public InstagramOAuthTokenService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public InstagramOAuthTokenResponse exchangeCode(String code) {

        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException(
                    "Instagram authorization code is missing"
            );
        }

        String url = UriComponentsBuilder
                .fromUriString(
                        "https://graph.facebook.com/"
                                + graphApiVersion
                                + "/oauth/access_token"
                )
                .queryParam("client_id", appId)
                .queryParam("client_secret", appSecret)
                .queryParam("redirect_uri", redirectUri)
                .queryParam("code", code)
                .build()
                .encode()
                .toUriString();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                        "Meta token exchange failed. HTTP status: "
                                + response.statusCode()
                                + ". Meta response: "
                                + response.body()
                );
            }

            InstagramOAuthTokenResponse tokenResponse =
                    objectMapper.readValue(
                            response.body(),
                            InstagramOAuthTokenResponse.class
                    );

            if (tokenResponse.getAccessToken() == null
                    || tokenResponse.getAccessToken().isBlank()) {
                throw new IllegalStateException(
                        "Meta did not return an access token"
                );
            }

            return tokenResponse;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Meta token exchange was interrupted"
            );

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to communicate with Meta",
                    exception
            );
        }
    }
}
