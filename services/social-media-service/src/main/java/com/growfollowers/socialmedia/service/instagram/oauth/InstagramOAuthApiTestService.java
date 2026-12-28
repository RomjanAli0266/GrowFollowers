
package com.growfollowers.socialmedia.service.instagram.oauth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.InstagramBusinessIntegration;
import com.growfollowers.socialmedia.oauth.repository.InstagramBusinessIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;
import com.growfollowers.socialmedia.oauth.service.InstagramTokenEncryptionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.springframework.context.annotation.Profile;


@Service
@Profile("local")
public class InstagramOAuthApiTestService {

    private final InstagramBusinessIntegrationRepository integrationRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final InstagramTokenEncryptionService encryptionService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${meta.graph-api-version}")
    private String graphApiVersion;

    private static final Logger log =
            LoggerFactory.getLogger(InstagramOAuthApiTestService.class);

    public InstagramOAuthApiTestService(
            InstagramBusinessIntegrationRepository integrationRepository,
            SocialAccountRepository socialAccountRepository,
            InstagramTokenEncryptionService encryptionService,
            ObjectMapper objectMapper) {

        this.integrationRepository = integrationRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.encryptionService = encryptionService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newHttpClient();
    }

    public JsonNode getInstagramProfile(Long userId, Long accountId) {

        SocialAccount account = socialAccountRepository
                .findByIdAndUserId(accountId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Instagram account not found."
                        )
                );

        if (account.getPlatform() == null
                || !account.getPlatform().name().equals("INSTAGRAM")) {
            throw new IllegalArgumentException(
                    "The selected account is not an Instagram account."
            );
        }

        String businessId = account.getBusinessId();

        InstagramBusinessIntegration integration =
                integrationRepository
                        .findByUserIdAndBusinessId(userId, businessId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Instagram integration not found."
                                )
                        );

        String accessToken = encryptionService.decrypt(
                integration.getEncryptedAccessToken()
        );

        try {
            String url = "https://graph.facebook.com/"
                    + graphApiVersion
                    + "/"
                    + account.getPlatformAccountId()
                    + "?fields=id,username"
                    + "&access_token="
                    + java.net.URLEncoder.encode(
                    accessToken,
                    java.nio.charset.StandardCharsets.UTF_8
            );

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
                        "Instagram API request failed. HTTP status: "
                                + response.statusCode()
                );
            }

            return objectMapper.readTree(response.body());

        } catch (Exception exception) {
            if (exception instanceof IllegalStateException) {
                throw (IllegalStateException) exception;
            }

            throw new IllegalStateException(
                    "Unable to retrieve Instagram profile.",
                    exception
            );
        }
    }


    public JsonNode getInstagramAccountInsights(Long userId, Long accountId) {

        SocialAccount account = socialAccountRepository
                .findByIdAndUserId(accountId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Instagram account not found."
                        )
                );

        if (account.getPlatform() == null
                || !account.getPlatform().name().equals("INSTAGRAM")) {
            throw new IllegalArgumentException(
                    "The selected account is not an Instagram account."
            );
        }

        InstagramBusinessIntegration integration =
                integrationRepository
                        .findByUserIdAndBusinessId(
                                userId,
                                account.getBusinessId()
                        )
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Instagram integration not found."
                                )
                        );

        String accessToken = encryptionService.decrypt(
                integration.getEncryptedAccessToken()
        );

        try {
            long until = java.time.Instant.now().getEpochSecond();

            long since = java.time.Instant.now()
                    .minus(30, java.time.temporal.ChronoUnit.DAYS)
                    .getEpochSecond();


            String metrics = "profile_views,website_clicks,"
                    + "accounts_engaged,total_interactions";

            String encodedMetrics = java.net.URLEncoder.encode(
                    metrics,
                    java.nio.charset.StandardCharsets.UTF_8
            );

            String url = "https://graph.facebook.com/"
                    + graphApiVersion
                    + "/"
                    + account.getPlatformAccountId()
                    + "/insights"
                    + "?metric=" + encodedMetrics
                    + "&metric_type=total_value"
                    + "&period=day"
                    + "&since=" + since
                    + "&until=" + until
                    + "&access_token="
                    + java.net.URLEncoder.encode(
                    accessToken,
                    java.nio.charset.StandardCharsets.UTF_8
            );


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

            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                        "Instagram Insights API failed. HTTP "
                                + response.statusCode()
                                + ": "
                                + responseBody.path("error")
                                .path("message").asText()
                );
            }

            if (responseBody instanceof ObjectNode objectNode) {
                objectNode.remove("paging");
            }

            return responseBody;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Instagram Insights request was interrupted.",
                    e
            );

        } catch (Exception e) {
            log.error(
                    "Instagram Insights API error. ErrorType={}",
                    e.getClass().getSimpleName()
            );

            if (e instanceof IllegalStateException) {
                throw (IllegalStateException) e;
            }

            throw new IllegalStateException(
                    "Unable to retrieve Instagram account insights.",
                    e
            );
        }
    }


    public JsonNode getInstagramReach(Long userId, Long accountId) {

        SocialAccount account = socialAccountRepository
                .findByIdAndUserId(accountId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Instagram account not found.")
                );

        if (account.getPlatform() == null
                || !account.getPlatform().name().equals("INSTAGRAM")) {
            throw new IllegalArgumentException(
                    "The selected account is not an Instagram account."
            );
        }

        InstagramBusinessIntegration integration =
                integrationRepository.findByUserIdAndBusinessId(
                        userId,
                        account.getBusinessId()
                ).orElseThrow(() ->
                        new IllegalStateException("Instagram integration not found.")
                );

        String accessToken = encryptionService.decrypt(
                integration.getEncryptedAccessToken()
        );

        try {
            String url = "https://graph.facebook.com/"
                    + graphApiVersion
                    + "/"
                    + account.getPlatformAccountId()
                    + "/insights"
                    + "?metric=reach"
                    + "&period=day"
                    + "&access_token="
                    + java.net.URLEncoder.encode(
                    accessToken,
                    java.nio.charset.StandardCharsets.UTF_8
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            JsonNode responseBody = objectMapper.readTree(response.body());

            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                        "Instagram Reach API failed. HTTP "
                                + response.statusCode()
                                + ": "
                                + responseBody.path("error")
                                .path("message").asText()
                );
            }

            if (responseBody instanceof ObjectNode objectNode) {
                objectNode.remove("paging");
            }
            return responseBody;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Instagram Reach request was interrupted.", e);

        } catch (Exception e) {
            log.error(
                    "Instagram Reach API error. ErrorType={}",
                    e.getClass().getSimpleName()
            );
            throw new IllegalStateException("Unable to retrieve Instagram reach.", e);
        }
    }


}
