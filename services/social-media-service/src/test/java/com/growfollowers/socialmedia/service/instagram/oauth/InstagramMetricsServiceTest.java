
package com.growfollowers.socialmedia.service.instagram.oauth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.InstagramBusinessIntegration;
import com.growfollowers.socialmedia.oauth.repository.InstagramBusinessIntegrationRepository;
import com.growfollowers.socialmedia.oauth.service.InstagramTokenEncryptionService;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstagramMetricsServiceTest {

    private SocialAccountRepository socialAccountRepository;
    private InstagramBusinessIntegrationRepository integrationRepository;
    private InstagramTokenEncryptionService encryptionService;
    private HttpClient httpClient;

    private InstagramMetricsService service;

    private static final Long USER_ID = 1L;
    private static final Long ACCOUNT_ID = 5L;
    private static final String BUSINESS_ID = "instagram-business-123";
    private static final String INSTAGRAM_ACCOUNT_ID = "17841400000000000";

    @BeforeEach
    void setUp() {
        socialAccountRepository = mock(SocialAccountRepository.class);
        integrationRepository = mock(InstagramBusinessIntegrationRepository.class);
        encryptionService = mock(InstagramTokenEncryptionService.class);
        httpClient = mock(HttpClient.class);

        service = new InstagramMetricsService(
                socialAccountRepository,
                integrationRepository,
                encryptionService,
                new ObjectMapper(),
                httpClient
        );
    }

    @Test
    void shouldMarkIntegrationAndAccountReconnectRequiredWhenTokenExpired() {

        SocialAccount account = createAccount();

        when(socialAccountRepository.findByIdAndUserId(
                ACCOUNT_ID,
                USER_ID
        )).thenReturn(Optional.of(account));

        when(socialAccountRepository.findByUserIdAndPlatformAndPlatformAccountId(
                USER_ID,
                Platform.INSTAGRAM,
                INSTAGRAM_ACCOUNT_ID
        )).thenReturn(Optional.of(account));

        InstagramBusinessIntegration integration = createIntegration();
        integration.setTokenExpiresAt(Instant.now().minusSeconds(60));

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID,
                BUSINESS_ID
        )).thenReturn(Optional.of(integration));

        assertThrows(
                ResponseStatusException.class,
                () -> service.getProfileMetrics(USER_ID, ACCOUNT_ID)
        );

        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        assertEquals("RECONNECT_REQUIRED", account.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
        verifyNoInteractions(encryptionService);
        verifyNoInteractions(httpClient);
    }

    @Test
    void shouldRequireReconnectWhenMetaReportsInvalidToken()
            throws Exception {

        SocialAccount account = createAccount();

        when(socialAccountRepository.findByIdAndUserId(
                ACCOUNT_ID,
                USER_ID
        )).thenReturn(Optional.of(account));

        when(socialAccountRepository.findByUserIdAndPlatformAndPlatformAccountId(
                USER_ID,
                Platform.INSTAGRAM,
                INSTAGRAM_ACCOUNT_ID
        )).thenReturn(Optional.of(account));

        InstagramBusinessIntegration integration = createIntegration();

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID,
                BUSINESS_ID
        )).thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-token"))
                .thenReturn("mock-access-token");

        @SuppressWarnings("unchecked")
        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(400);

        when(response.body()).thenReturn("""
                {
                    "error": {
                        "message": "Invalid OAuth access token.",
                        "type": "OAuthException",
                        "code": 190
                    }
                }
                """);

        when(httpClient.send(
                any(java.net.http.HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getProfileMetrics(USER_ID, ACCOUNT_ID)
        );

        assertEquals(401, exception.getStatusCode().value());
        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        assertEquals("RECONNECT_REQUIRED", account.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
    }

    private SocialAccount createAccount() {
        SocialAccount account = new SocialAccount();
        account.setId(ACCOUNT_ID);
        account.setUserId(USER_ID);
        account.setPlatform(Platform.INSTAGRAM);
        account.setPlatformAccountId(INSTAGRAM_ACCOUNT_ID);
        account.setBusinessId(BUSINESS_ID);
        account.setStatus("CONNECTED");
        return account;
    }

    private InstagramBusinessIntegration createIntegration() {
        InstagramBusinessIntegration integration =
                new InstagramBusinessIntegration();

        integration.setUserId(USER_ID);
        integration.setBusinessId(BUSINESS_ID);
        integration.setEncryptedAccessToken("encrypted-token");
        integration.setStatus("CONNECTED");

        return integration;
    }
}
