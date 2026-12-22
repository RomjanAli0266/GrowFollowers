
package com.growfollowers.socialmedia.service.facebook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.oauth.service.InstagramTokenEncryptionService;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class FacebookMetricsService {

    private final SocialAccountRepository socialAccountRepository;
    private final FacebookPageIntegrationRepository integrationRepository;
    private final InstagramTokenEncryptionService encryptionService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    public FacebookMetricsService(
            SocialAccountRepository socialAccountRepository,
            FacebookPageIntegrationRepository integrationRepository,
            InstagramTokenEncryptionService encryptionService,
            ObjectMapper objectMapper) {

        this.socialAccountRepository = socialAccountRepository;
        this.integrationRepository = integrationRepository;
        this.encryptionService = encryptionService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    public Map<String, Long> getPageMetrics(
            Long userId,
            Long socialAccountId) {

        SocialAccount account = socialAccountRepository
                .findByIdAndUserId(socialAccountId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Facebook Page not found."
                ));

        if (account.getPlatform() != Platform.FACEBOOK) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The requested account is not a Facebook Page."
            );
        }

        String pageId = account.getPlatformAccountId();

        FacebookPageIntegration integration =
                integrationRepository
                        .findByUserIdAndPageId(userId, pageId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Facebook Page integration not found."
                        ));

        if (!"CONNECTED".equalsIgnoreCase(integration.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Facebook Page integration is not connected."
            );
        }

        if (integration.getTokenExpiresAt() != null
                && !integration.getTokenExpiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Facebook Page access token has expired. Reconnect your Page."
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
                + pageId
                + "?fields=id,name,followers_count,fan_count"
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
                        "Facebook metrics request failed: " + message
                );
            }

            Map<String, Long> metrics = new LinkedHashMap<>();

            metrics.put("followers",
                    readMetric(body, "followers_count"));

            // These metrics are not supplied by this Page profile endpoint.
            // Keep them null rather than inventing values.
            metrics.put("following", null);
            metrics.put("totalPosts", null);
            metrics.put("totalLikes", null);
            metrics.put("totalComments", null);
            metrics.put("totalShares", null);
            metrics.put("totalViews", null);

            return metrics;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Facebook metrics request was interrupted."
            );

        } catch (ResponseStatusException exception) {
            throw exception;

        } catch (Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to retrieve Facebook Page metrics."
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
