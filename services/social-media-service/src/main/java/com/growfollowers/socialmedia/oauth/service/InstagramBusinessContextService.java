
package com.growfollowers.socialmedia.oauth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.oauth.dto.InstagramBusinessContextResponse;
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
public class InstagramBusinessContextService {

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public InstagramBusinessContextService(ObjectMapper objectMapper) {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = objectMapper;
    }

    public InstagramBusinessContextResponse getBusinessContext(
            String accessToken
    ) {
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
                    + "/me?fields=client_business_id"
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

            InstagramBusinessContextResponse result =
                    objectMapper.readValue(
                            response.body(),
                            InstagramBusinessContextResponse.class
                    );

            if (result.getClientBusinessId() == null
                    || result.getClientBusinessId().isBlank()) {
                throw new IllegalStateException(
                        "Meta did not return a Business Portfolio ID."
                );
            }

            return result;

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not read the Meta business context response.",
                    exception
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "The Meta API request was interrupted.",
                    exception
            );
        }
    }
}
