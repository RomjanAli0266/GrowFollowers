
package com.growfollowers.socialmedia.oauth.service;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.dto.FacebookOAuthTokenResponse;
import com.growfollowers.socialmedia.oauth.dto.FacebookPageListResponse;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;

@ExtendWith(MockitoExtension.class)
class FacebookOAuthCallbackServiceTest {

    @Mock
    private InstagramOAuthStateService stateService;

    @Mock
    private FacebookOAuthTokenService tokenService;

    @Mock
    private FacebookPageDiscoveryService pageDiscoveryService;

    @Mock
    private InstagramTokenEncryptionService encryptionService;

    @Mock
    private FacebookPageIntegrationRepository integrationRepository;

    @Mock
    private SocialAccountRepository socialAccountRepository;

    private FacebookOAuthCallbackService callbackService;

    private static final Long USER_ID = 4L;
    private static final String PAGE_ID = "1471336552737665";
    private static final String PAGE_NAME = "GrowFollowers";
    private static final Instant PAGE_TOKEN_EXPIRY =
            Instant.parse("2027-01-01T00:00:00Z");

    @BeforeEach
    void setUp() {
        callbackService = new FacebookOAuthCallbackService(
                stateService,
                tokenService,
                pageDiscoveryService,
                encryptionService,
                integrationRepository,
                socialAccountRepository
        );
    }

    @Test
    void newPageWithoutSocialAccountShouldBecomePendingSelection()
            throws Exception {

        FacebookPageIntegration integration =
                new FacebookPageIntegration();

        mockPageDiscovery(integration);

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID, PAGE_ID
        )).thenReturn(Optional.empty());

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.FACEBOOK, PAGE_ID
                )).thenReturn(Optional.empty());

        callbackService.completeConnection("test-code", "test-state");

        assertEquals("PENDING_SELECTION", integration.getStatus());
        assertEquals("encrypted-test-token",
                integration.getEncryptedAccessToken());

        assertEquals(
                PAGE_TOKEN_EXPIRY,
                integration.getTokenExpiresAt()
        );

        verify(integrationRepository).save(any(FacebookPageIntegration.class));
    }

    @Test
    void orphanedConnectedIntegrationShouldBecomePendingSelection()
            throws Exception {

        FacebookPageIntegration integration =
                existingIntegration("CONNECTED");

        mockPageDiscovery(integration);

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID, PAGE_ID
        )).thenReturn(Optional.of(integration));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.FACEBOOK, PAGE_ID
                )).thenReturn(Optional.empty());

        callbackService.completeConnection("test-code", "test-state");

        assertEquals("PENDING_SELECTION", integration.getStatus());
        verify(integrationRepository).save(integration);
    }

    @Test
    void existingConnectedSocialAccountShouldKeepIntegrationConnected()
            throws Exception {

        FacebookPageIntegration integration =
                existingIntegration("CONNECTED");

        SocialAccount socialAccount = new SocialAccount();
        socialAccount.setStatus("CONNECTED");

        mockPageDiscovery(integration);

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID, PAGE_ID
        )).thenReturn(Optional.of(integration));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.FACEBOOK, PAGE_ID
                )).thenReturn(Optional.of(socialAccount));

        callbackService.completeConnection("test-code", "test-state");

        assertEquals("CONNECTED", integration.getStatus());
        verify(integrationRepository).save(integration);
    }

    @Test
    void existingDisconnectedSocialAccountShouldBecomePendingSelection()
            throws Exception {

        FacebookPageIntegration integration =
                existingIntegration("CONNECTED");

        SocialAccount socialAccount = new SocialAccount();
        socialAccount.setStatus("DISCONNECTED");

        mockPageDiscovery(integration);

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID, PAGE_ID
        )).thenReturn(Optional.of(integration));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.FACEBOOK, PAGE_ID
                )).thenReturn(Optional.of(socialAccount));

        callbackService.completeConnection("test-code", "test-state");

        assertEquals("PENDING_SELECTION", integration.getStatus());
        assertEquals("DISCONNECTED", socialAccount.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository, never()).save(any());
    }

    @Test
    void selectingPreviouslyDisconnectedPageShouldReactivateExistingAccount() {

        FacebookPageIntegration integration =
                existingIntegration("PENDING_SELECTION");

        SocialAccount existingAccount = new SocialAccount();
        existingAccount.setId(25L);
        existingAccount.setUserId(USER_ID);
        existingAccount.setPlatform(Platform.FACEBOOK);
        existingAccount.setPlatformAccountId(PAGE_ID);
        existingAccount.setUsername(PAGE_NAME);
        existingAccount.setStatus("DISCONNECTED");

        when(integrationRepository.findByUserIdAndPageId(
                USER_ID, PAGE_ID
        )).thenReturn(Optional.of(integration));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.FACEBOOK, PAGE_ID
                )).thenReturn(Optional.of(existingAccount));

        callbackService.selectPage(USER_ID, PAGE_ID);

        assertEquals(25L, existingAccount.getId());
        assertEquals("CONNECTED", existingAccount.getStatus());
        assertEquals(PAGE_ID, existingAccount.getPlatformAccountId());
        assertEquals(PAGE_NAME, existingAccount.getUsername());
        assertEquals("CONNECTED", integration.getStatus());

        verify(socialAccountRepository).save(existingAccount);
        verify(integrationRepository).save(integration);
    }

    private FacebookPageIntegration existingIntegration(String status) {
        FacebookPageIntegration integration =
                new FacebookPageIntegration();

        integration.setUserId(USER_ID);
        integration.setPageId(PAGE_ID);
        integration.setPageName(PAGE_NAME);
        integration.setStatus(status);

        return integration;
    }

    private void mockPageDiscovery(
            FacebookPageIntegration integration) throws Exception {

        InstagramOAuthStateService.OAuthStateData stateData =
                new InstagramOAuthStateService.OAuthStateData(
                        USER_ID, null
                );

        FacebookOAuthTokenResponse tokenResponse =
                mock(FacebookOAuthTokenResponse.class);

        FacebookPageListResponse.FacebookPage page =
                new FacebookPageListResponse.FacebookPage();

        page.setId(PAGE_ID);
        page.setName(PAGE_NAME);
        page.setAccessToken("test-page-token");

        when(stateService.consumeStateDetails("test-state"))
                .thenReturn(stateData);

        when(tokenService.exchangeCode("test-code"))
                .thenReturn(tokenResponse);

        when(tokenResponse.getAccessToken())
                .thenReturn("test-user-token");

        when(pageDiscoveryService.getManagedPages("test-user-token"))
                .thenReturn(List.of(page));

        // Mock Facebook Page token inspection.
        when(tokenService.inspectPageToken("test-page-token"))
                .thenReturn(PAGE_TOKEN_EXPIRY);

        when(encryptionService.encrypt("test-page-token"))
                .thenReturn("encrypted-test-token");

        when(integrationRepository.save(any(FacebookPageIntegration.class)))
                .thenAnswer(invocation -> {
                    FacebookPageIntegration saved =
                            invocation.getArgument(0);

                    integration.setUserId(saved.getUserId());
                    integration.setPageId(saved.getPageId());
                    integration.setPageName(saved.getPageName());
                    integration.setEncryptedAccessToken(
                            saved.getEncryptedAccessToken()
                    );
                    integration.setTokenExpiresAt(
                            saved.getTokenExpiresAt()
                    );
                    integration.setStatus(saved.getStatus());

                    return saved;
                });
    }
}
