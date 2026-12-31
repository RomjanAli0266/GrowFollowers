
package com.growfollowers.socialmedia.service.instagram.oauth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.InstagramBusinessIntegration;
import com.growfollowers.socialmedia.oauth.repository.InstagramBusinessIntegrationRepository;
import com.growfollowers.socialmedia.oauth.service.InstagramTokenEncryptionService;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
public class InstagramMetricsService {

    private static final Logger logger =
            LoggerFactory.getLogger(InstagramMetricsService.class);

    private final SocialAccountRepository socialAccountRepository;
    private final InstagramBusinessIntegrationRepository integrationRepository;
    private final InstagramTokenEncryptionService encryptionService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    @Autowired
    public InstagramMetricsService(
            SocialAccountRepository socialAccountRepository,
            InstagramBusinessIntegrationRepository integrationRepository,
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

    InstagramMetricsService(
            SocialAccountRepository socialAccountRepository,
            InstagramBusinessIntegrationRepository integrationRepository,
            InstagramTokenEncryptionService encryptionService,
            ObjectMapper objectMapper,
            HttpClient httpClient) {

        this.socialAccountRepository = socialAccountRepository;
        this.integrationRepository = integrationRepository;
        this.encryptionService = encryptionService;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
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
                && !integration.getTokenExpiresAt().isAfter(Instant.now())) {

            markReconnectRequired(integration, account);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Instagram access token has expired. Reconnect your account."
            );
        }

        String encryptedToken = integration.getEncryptedAccessToken();

        if (encryptedToken == null || encryptedToken.isBlank()) {
            markReconnectRequired(integration, account);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Instagram access token is unavailable. Reconnect your account."
            );
        }

        String accessToken;

        try {
            accessToken = encryptionService.decrypt(encryptedToken);
        } catch (RuntimeException exception) {
            markReconnectRequired(integration, account);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Instagram access token could not be decrypted. Reconnect your account."
            );
        }

        if (accessToken == null || accessToken.isBlank()) {
            markReconnectRequired(integration, account);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Instagram access token is unavailable. Reconnect your account."
            );
        }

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
                    markReconnectRequired(integration, account);

                    throw new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Instagram access token is invalid. Reconnect your account."
                    );
                }

                logger.warn(
                        "Instagram metrics request failed: HTTP={}, socialAccountId={}",
                        response.statusCode(),
                        socialAccountId
                );

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Instagram metrics request failed."
                );
            }

            String returnedAccountId = body.path("id").asText();

            if (!Objects.equals(
                    account.getPlatformAccountId(),
                    returnedAccountId
            )) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Meta returned a different Instagram account ID."
                );
            }

            Map<String, Long> metrics = new LinkedHashMap<>();

            metrics.put("followers", readMetric(body, "followers_count"));
            metrics.put("following", readMetric(body, "follows_count"));
            metrics.put("totalPosts", readMetric(body, "media_count"));

// Fetch and merge Instagram account-level insights.
            try {
                Map<String, Long> insights = getAccountInsights(
                        accessToken,
                        account.getPlatformAccountId()
                );

                metrics.putAll(insights);

            } catch (ResponseStatusException exception) {
                logger.warn(
                        "Instagram insights unavailable. Profile metrics will still be returned. accountId={}",
                        socialAccountId
                );
            }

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



    public Map<String, Long> getAccountInsights(
            String accessToken,
            String instagramAccountId) {

        long until = Instant.now().getEpochSecond();
        long since = Instant.now()
                .minusSeconds(30L * 24 * 60 * 60)
                .getEpochSecond();

        String metrics = "reach,views,accounts_engaged,total_interactions,likes,comments,shares";

        String url = "https://graph.facebook.com/"
                + graphApiVersion
                + "/"
                + instagramAccountId
                + "/insights"
                + "?metric=" + metrics
                + "&period=day"
                + "&metric_type=total_value"
                + "&since=" + since
                + "&until=" + until
                + "&access_token="
                + URLEncoder.encode(accessToken, StandardCharsets.UTF_8);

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

                logger.warn(
                        "Instagram account insights failed: HTTP={}, response={}",
                        response.statusCode(),
                        response.body()
                );

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Unable to retrieve Instagram account insights."
                );
            }

            Map<String, Long> insights = new LinkedHashMap<>();

            JsonNode data = body.path("data");

            if (data.isArray()) {
                for (JsonNode metric : data) {

                    String name = metric.path("name").asText();

                    JsonNode value = metric.path("total_value")
                            .path("value");

                    if (value.isNumber()) {
                        insights.put(name, value.longValue());
                    } else {
                        JsonNode values = metric.path("values");

                        if (values.isArray() && !values.isEmpty()) {
                            JsonNode latestValue = values
                                    .get(values.size() - 1)
                                    .path("value");

                            if (latestValue.isNumber()) {
                                insights.put(name, latestValue.longValue());
                            }
                        }
                    }
                }
            }

            logger.info(
                    "Instagram account insights retrieved successfully. Values={}",
                    insights
            );

            return insights;

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Instagram insights request was interrupted."
            );

        } catch (ResponseStatusException exception) {
            throw exception;

        } catch (Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to retrieve Instagram account insights."
            );
        }
    }

    private void markReconnectRequired(
            InstagramBusinessIntegration integration,
            SocialAccount account) {

        integration.setStatus("RECONNECT_REQUIRED");
        integrationRepository.save(integration);

        socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        integration.getUserId(),
                        Platform.INSTAGRAM,
                        account.getPlatformAccountId()
                )
                .ifPresent(socialAccount -> {
                    socialAccount.setStatus("RECONNECT_REQUIRED");
                    socialAccountRepository.save(socialAccount);
                });

        logger.warn(
                "Instagram account requires reconnection. userId={}, socialAccountId={}",
                integration.getUserId(),
                account.getId()
        );
    }

    private Long readMetric(JsonNode body, String field) {
        JsonNode value = body.get(field);

        return value != null && value.isNumber()
                ? value.longValue()
                : null;
    }
}
