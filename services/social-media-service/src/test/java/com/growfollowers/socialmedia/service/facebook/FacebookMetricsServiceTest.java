
package com.growfollowers.socialmedia.service.facebook;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.oauth.service.InstagramTokenEncryptionService;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import org.mockito.ArgumentCaptor;

class FacebookMetricsServiceTest {

    private SocialAccountRepository socialAccountRepository;
    private FacebookPageIntegrationRepository integrationRepository;
    private InstagramTokenEncryptionService encryptionService;
    private HttpClient httpClient;

    private FacebookMetricsService service;

    private static final Long USER_ID = 4L;
    private static final Long ACCOUNT_ID = 9L;
    private static final String PAGE_ID = "1471336552737665";

    @BeforeEach
    void setUp() {
        socialAccountRepository = mock(SocialAccountRepository.class);
        integrationRepository = mock(FacebookPageIntegrationRepository.class);
        encryptionService = mock(InstagramTokenEncryptionService.class);
        httpClient = mock(HttpClient.class);

        service = new FacebookMetricsService(
                socialAccountRepository,
                integrationRepository,
                encryptionService,
                new ObjectMapper(),
                httpClient
        );

        ReflectionTestUtils.setField(
                service,
                "graphApiVersion",
                "v27.0"
        );

        when(encryptionService.decrypt("encrypted-token"))
                .thenReturn("test-token");
    }

    @Test
    void shouldReturnFollowersCountFromMetaResponse() throws Exception {
        mockConnectedAccount();
        mockMetaResponse(
                200,
                """
                {
                    "id": "1471336552737665",
                    "name": "GrowFollowers",
                    "followers_count": 1,
                    "fan_count": 123
                }
                """
        );

        Map<String, Long> metrics =
                service.getPageMetrics(USER_ID, ACCOUNT_ID);

        assertEquals(1L, metrics.get("followers"));

        // followers_count takes priority over fan_count.
        assertNull(metrics.get("following"));
        assertNull(metrics.get("totalPosts"));
    }

    @Test
    void shouldReturnNullWhenFollowersCountIsMissing()
            throws Exception {

        mockConnectedAccount();
        mockMetaResponse(
                200,
                """
                {
                    "id": "1471336552737665",
                    "name": "GrowFollowers",
                    "fan_count": 123
                }
                """
        );

        Map<String, Long> metrics =
                service.getPageMetrics(USER_ID, ACCOUNT_ID);

        assertEquals(123L, metrics.get("followers"));
    }

    @Test
    void shouldReturnNullWhenBothFollowerFieldsAreMissing()
            throws Exception {

        mockConnectedAccount();
        mockMetaResponse(
                200,
                """
                {
                    "id": "1471336552737665",
                    "name": "GrowFollowers"
                }
                """
        );

        Map<String, Long> metrics =
                service.getPageMetrics(USER_ID, ACCOUNT_ID);

        assertNull(metrics.get("followers"));
    }

    @Test
    void shouldRejectDifferentPageIdReturnedByMeta()
            throws Exception {

        mockConnectedAccount();
        mockMetaResponse(
                200,
                """
                {
                    "id": "999999999",
                    "name": "Another Page",
                    "followers_count": 100
                }
                """
        );

        assertThrows(
                ResponseStatusException.class,
                () -> service.getPageMetrics(USER_ID, ACCOUNT_ID)
        );
    }

    @Test
    void shouldRejectMetaErrorResponse() throws Exception {
        mockConnectedAccount();
        mockMetaResponse(
                400,
                """
                {
                    "error": {
                        "message": "Permission error",
                        "type": "OAuthException"
                    }
                }
                """
        );

        assertThrows(
                ResponseStatusException.class,
                () -> service.getPageMetrics(USER_ID, ACCOUNT_ID)
        );
    }

    @Test
    void shouldRequireReconnectWhenMetaReportsInvalidToken()
            throws Exception {

        mockConnectedAccount();

        SocialAccount account = new SocialAccount();
        account.setId(ACCOUNT_ID);
        account.setUserId(USER_ID);
        account.setPlatform(Platform.FACEBOOK);
        account.setPlatformAccountId(PAGE_ID);
        account.setStatus("CONNECTED");

        when(socialAccountRepository.findByUserIdAndPlatformAndPlatformAccountId(
                USER_ID,
                Platform.FACEBOOK,
                PAGE_ID
        )).thenReturn(Optional.of(account));

        FacebookPageIntegration integration =
                new FacebookPageIntegration();

        integration.setUserId(USER_ID);
        integration.setPageId(PAGE_ID);
        integration.setEncryptedAccessToken("encrypted-token");
        integration.setStatus("CONNECTED");

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID,
                PAGE_ID
        )).thenReturn(Optional.of(integration));

        mockMetaResponse(
                400,
                """
                {
                    "error": {
                        "message": "Invalid OAuth access token.",
                        "type": "OAuthException",
                        "code": 190
                    }
                }
                """
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getPageMetrics(USER_ID, ACCOUNT_ID)
        );

        assertEquals(401, exception.getStatusCode().value());
        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        assertEquals("RECONNECT_REQUIRED", account.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
    }

    @Test
    void shouldRejectAccountBelongingToAnotherUser() {
        when(socialAccountRepository.findByIdAndUserId(
                ACCOUNT_ID,
                USER_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> service.getPageMetrics(USER_ID, ACCOUNT_ID)
        );

        verifyNoInteractions(httpClient);
    }

    @Test
    void shouldMarkIntegrationAndAccountReconnectRequiredWhenTokenExpired() {
        mockConnectedAccount();

        SocialAccount account = new SocialAccount();
        account.setId(ACCOUNT_ID);
        account.setUserId(USER_ID);
        account.setPlatform(Platform.FACEBOOK);
        account.setPlatformAccountId(PAGE_ID);
        account.setStatus("CONNECTED");

        when(socialAccountRepository.findByIdAndUserId(
                ACCOUNT_ID,
                USER_ID
        )).thenReturn(Optional.of(account));

        when(socialAccountRepository.findByUserIdAndPlatformAndPlatformAccountId(
                USER_ID,
                Platform.FACEBOOK,
                PAGE_ID
        )).thenReturn(Optional.of(account));

        FacebookPageIntegration integration = new FacebookPageIntegration();
        integration.setUserId(USER_ID);
        integration.setPageId(PAGE_ID);
        integration.setStatus("CONNECTED");
        integration.setTokenExpiresAt(Instant.now().minusSeconds(60));

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID,
                PAGE_ID
        )).thenReturn(Optional.of(integration));

        assertThrows(
                ResponseStatusException.class,
                () -> service.getPageMetrics(USER_ID, ACCOUNT_ID)
        );

        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        assertEquals("RECONNECT_REQUIRED", account.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
        verifyNoInteractions(httpClient);
    }

    @Test
    void shouldRequireReconnectWhenEncryptedTokenIsMissing() {

        SocialAccount account = new SocialAccount();
        account.setId(ACCOUNT_ID);
        account.setUserId(USER_ID);
        account.setPlatform(Platform.FACEBOOK);
        account.setPlatformAccountId(PAGE_ID);
        account.setStatus("CONNECTED");

        FacebookPageIntegration integration =
                new FacebookPageIntegration();

        integration.setUserId(USER_ID);
        integration.setPageId(PAGE_ID);
        integration.setEncryptedAccessToken(null);
        integration.setStatus("CONNECTED");

        when(socialAccountRepository.findByIdAndUserId(
                ACCOUNT_ID, USER_ID
        )).thenReturn(Optional.of(account));

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID, PAGE_ID
        )).thenReturn(Optional.of(integration));

        when(socialAccountRepository.findByUserIdAndPlatformAndPlatformAccountId(
                USER_ID, Platform.FACEBOOK, PAGE_ID
        )).thenReturn(Optional.of(account));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getPageMetrics(USER_ID, ACCOUNT_ID)
        );

        assertEquals(401, exception.getStatusCode().value());
        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        assertEquals("RECONNECT_REQUIRED", account.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
        verifyNoInteractions(httpClient);
    }

    @Test
    void shouldRequireReconnectWhenTokenDecryptionFails() {

        SocialAccount account = new SocialAccount();
        account.setId(ACCOUNT_ID);
        account.setUserId(USER_ID);
        account.setPlatform(Platform.FACEBOOK);
        account.setPlatformAccountId(PAGE_ID);
        account.setStatus("CONNECTED");

        FacebookPageIntegration integration =
                new FacebookPageIntegration();

        integration.setUserId(USER_ID);
        integration.setPageId(PAGE_ID);
        integration.setEncryptedAccessToken("encrypted-token");
        integration.setStatus("CONNECTED");

        when(socialAccountRepository.findByIdAndUserId(
                ACCOUNT_ID, USER_ID
        )).thenReturn(Optional.of(account));

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID, PAGE_ID
        )).thenReturn(Optional.of(integration));

        when(socialAccountRepository.findByUserIdAndPlatformAndPlatformAccountId(
                USER_ID, Platform.FACEBOOK, PAGE_ID
        )).thenReturn(Optional.of(account));

        when(encryptionService.decrypt("encrypted-token"))
                .thenThrow(new IllegalStateException("Decryption failed"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getPageMetrics(USER_ID, ACCOUNT_ID)
        );

        assertEquals(401, exception.getStatusCode().value());
        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        assertEquals("RECONNECT_REQUIRED", account.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
        verifyNoInteractions(httpClient);
    }

    private void mockConnectedAccount() {
        SocialAccount account = new SocialAccount();
        account.setId(ACCOUNT_ID);
        account.setUserId(USER_ID);
        account.setPlatform(Platform.FACEBOOK);
        account.setPlatformAccountId(PAGE_ID);
        account.setUsername("GrowFollowers");

        when(socialAccountRepository.findByIdAndUserId(
                ACCOUNT_ID,
                USER_ID
        )).thenReturn(Optional.of(account));

        FacebookPageIntegration integration =
                new FacebookPageIntegration();

        integration.setUserId(USER_ID);
        integration.setPageId(PAGE_ID);
        integration.setPageName("GrowFollowers");
        integration.setEncryptedAccessToken("encrypted-token");
        integration.setStatus("CONNECTED");

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID,
                PAGE_ID
        )).thenReturn(Optional.of(integration));
    }

    private void mockMetaResponse(
            int statusCode,
            String body
    ) throws Exception {

        @SuppressWarnings("unchecked")
        HttpResponse<String> response =
                mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(statusCode);
        when(response.body()).thenReturn(body);

        when(httpClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);
    }

    private void mockTwoMetaResponses(
            int statusCode,
            String firstBody,
            String secondBody
    ) throws Exception {

        @SuppressWarnings("unchecked")
        HttpResponse<String> firstResponse = mock(HttpResponse.class);

        when(firstResponse.statusCode()).thenReturn(statusCode);
        when(firstResponse.body()).thenReturn(firstBody);

        @SuppressWarnings("unchecked")
        HttpResponse<String> secondResponse = mock(HttpResponse.class);

        when(secondResponse.statusCode()).thenReturn(statusCode);
        when(secondResponse.body()).thenReturn(secondBody);

        when(httpClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(firstResponse, secondResponse);
    }

    @Test
    void shouldSendAccessTokenInAuthorizationHeaderAndNotInUrl() throws Exception {
        mockConnectedAccount();

        mockMetaResponse(200, """
            {
                "id": "1471336552737665",
                "name": "GrowFollowers",
                "followers_count": 1
            }
            """);

        service.getPageMetrics(USER_ID, ACCOUNT_ID);

        ArgumentCaptor<HttpRequest> requestCaptor =
                ArgumentCaptor.forClass(HttpRequest.class);

        verify(httpClient, times(2)).send(
                requestCaptor.capture(),
                any(HttpResponse.BodyHandler.class)
        );

        for (HttpRequest request : requestCaptor.getAllValues()) {

            assertEquals(
                    "Bearer test-token",
                    request.headers()
                            .firstValue("Authorization")
                            .orElseThrow()
            );

            assertFalse(request.uri().toString().contains("test-token"));
            assertFalse(request.uri().toString().contains("access_token"));
        }

    }


    @Test
    void shouldReturnEngagementAndViewsFromMetaInsights() throws Exception {
        mockConnectedAccount();

        mockTwoMetaResponses(
                200,
                """
                {
                    "id": "1471336552737665",
                    "name": "GrowFollowers",
                    "followers_count": 1
                }
                """,
                """
                {
                    "data": [
                        {
                            "name": "page_post_engagements",
                            "period": "day",
                            "values": [
                                {
                                    "value": 12
                                }
                            ]
                        },
                        {
                            "name": "page_views_total",
                            "period": "day",
                            "values": [
                                {
                                    "value": 25
                                }
                            ]
                        }
                    ]
                }
                """
        );

        Map<String, Long> metrics =
                service.getPageMetrics(USER_ID, ACCOUNT_ID);

        assertEquals(12L, metrics.get("totalEngagements"));
        assertEquals(25L, metrics.get("totalViews"));
    }

}
