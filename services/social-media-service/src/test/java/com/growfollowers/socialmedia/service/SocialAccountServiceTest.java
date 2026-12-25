
package com.growfollowers.socialmedia.service;

import com.growfollowers.socialmedia.dto.SocialAccountRequest;
import com.growfollowers.socialmedia.dto.SocialAccountResponse;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SocialAccountServiceTest {

    @Mock
    private SocialAccountRepository socialAccountRepository;

    @Mock
    private FacebookPageIntegrationRepository facebookPageIntegrationRepository;

    @InjectMocks
    private SocialAccountService socialAccountService;

    @Test
    void disconnectFacebookAccountMarksAccountAndIntegrationDisconnected() {

        Long userId = 1L;
        Long accountId = 10L;
        String pageId = "facebook-page-123";

        SocialAccount account = createAccount(
                accountId, userId, Platform.FACEBOOK, pageId
        );

        FacebookPageIntegration integration = new FacebookPageIntegration();
        integration.setUserId(userId);
        integration.setPageId(pageId);
        integration.setPageName("Test Page");
        integration.setEncryptedAccessToken("test-encrypted-token");

        when(socialAccountRepository.findByIdAndUserId(accountId, userId))
                .thenReturn(Optional.of(account));

        when(facebookPageIntegrationRepository.findByUserIdAndPageId(userId, pageId))
                .thenReturn(Optional.of(integration));

        socialAccountService.disconnectAccount(accountId, userId);

        assertEquals("DISCONNECTED", account.getStatus());
        assertEquals("DISCONNECTED", integration.getStatus());

        verify(facebookPageIntegrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
        verify(socialAccountRepository, never()).delete(any());
    }

    @Test
    void disconnectInstagramAccountMarksAccountDisconnectedWithoutFacebookChanges() {

        Long userId = 1L;
        Long accountId = 20L;

        SocialAccount account = createAccount(
                accountId, userId, Platform.INSTAGRAM, "instagram-123"
        );

        when(socialAccountRepository.findByIdAndUserId(accountId, userId))
                .thenReturn(Optional.of(account));

        socialAccountService.disconnectAccount(accountId, userId);

        assertEquals("DISCONNECTED", account.getStatus());

        verify(socialAccountRepository).save(account);
        verify(socialAccountRepository, never()).delete(any());
        verifyNoInteractions(facebookPageIntegrationRepository);
    }

    @Test
    void disconnectFacebookAccountWithoutMatchingIntegrationStillDisconnectsAccount() {

        Long userId = 1L;
        Long accountId = 30L;
        String pageId = "facebook-page-456";

        SocialAccount account = createAccount(
                accountId, userId, Platform.FACEBOOK, pageId
        );

        when(socialAccountRepository.findByIdAndUserId(accountId, userId))
                .thenReturn(Optional.of(account));

        when(facebookPageIntegrationRepository.findByUserIdAndPageId(userId, pageId))
                .thenReturn(Optional.empty());

        socialAccountService.disconnectAccount(accountId, userId);

        assertEquals("DISCONNECTED", account.getStatus());

        verify(facebookPageIntegrationRepository, never()).save(any());
        verify(socialAccountRepository).save(account);
        verify(socialAccountRepository, never()).delete(any());
    }

    @Test
    void disconnectMissingAccountThrowsNotFound() {

        Long userId = 1L;
        Long accountId = 999L;

        when(socialAccountRepository.findByIdAndUserId(accountId, userId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> socialAccountService.disconnectAccount(accountId, userId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(socialAccountRepository, never()).save(any());
        verify(socialAccountRepository, never()).delete(any());
        verifyNoInteractions(facebookPageIntegrationRepository);
    }

    @Test
    void reconnectDisconnectedAccountReactivatesExistingRow() {

        Long userId = 1L;
        Long accountId = 40L;

        SocialAccount existingAccount = createAccount(
                accountId, userId, Platform.INSTAGRAM, "test_account"
        );
        existingAccount.setStatus("DISCONNECTED");

        SocialAccountRequest request = createRequest(
                Platform.INSTAGRAM,
                "test_account",
                "https://instagram.com/test_account",
                "Updated Test Account"
        );

        when(socialAccountRepository.findByUserIdAndPlatformAndUsername(
                userId, Platform.INSTAGRAM, "test_account"
        )).thenReturn(Optional.of(existingAccount));

        when(socialAccountRepository.save(existingAccount))
                .thenReturn(existingAccount);

        SocialAccountResponse response =
                socialAccountService.connectAccount(userId, request);

        assertEquals("CONNECTED", existingAccount.getStatus());
        assertEquals("https://instagram.com/test_account", existingAccount.getProfileUrl());
        assertEquals("Updated Test Account", existingAccount.getDisplayName());
        assertEquals(accountId, response.getId());

        verify(socialAccountRepository).save(existingAccount);
        verify(socialAccountRepository, never()).delete(any());
    }

    @Test
    void reconnectAlreadyConnectedAccountThrowsConflict() {

        Long userId = 1L;

        SocialAccount existingAccount = createAccount(
                50L, userId, Platform.INSTAGRAM, "test_account"
        );

        SocialAccountRequest request = createRequest(
                Platform.INSTAGRAM,
                "test_account",
                null,
                "Test Account"
        );

        when(socialAccountRepository.findByUserIdAndPlatformAndUsername(
                userId, Platform.INSTAGRAM, "test_account"
        )).thenReturn(Optional.of(existingAccount));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> socialAccountService.connectAccount(userId, request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(socialAccountRepository, never()).save(any());
    }

    @Test
    void connectNewAccountCreatesNewRow() {

        Long userId = 1L;

        SocialAccountRequest request = createRequest(
                Platform.INSTAGRAM,
                "new_account",
                "https://instagram.com/new_account",
                "New Account"
        );

        when(socialAccountRepository.findByUserIdAndPlatformAndUsername(
                userId, Platform.INSTAGRAM, "new_account"
        )).thenReturn(Optional.empty());

        SocialAccount savedAccount = createAccount(
                60L, userId, Platform.INSTAGRAM, null
        );
        savedAccount.setUsername("new_account");
        savedAccount.setProfileUrl("https://instagram.com/new_account");
        savedAccount.setDisplayName("New Account");

        when(socialAccountRepository.save(any(SocialAccount.class)))
                .thenReturn(savedAccount);

        SocialAccountResponse response =
                socialAccountService.connectAccount(userId, request);

        assertEquals(60L, response.getId());
        assertEquals("CONNECTED", response.getStatus());

        verify(socialAccountRepository).save(any(SocialAccount.class));
    }

    @Test
    void getInstagramAccountMapsPlatformAccountId() {

        Long userId = 1L;
        Long accountId = 70L;
        String instagramId = "17841444570446575";

        SocialAccount account = createAccount(
                accountId, userId, Platform.INSTAGRAM, instagramId
        );

        when(socialAccountRepository.findByIdAndUserId(accountId, userId))
                .thenReturn(Optional.of(account));

        SocialAccountResponse response =
                socialAccountService.getAccount(accountId, userId);

        assertEquals(instagramId, response.getPlatformAccountId());
        assertEquals(Platform.INSTAGRAM, response.getPlatform());
    }

    @Test
    void getFacebookAccountMapsPlatformAccountId() {

        Long userId = 1L;
        Long accountId = 80L;
        String facebookPageId = "1471336552737665";

        SocialAccount account = createAccount(
                accountId, userId, Platform.FACEBOOK, facebookPageId
        );

        when(socialAccountRepository.findByIdAndUserId(accountId, userId))
                .thenReturn(Optional.of(account));

        SocialAccountResponse response =
                socialAccountService.getAccount(accountId, userId);

        assertEquals(facebookPageId, response.getPlatformAccountId());
        assertEquals(Platform.FACEBOOK, response.getPlatform());
    }

    private SocialAccountRequest createRequest(
            Platform platform,
            String username,
            String profileUrl,
            String displayName
    ) {
        SocialAccountRequest request = new SocialAccountRequest();
        request.setPlatform(platform);
        request.setUsername(username);
        request.setProfileUrl(profileUrl);
        request.setDisplayName(displayName);
        return request;
    }

    @Test
    void updateAccountSuccessfullyUpdatesOwnedAccount() {

        Long userId = 1L;
        Long accountId = 90L;

        SocialAccount account = createAccount(
                accountId, userId, Platform.INSTAGRAM, "instagram-90"
        );

        SocialAccountRequest request = createRequest(
                Platform.INSTAGRAM,
                "updated_account",
                "https://instagram.com/updated_account",
                "Updated Account"
        );

        when(socialAccountRepository.findByIdAndUserId(accountId, userId))
                .thenReturn(Optional.of(account));

        when(socialAccountRepository.save(account))
                .thenReturn(account);

        SocialAccountResponse response =
                socialAccountService.updateAccount(accountId, userId, request);

        assertEquals("updated_account", response.getUsername());
        assertEquals("Updated Account", response.getDisplayName());
        assertEquals("https://instagram.com/updated_account", response.getProfileUrl());
        assertEquals(Platform.INSTAGRAM, response.getPlatform());

        verify(socialAccountRepository).save(account);
    }

    @Test
    void updateAccountOfAnotherUserThrowsNotFound() {

        Long userId = 4L;
        Long accountId = 90L;

        SocialAccountRequest request = createRequest(
                Platform.FACEBOOK,
                "unauthorized",
                null,
                "Unauthorized"
        );

        when(socialAccountRepository.findByIdAndUserId(accountId, userId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> socialAccountService.updateAccount(accountId, userId, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(socialAccountRepository, never()).save(any());
    }

    @Test
    void updateMissingAccountThrowsNotFound() {

        Long userId = 1L;
        Long accountId = 999L;

        SocialAccountRequest request = createRequest(
                Platform.INSTAGRAM,
                "missing_account",
                null,
                "Missing Account"
        );

        when(socialAccountRepository.findByIdAndUserId(accountId, userId))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> socialAccountService.updateAccount(accountId, userId, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(socialAccountRepository, never()).save(any());
    }

    private SocialAccount createAccount(
            Long accountId,
            Long userId,
            Platform platform,
            String platformAccountId
    ) {
        SocialAccount account = new SocialAccount();

        account.setId(accountId);
        account.setUserId(userId);
        account.setPlatform(platform);
        account.setPlatformAccountId(platformAccountId);
        account.setUsername("test_account");
        account.setDisplayName("Test Account");
        account.setStatus("CONNECTED");

        return account;
    }
}
