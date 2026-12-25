package com.growfollowers.socialmedia.service.facebook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.oauth.service.InstagramTokenEncryptionService;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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

    private static final Logger logger =
            LoggerFactory.getLogger(FacebookMetricsService.class);

    private final SocialAccountRepository socialAccountRepository;
    private final FacebookPageIntegrationRepository integrationRepository;
    private final InstagramTokenEncryptionService encryptionService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    @Autowired
    public FacebookMetricsService(
            SocialAccountRepository socialAccountRepository,
            FacebookPageIntegrationRepository integrationRepository,
            InstagramTokenEncryptionService encryptionService,
            ObjectMapper objectMapper) {

        this(
                socialAccountRepository,
                integrationRepository,
                encryptionService,
                objectMapper,
                HttpClient.newHttpClient()
        );
    }

    public FacebookMetricsService(
            SocialAccountRepository socialAccountRepository,
            FacebookPageIntegrationRepository integrationRepository,
            InstagramTokenEncryptionService encryptionService,
            ObjectMapper objectMapper,
            HttpClient httpClient) {

        this.socialAccountRepository = socialAccountRepository;
        this.integrationRepository = integrationRepository;
        this.encryptionService = encryptionService;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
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

        FacebookPageIntegration integration =
                getConnectedIntegration(
                        userId,
                        account.getPlatformAccountId()
                );

        return fetchPageMetrics(integration);
    }

    public boolean validatePageIntegration(
            Long userId,
            String pageId) {

        FacebookPageIntegration integration =
                getConnectedIntegration(userId, pageId);

        fetchPageMetrics(integration);

        return true;
    }

    private FacebookPageIntegration getConnectedIntegration(
            Long userId,
            String pageId) {

        if (pageId == null || !pageId.trim().matches("\\d{1,100}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid Facebook Page ID."
            );
        }

        String normalizedPageId = pageId.trim();

        FacebookPageIntegration integration =
                integrationRepository
                        .findByUserIdAndPageId(userId, normalizedPageId)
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

            markReconnectRequired(integration);

            throw new ReconnectRequiredException(
                    HttpStatus.UNAUTHORIZED,
                    "Facebook Page access token has expired. Reconnect your Page."
            );
        }

        return integration;
    }

    private void markReconnectRequired(
            FacebookPageIntegration integration) {

        integration.setStatus("RECONNECT_REQUIRED");
        integrationRepository.save(integration);

        socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        integration.getUserId(),
                        Platform.FACEBOOK,
                        integration.getPageId()
                )
                .ifPresent(account -> {
                    account.setStatus("RECONNECT_REQUIRED");
                    socialAccountRepository.save(account);
                });

        logger.warn(
                "Facebook Page requires reconnection. userId={}, pageId={}",
                integration.getUserId(),
                integration.getPageId()
        );
    }

    private Map<String, Long> fetchPageMetrics(
            FacebookPageIntegration integration) {

        String encryptedToken = integration.getEncryptedAccessToken();

        if (encryptedToken == null || encryptedToken.isBlank()) {

            markReconnectRequired(integration);

            throw new ReconnectRequiredException(
                    HttpStatus.UNAUTHORIZED,
                    "Facebook Page access token is unavailable. Reconnect your Page."
            );
        }

        String accessToken;

        try {
            accessToken = encryptionService.decrypt(encryptedToken);
        } catch (RuntimeException exception) {

            markReconnectRequired(integration);

            throw new ReconnectRequiredException(
                    HttpStatus.UNAUTHORIZED,
                    "Facebook Page access token could not be decrypted. Reconnect your Page."
            );
        }

        if (accessToken == null || accessToken.isBlank()) {

            markReconnectRequired(integration);

            throw new ReconnectRequiredException(
                    HttpStatus.UNAUTHORIZED,
                    "Facebook Page access token is unavailable. Reconnect your Page."
            );
        }

        String encodedToken = URLEncoder.encode(
                accessToken,
                StandardCharsets.UTF_8
        );

        String url = "https://graph.facebook.com/"
                + graphApiVersion
                + "/"
                + integration.getPageId()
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

                JsonNode error = body.path("error");

                String errorType = error.path("type").asText("");
                int errorCode = error.path("code").asInt(-1);
                int errorSubcode = error.path("error_subcode").asInt(-1);

                boolean invalidToken =
                        "OAuthException".equalsIgnoreCase(errorType)
                                && (errorCode == 190
                                || errorSubcode == 458
                                || errorSubcode == 463
                                || errorSubcode == 467);

                if (invalidToken) {
                    markReconnectRequired(integration);

                    throw new ReconnectRequiredException(
                            HttpStatus.UNAUTHORIZED,
                            "Facebook access token is invalid. Reconnect your Page."
                    );
                }

                logger.warn(
                        "Facebook metrics request failed: HTTP={}, pageId={}",
                        response.statusCode(),
                        integration.getPageId()
                );

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Facebook metrics request failed."
                );
            }

            String returnedPageId = body.path("id").asText();

            if (!integration.getPageId().equals(returnedPageId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Meta returned a different Facebook Page ID."
                );
            }

            Long followersCount = readMetric(body, "followers_count");

            Map<String, Long> metrics = new LinkedHashMap<>();

            metrics.put("followers", followersCount);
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
            logger.error(
                    "Unable to retrieve Facebook Page metrics for pageId={}",
                    integration.getPageId(),
                    exception
            );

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

    public static class ReconnectRequiredException
            extends ResponseStatusException {

        public ReconnectRequiredException(
                HttpStatus status,
                String reason) {
            super(status, reason);
        }
    }
}
