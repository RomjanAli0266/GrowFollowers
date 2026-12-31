package com.growfollowers.socialmedia.oauth.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;

@Service
public class InstagramPermissionDiagnosticService {

    private static final Logger logger =
            LoggerFactory.getLogger(InstagramPermissionDiagnosticService.class);

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    @Autowired
    public InstagramPermissionDiagnosticService(ObjectMapper objectMapper) {
        this(objectMapper, HttpClient.newHttpClient());
    }

    InstagramPermissionDiagnosticService(
            ObjectMapper objectMapper,
            HttpClient httpClient) {

        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    public void diagnose(String accessToken) {

        if (accessToken == null || accessToken.isBlank()) {
            logger.warn("Instagram permission diagnostic skipped: token unavailable.");
            return;
        }

        try {
            String url = "https://graph.facebook.com/"
                    + graphApiVersion
                    + "/me/permissions";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + accessToken)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                logger.warn(
                        "Instagram permission diagnostic failed. HTTP={}",
                        response.statusCode()
                );
                return;
            }

            JsonNode permissions = objectMapper
                    .readTree(response.body())
                    .path("data");

            if (!permissions.isArray()) {
                logger.warn(
                        "Instagram permission diagnostic returned an unexpected response."
                );
                return;
            }

            Map<String, String> permissionStatuses = new HashMap<>();

            for (JsonNode permission : permissions) {

                String name = permission.path("permission").asText("unknown");
                String status = permission.path("status").asText("unknown");

                permissionStatuses.put(name, status);

                logger.info(
                        "Instagram permission: name={}, status={}",
                        name,
                        status
                );
            }

            String insightsStatus = permissionStatuses.getOrDefault(
                    "instagram_manage_insights",
                    "not_returned"
            );

            if (!"granted".equalsIgnoreCase(insightsStatus)) {
                logger.warn(
                        "Instagram Insights permission is not granted. status={}",
                        insightsStatus
                );
            } else {
                logger.info("Instagram Insights permission is granted.");
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            logger.warn("Instagram permission diagnostic was interrupted.");

        } catch (Exception exception) {

            logger.warn(
                    "Instagram permission diagnostic failed. ErrorType={}",
                    exception.getClass().getSimpleName()
            );
        }
    }
}