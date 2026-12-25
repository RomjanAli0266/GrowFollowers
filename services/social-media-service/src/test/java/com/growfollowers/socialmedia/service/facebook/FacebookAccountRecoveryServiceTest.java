
package com.growfollowers.socialmedia.service.facebook;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FacebookAccountRecoveryServiceTest {

    private static final Long USER_ID = 4L;
    private static final String PAGE_ID = "1471336552737665";
    private static final String PAGE_NAME = "GrowFollowers";

    @Mock
    private FacebookPageIntegrationRepository integrationRepository;

    @Mock
    private SocialAccountRepository socialAccountRepository;

    @Mock
    private FacebookMetricsService facebookMetricsService;

    @InjectMocks
    private FacebookAccountRecoveryService recoveryService;

    private FacebookPageIntegration integration;

    @BeforeEach
    void setUp() {
        integration = new FacebookPageIntegration();
        integration.setUserId(USER_ID);
        integration.setPageId(PAGE_ID);
        integration.setPageName(PAGE_NAME);
        integration.setEncryptedAccessToken("encrypted-test-token");
        integration.setStatus("CONNECTED");
    }

    @Test
    void recoverAccount_createsNewSocialAccountWhenMissing() {
        when(integrationRepository.findByUserIdAndPageId(USER_ID, PAGE_ID))
                .thenReturn(Optional.of(integration));

        when(facebookMetricsService.validatePageIntegration(USER_ID, PAGE_ID))
                .thenReturn(true);

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.FACEBOOK, PAGE_ID))
                .thenReturn(Optional.empty());

        when(socialAccountRepository.save(any(SocialAccount.class)))
                .thenAnswer(invocation -> {
                    SocialAccount account = invocation.getArgument(0);
                    account.setId(20L);
                    return account;
                });

        Long recoveredId = recoveryService.recoverAccount(USER_ID, PAGE_ID);

        assertEquals(20L, recoveredId);

        ArgumentCaptor<SocialAccount> captor =
                ArgumentCaptor.forClass(SocialAccount.class);

        verify(socialAccountRepository).save(captor.capture());

        SocialAccount savedAccount = captor.getValue();

        assertEquals(USER_ID, savedAccount.getUserId());
        assertEquals(Platform.FACEBOOK, savedAccount.getPlatform());
        assertEquals(PAGE_ID, savedAccount.getPlatformAccountId());
        assertEquals(PAGE_NAME, savedAccount.getUsername());
        assertEquals(PAGE_NAME, savedAccount.getDisplayName());
        assertEquals(
                "https://www.facebook.com/" + PAGE_ID,
                savedAccount.getProfileUrl()
        );
        assertEquals("CONNECTED", savedAccount.getStatus());

        verify(facebookMetricsService)
                .validatePageIntegration(USER_ID, PAGE_ID);
    }

    @Test
    void recoverAccount_reactivatesExistingDisconnectedAccount() {
        SocialAccount existingAccount = new SocialAccount();
        existingAccount.setId(7L);
        existingAccount.setUserId(USER_ID);
        existingAccount.setPlatform(Platform.FACEBOOK);
        existingAccount.setPlatformAccountId(PAGE_ID);
        existingAccount.setUsername(PAGE_NAME);
        existingAccount.setStatus("DISCONNECTED");

        when(integrationRepository.findByUserIdAndPageId(USER_ID, PAGE_ID))
                .thenReturn(Optional.of(integration));

        when(facebookMetricsService.validatePageIntegration(USER_ID, PAGE_ID))
                .thenReturn(true);

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.FACEBOOK, PAGE_ID))
                .thenReturn(Optional.of(existingAccount));

        when(socialAccountRepository.save(existingAccount))
                .thenReturn(existingAccount);

        Long recoveredId = recoveryService.recoverAccount(USER_ID, PAGE_ID);

        assertEquals(7L, recoveredId);
        assertEquals("CONNECTED", existingAccount.getStatus());
        assertEquals(PAGE_NAME, existingAccount.getUsername());
        assertEquals(PAGE_NAME, existingAccount.getDisplayName());

        verify(socialAccountRepository).save(existingAccount);
    }

    @Test
    void recoverAccount_doesNotSaveAlreadyConnectedAccount() {
        SocialAccount existingAccount = new SocialAccount();
        existingAccount.setId(8L);
        existingAccount.setUserId(USER_ID);
        existingAccount.setPlatform(Platform.FACEBOOK);
        existingAccount.setPlatformAccountId(PAGE_ID);
        existingAccount.setUsername(PAGE_NAME);
        existingAccount.setStatus("CONNECTED");

        when(integrationRepository.findByUserIdAndPageId(USER_ID, PAGE_ID))
                .thenReturn(Optional.of(integration));

        when(facebookMetricsService.validatePageIntegration(USER_ID, PAGE_ID))
                .thenReturn(true);

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.FACEBOOK, PAGE_ID))
                .thenReturn(Optional.of(existingAccount));

        Long recoveredId = recoveryService.recoverAccount(USER_ID, PAGE_ID);

        assertEquals(8L, recoveredId);
        verify(socialAccountRepository, never()).save(any());
    }

    @Test
    void recoverAccount_failsWhenIntegrationDoesNotExist() {
        when(integrationRepository.findByUserIdAndPageId(USER_ID, PAGE_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccount(USER_ID, PAGE_ID)
        );

        verify(facebookMetricsService, never())
                .validatePageIntegration(any(), any());
        verify(socialAccountRepository, never()).save(any());
    }

    @Test
    void recoverAccount_failsWhenPageTokenValidationFails() {
        when(integrationRepository.findByUserIdAndPageId(USER_ID, PAGE_ID))
                .thenReturn(Optional.of(integration));

        when(facebookMetricsService.validatePageIntegration(USER_ID, PAGE_ID))
                .thenThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED,
                        "Facebook Page token validation failed"
                ));

        assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccount(USER_ID, PAGE_ID)
        );

        verify(socialAccountRepository, never()).save(any());
    }

    @Test
    void recoverAccount_doesNotModifyExistingAccountWhenTokenValidationFails() {
        SocialAccount existingAccount = new SocialAccount();
        existingAccount.setId(9L);
        existingAccount.setUserId(USER_ID);
        existingAccount.setPlatform(Platform.FACEBOOK);
        existingAccount.setPlatformAccountId(PAGE_ID);
        existingAccount.setUsername(PAGE_NAME);
        existingAccount.setStatus("DISCONNECTED");

        when(integrationRepository.findByUserIdAndPageId(USER_ID, PAGE_ID))
                .thenReturn(Optional.of(integration));

        when(facebookMetricsService.validatePageIntegration(USER_ID, PAGE_ID))
                .thenThrow(new ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED,
                        "Facebook Page token validation failed"
                ));

        assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccount(USER_ID, PAGE_ID)
        );

        assertEquals("DISCONNECTED", existingAccount.getStatus());

        verify(socialAccountRepository, never()).save(any());
        verify(socialAccountRepository, never())
                .findByUserIdAndPlatformAndPlatformAccountId(
                        any(), any(), any()
                );
    }

    @Test
    void recoverAccount_rejectsInvalidUserId() {
        assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccount(0L, PAGE_ID)
        );

        verifyNoInteractions(integrationRepository);
        verifyNoInteractions(socialAccountRepository);
        verifyNoInteractions(facebookMetricsService);
    }

    @Test
    void recoverAccount_rejectsInvalidPageId() {
        assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccount(USER_ID, "invalid-page-id")
        );

        verifyNoInteractions(integrationRepository);
        verifyNoInteractions(socialAccountRepository);
        verifyNoInteractions(facebookMetricsService);
    }
}
