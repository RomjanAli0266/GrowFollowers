
package com.growfollowers.socialmedia.service.instagram.oauth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.InstagramBusinessIntegration;
import com.growfollowers.socialmedia.oauth.repository.InstagramBusinessIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.growfollowers.socialmedia.oauth.service.InstagramTokenEncryptionService;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class InstagramMetricsService {

    private final SocialAccountRepository socialAccountRepository;
    private final InstagramBusinessIntegrationRepository integrationRepository;
    private final InstagramTokenEncryptionService encryptionService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    public InstagramMetricsService(
            SocialAccountRepository socialAccountRepository,
            InstagramBusinessIntegrationRepository integrationRepository,
            InstagramTokenEncryptionService encryptionService,
            ObjectMapper objectMapper) {

        this.socialAccountRepository = socialAccountRepository;
        this.integrationRepository = integrationRepository;
        this.encryptionService = encryptionService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    public Map<String, Long> getProfileMetrics(
            Long userId,
            Long socialAccountId) {

        SocialAccount account = socialAccountRepository
                .findByIdAndUserId(socialAccountId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Instagram account not found."
                ));

        if (account.getPlatform() != Platform.INSTAGRAM) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The requested account is not an Instagram account."
            );
        }

        if (account.getBusinessId() == null
                || account.getBusinessId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Instagram business integration is missing."
            );
        }

        InstagramBusinessIntegration integration =
                integrationRepository
                        .findByUserIdAndBusinessId(
                                userId,
                                account.getBusinessId()
                        )
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Instagram integration not found."
                        ));

        if (!"CONNECTED".equalsIgnoreCase(integration.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Instagram integration is not connected."
            );
        }

        if (integration.getTokenExpiresAt() != null
                && !integration.getTokenExpiresAt().isAfter(
                java.time.Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Instagram access token has expired. Reconnect your account."
            );
        }

        String accessToken = encryptionService.decrypt(
                integration.getEncryptedAccessToken()
        );

        String encodedToken = URLEncoder.encode(
                accessToken,
                StandardCharsets.UTF_8
        );

        String url = "https://graph.facebook.com/"
                + graphApiVersion
                + "/"
                + account.getPlatformAccountId()
                + "?fields=id,username,followers_count,follows_count,media_count"
                + "&access_token="
                + encodedToken;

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

            JsonNode body = objectMapper.readTree(response.body());

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                String message = body.path("error")
                        .path("message")
                        .asText("Meta API request failed.");

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Instagram metrics request failed: " + message
                );
            }

            Map<String, Long> metrics = new LinkedHashMap<>();

            metrics.put("followers", readMetric(body, "followers_count"));
            metrics.put("following", readMetric(body, "follows_count"));
            metrics.put("totalPosts", readMetric(body, "media_count"));

            return metrics;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Instagram metrics request was interrupted."
            );

        } catch (ResponseStatusException exception) {
            throw exception;

        } catch (Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to retrieve Instagram profile metrics."
            );
        }
    }

    private Long readMetric(JsonNode body, String field) {
        JsonNode value = body.get(field);

        return value != null && value.isNumber()
                ? value.longValue()
                : null;
    }
}
