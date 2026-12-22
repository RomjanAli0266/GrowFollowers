
package com.growfollowers.socialmedia.oauth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.oauth.dto.InstagramBusinessAccountResponse;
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

    public InstagramBusinessAccountService(ObjectMapper objectMapper) {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = objectMapper;
    }

    public InstagramBusinessAccountResponse getAssignedAccounts(
            String accessToken
    ) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("Instagram access token is missing.");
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
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                        "Meta Graph API returned HTTP "
                                + response.statusCode()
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

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not read the Meta Graph API response.",
                    exception
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "The Meta Graph API request was interrupted.",
                    exception
            );
        }
    }
}
