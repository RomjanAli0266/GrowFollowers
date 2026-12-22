package com.growfollowers.socialmedia.service.instagram;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
public class InstagramApiService {

    @Value("${instagram.graph-api-version}")
    private String graphApiVersion;

    @Value("${instagram.account-id}")
    private String instagramAccountId;

    @Value("${instagram.access-token:}")
    private String accessToken;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public InstagramApiService(ObjectMapper objectMapper) {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = objectMapper;
    }

    public JsonNode getMyInstagramProfile() {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException(
                    "Instagram access token is not configured."
            );
        }

        try {
            String encodedToken = URLEncoder.encode(
                    accessToken.trim(),
                    StandardCharsets.UTF_8
            );

            String url = "https://graph.facebook.com/"
                    + graphApiVersion + "/"
                    + instagramAccountId
                    + "?fields=id,username"
                    + "&access_token=" + encodedToken;

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            JsonNode responseBody = objectMapper.readTree(
                    response.body()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Instagram API request failed. HTTP "
                                + response.statusCode()
                );
            }

            return responseBody;

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not communicate with Instagram API.", e
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Instagram API request was interrupted.", e
            );
        }
    }
}
