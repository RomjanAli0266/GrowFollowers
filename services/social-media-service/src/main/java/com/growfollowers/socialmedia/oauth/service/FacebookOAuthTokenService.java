
package com.growfollowers.socialmedia.oauth.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.oauth.dto.FacebookOAuthTokenResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;

@Service
public class FacebookOAuthTokenService {

    private static final Logger log =
            LoggerFactory.getLogger(FacebookOAuthTokenService.class);

    @Value("${meta.app-id}")
    private String appId;

    @Value("${meta.app-secret}")
    private String appSecret;

    @Value("${meta.facebook.redirect-uri}")
    private String redirectUri;

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public FacebookOAuthTokenService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    public FacebookOAuthTokenResponse exchangeCode(String code) {

        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException(
                    "Facebook authorization code is missing."
            );
        }

        try {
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

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Meta rejected the Facebook authorization code. HTTP "
                                + response.statusCode()
                );
            }

            FacebookOAuthTokenResponse tokenResponse =
                    objectMapper.readValue(
                            response.body(),
                            FacebookOAuthTokenResponse.class
                    );

            if (tokenResponse.getAccessToken() == null
                    || tokenResponse.getAccessToken().isBlank()) {
                throw new IllegalStateException(
                        "Meta did not return a Facebook access token."
                );
            }

            logGrantedPermissions(tokenResponse.getAccessToken());

            return tokenResponse;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Facebook token exchange was interrupted."
            );

        } catch (Exception exception) {
            if (exception instanceof IllegalStateException) {
                throw (IllegalStateException) exception;
            }

            throw new IllegalStateException(
                    "Unable to exchange Facebook authorization code.",
                    exception
            );
        }
    }

    /**
     * Inspects a Facebook Page access token using Meta's debug_token endpoint.
     *
     * @return token expiry as an Instant, or null when Meta reports no expiry.
     */
    public Instant inspectPageToken(String pageAccessToken) {

        if (pageAccessToken == null || pageAccessToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Facebook Page access token is missing."
            );
        }

        if (appId == null || appId.isBlank()
                || appSecret == null || appSecret.isBlank()) {
            throw new IllegalStateException(
                    "Facebook app credentials are not configured."
            );
        }

        try {
            String appAccessToken = appId + "|" + appSecret;

            String url = UriComponentsBuilder
                    .fromUriString(
                            "https://graph.facebook.com/"
                                    + graphApiVersion
                                    + "/debug_token"
                    )
                    .queryParam("input_token", pageAccessToken)
                    .queryParam("access_token", appAccessToken)
                    .build()
                    .encode()
                    .toUriString();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Meta could not inspect the Facebook Page token. HTTP "
                                + response.statusCode()
                );
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode data = root.path("data");

            if (data.isMissingNode() || data.isNull()) {
                throw new IllegalStateException(
                        "Meta returned no Facebook Page token inspection data."
                );
            }

            boolean valid = data.path("is_valid").asBoolean(false);

            if (!valid) {
                throw new IllegalStateException(
                        "Meta reports that the Facebook Page token is invalid."
                );
            }

            String tokenAppId = data.path("app_id").asText("");

            if (!appId.equals(tokenAppId)) {
                throw new IllegalStateException(
                        "Facebook Page token belongs to a different Meta app."
                );
            }

            long expiresAt = data.path("expires_at").asLong(0L);

            if (expiresAt <= 0) {
                log.info(
                        "Facebook Page token is valid and has no reported expiry."
                );
                return null;
            }

            Instant expiry = Instant.ofEpochSecond(expiresAt);

            log.info(
                    "Facebook Page token inspection completed. Expiry={}",
                    expiry
            );

            return expiry;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Facebook Page token inspection was interrupted."
            );

        } catch (Exception exception) {
            if (exception instanceof IllegalStateException) {
                throw (IllegalStateException) exception;
            }

            throw new IllegalStateException(
                    "Unable to inspect Facebook Page access token.",
                    exception
            );
        }
    }

    private void logGrantedPermissions(String accessToken) {

        try {
            String url = UriComponentsBuilder
                    .fromUriString(
                            "https://graph.facebook.com/"
                                    + graphApiVersion
                                    + "/me/permissions"
                    )
                    .queryParam("access_token", accessToken)
                    .build()
                    .encode()
                    .toUriString();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                log.warn(
                        "Facebook permission diagnostic failed. HTTP={}",
                        response.statusCode()
                );
                return;
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode permissions = root.path("data");

            if (!permissions.isArray()) {
                log.warn(
                        "Facebook permission diagnostic returned an unexpected response."
                );
                return;
            }

            log.info("Facebook OAuth permission diagnostic started.");

            for (JsonNode permission : permissions) {
                String name = permission.path("permission").asText("unknown");
                String status = permission.path("status").asText("unknown");

                log.info(
                        "Facebook permission: name={}, status={}",
                        name,
                        status
                );
            }

            log.info("Facebook OAuth permission diagnostic completed.");

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            log.warn(
                    "Facebook permission diagnostic was interrupted."
            );

        } catch (Exception exception) {
            log.warn(
                    "Facebook permission diagnostic could not be completed. ErrorType={}",
                    exception.getClass().getSimpleName()
            );
        }
    }
}
