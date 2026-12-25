
package com.growfollowers.socialmedia.oauth.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.oauth.dto.InstagramBusinessAccountResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

@Service
public class InstagramBusinessAccountService {

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    @Autowired
    public InstagramBusinessAccountService(ObjectMapper objectMapper) {
        this(objectMapper, HttpClient.newHttpClient());
    }

    InstagramBusinessAccountService(
            ObjectMapper objectMapper,
            HttpClient httpClient) {

        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    public InstagramBusinessAccountResponse getAssignedAccounts(
            String accessToken) {

        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Instagram access token is missing."
            );
        }

        try {
            String encodedToken = URLEncoder.encode(
                    accessToken,
                    StandardCharsets.UTF_8
            );

            String url = "https://graph.facebook.com/"
                    + graphApiVersion
                    + "/me/assigned_instagram_accounts"
                    + "?fields=id,username"
                    + "&access_token="
                    + encodedToken;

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

                throw createMetaApiException(
                        response.statusCode(),
                        response.body()
                );
            }

            InstagramBusinessAccountResponse result =
                    objectMapper.readValue(
                            response.body(),
                            InstagramBusinessAccountResponse.class
                    );

            if (result.getData() == null) {
                throw new IllegalStateException(
                        "Meta did not return an Instagram account list."
                );
            }

            return result;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new MetaApiException(
                    false,
                    "The Meta Graph API request was interrupted.",
                    exception
            );

        } catch (IOException exception) {
            throw new MetaApiException(
                    false,
                    "Could not read the Meta Graph API response.",
                    exception
            );
        }
    }

    private MetaApiException createMetaApiException(
            int statusCode,
            String responseBody) {

        boolean invalidToken = false;

        try {
            JsonNode error = objectMapper
                    .readTree(responseBody)
                    .path("error");

            String errorType = error.path("type").asText("");
            int errorCode = error.path("code").asInt(-1);
            int errorSubcode = error.path("error_subcode").asInt(-1);

            invalidToken =
                    "OAuthException".equalsIgnoreCase(errorType)
                            && (errorCode == 190
                            || errorSubcode == 458
                            || errorSubcode == 463
                            || errorSubcode == 467);

        } catch (Exception ignored) {
            // An unreadable error body is treated as a generic Meta failure.
        }

        return new MetaApiException(
                invalidToken,
                "Meta Graph API request failed with HTTP " + statusCode + "."
        );
    }

    public static class MetaApiException extends RuntimeException {

        private final boolean invalidAccessToken;

        public MetaApiException(
                boolean invalidAccessToken,
                String message) {
            super(message);
            this.invalidAccessToken = invalidAccessToken;
        }

        public MetaApiException(
                boolean invalidAccessToken,
                String message,
                Throwable cause) {
            super(message, cause);
            this.invalidAccessToken = invalidAccessToken;
        }

        public boolean isInvalidAccessToken() {
            return invalidAccessToken;
        }
    }
}
