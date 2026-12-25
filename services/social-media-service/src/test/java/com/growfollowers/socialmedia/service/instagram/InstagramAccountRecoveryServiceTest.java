
package com.growfollowers.socialmedia.service.instagram;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.dto.InstagramBusinessAccountResponse;
import com.growfollowers.socialmedia.oauth.entity.InstagramBusinessIntegration;
import com.growfollowers.socialmedia.oauth.repository.InstagramBusinessIntegrationRepository;
import com.growfollowers.socialmedia.oauth.service.InstagramBusinessAccountService;
import com.growfollowers.socialmedia.oauth.service.InstagramTokenEncryptionService;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InstagramAccountRecoveryServiceTest {

    private static final Long USER_ID = 4L;
    private static final String BUSINESS_ID = "123456789012345";
    private static final String ACCESS_TOKEN = "plain-test-token";

    @Mock
    private InstagramBusinessIntegrationRepository integrationRepository;

    @Mock
    private SocialAccountRepository socialAccountRepository;

    @Mock
    private InstagramTokenEncryptionService encryptionService;

    @Mock
    private InstagramBusinessAccountService businessAccountService;

    @InjectMocks
    private InstagramAccountRecoveryService recoveryService;

    private InstagramBusinessIntegration integration;

    @BeforeEach
    void setUp() {
        integration = new InstagramBusinessIntegration();
        integration.setUserId(USER_ID);
        integration.setBusinessId(BUSINESS_ID);
        integration.setEncryptedAccessToken("encrypted-test-token");
        integration.setTokenExpiresAt(null);
        integration.setStatus("RECONNECT_REQUIRED");
    }

    @Test
    void recoverAccounts_createsMultipleSocialAccounts() {

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenReturn(createResponse(
                        "17841400000000001", "instagram_one",
                        "17841400000000002", "instagram_two"
                ));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.INSTAGRAM, "17841400000000001"))
                .thenReturn(Optional.empty());

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.INSTAGRAM, "17841400000000002"))
                .thenReturn(Optional.empty());

        AtomicLong idGenerator = new AtomicLong(20L);

        when(socialAccountRepository.save(any(SocialAccount.class)))
                .thenAnswer(invocation -> {
                    SocialAccount account = invocation.getArgument(0);
                    account.setId(idGenerator.getAndIncrement());
                    return account;
                });

        List<Long> recoveredIds =
                recoveryService.recoverAccounts(USER_ID, BUSINESS_ID);

        assertEquals(List.of(20L, 21L), recoveredIds);

        ArgumentCaptor<SocialAccount> captor =
                ArgumentCaptor.forClass(SocialAccount.class);

        verify(socialAccountRepository, times(2)).save(captor.capture());

        List<SocialAccount> savedAccounts = captor.getAllValues();

        assertEquals("17841400000000001",
                savedAccounts.get(0).getPlatformAccountId());
        assertEquals("instagram_one",
                savedAccounts.get(0).getUsername());
        assertEquals(BUSINESS_ID,
                savedAccounts.get(0).getBusinessId());
        assertEquals("CONNECTED",
                savedAccounts.get(0).getStatus());

        assertEquals("17841400000000002",
                savedAccounts.get(1).getPlatformAccountId());
        assertEquals("instagram_two",
                savedAccounts.get(1).getUsername());

        assertEquals("CONNECTED", integration.getStatus());
        verify(integrationRepository).save(integration);
    }

    @Test
    void recoverAccounts_reactivatesExistingDisconnectedAccount() {

        SocialAccount existingAccount = new SocialAccount();
        existingAccount.setId(7L);
        existingAccount.setUserId(USER_ID);
        existingAccount.setPlatform(Platform.INSTAGRAM);
        existingAccount.setPlatformAccountId("17841400000000001");
        existingAccount.setUsername("old_username");
        existingAccount.setStatus("DISCONNECTED");

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenReturn(createResponse(
                        "17841400000000001", "updated_username"
                ));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.INSTAGRAM, "17841400000000001"))
                .thenReturn(Optional.of(existingAccount));

        when(socialAccountRepository.save(existingAccount))
                .thenReturn(existingAccount);

        List<Long> recoveredIds =
                recoveryService.recoverAccounts(USER_ID, BUSINESS_ID);

        assertEquals(List.of(7L), recoveredIds);
        assertEquals("CONNECTED", existingAccount.getStatus());
        assertEquals("updated_username", existingAccount.getUsername());
        assertEquals(BUSINESS_ID, existingAccount.getBusinessId());

        verify(socialAccountRepository).save(existingAccount);
    }


    @Test
    void recoverAccounts_keepsExistingConnectedAccountAndReturnsItsId() {

        SocialAccount existingAccount = new SocialAccount();
        existingAccount.setId(25L);
        existingAccount.setUserId(USER_ID);
        existingAccount.setPlatform(Platform.INSTAGRAM);
        existingAccount.setPlatformAccountId("17841400000000025");
        existingAccount.setBusinessId(BUSINESS_ID);
        existingAccount.setUsername("existing_username");
        existingAccount.setStatus("CONNECTED");

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenReturn(createResponse(
                        "17841400000000025", "existing_username"
                ));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID,
                        Platform.INSTAGRAM,
                        "17841400000000025"))
                .thenReturn(Optional.of(existingAccount));

        when(socialAccountRepository.save(existingAccount))
                .thenReturn(existingAccount);

        List<Long> recoveredIds =
                recoveryService.recoverAccounts(USER_ID, BUSINESS_ID);

        assertEquals(List.of(25L), recoveredIds);
        assertEquals("CONNECTED", existingAccount.getStatus());
        assertEquals("existing_username", existingAccount.getUsername());

        verify(socialAccountRepository).save(existingAccount);
        verify(integrationRepository).save(integration);
    }


    @Test
    void recoverAccounts_failsWhenIntegrationDoesNotExist() {

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(USER_ID, BUSINESS_ID)
        );

        verifyNoInteractions(encryptionService);
        verifyNoInteractions(businessAccountService);
        verifyNoInteractions(socialAccountRepository);
    }

    @Test
    void recoverAccounts_marksAccountsReconnectRequiredWhenTokenCannotBeDecrypted() {

        integration.setStatus("CONNECTED");

        SocialAccount account = new SocialAccount();
        account.setId(11L);
        account.setUserId(USER_ID);
        account.setPlatform(Platform.INSTAGRAM);
        account.setBusinessId(BUSINESS_ID);
        account.setPlatformAccountId("17841400000000001");
        account.setStatus("CONNECTED");

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenThrow(new IllegalStateException("Decryption failed"));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndBusinessId(
                        USER_ID,
                        Platform.INSTAGRAM,
                        BUSINESS_ID
                ))
                .thenReturn(List.of(account));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(USER_ID, BUSINESS_ID)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        assertEquals("RECONNECT_REQUIRED", account.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
        verifyNoInteractions(businessAccountService);
    }

    @Test
    void recoverAccounts_marksAccountsReconnectRequiredWhenTokenIsMissing() {

        integration.setStatus("CONNECTED");
        integration.setEncryptedAccessToken(null);

        SocialAccount account = new SocialAccount();
        account.setId(12L);
        account.setUserId(USER_ID);
        account.setPlatform(Platform.INSTAGRAM);
        account.setBusinessId(BUSINESS_ID);
        account.setPlatformAccountId("17841400000000002");
        account.setStatus("CONNECTED");

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndBusinessId(
                        USER_ID,
                        Platform.INSTAGRAM,
                        BUSINESS_ID
                ))
                .thenReturn(List.of(account));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(USER_ID, BUSINESS_ID)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        assertEquals("RECONNECT_REQUIRED", account.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
        verifyNoInteractions(encryptionService);
        verifyNoInteractions(businessAccountService);
    }

    @Test
    void recoverAccounts_failsWhenTokenHasExpired() {

        integration.setTokenExpiresAt(
                Instant.now().minusSeconds(60)
        );

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(USER_ID, BUSINESS_ID)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        verifyNoInteractions(encryptionService);
        verifyNoInteractions(businessAccountService);

        verify(socialAccountRepository)
                .findByUserIdAndPlatformAndBusinessId(
                        USER_ID,
                        Platform.INSTAGRAM,
                        BUSINESS_ID
                );

        verify(socialAccountRepository, never())
                .save(any(SocialAccount.class));

        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        verify(integrationRepository).save(integration);
    }

    @Test
    void recoverAccounts_rejectsInvalidBusinessId() {

        assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(
                        USER_ID, "invalid-business-id"
                )
        );

        verifyNoInteractions(encryptionService);
        verifyNoInteractions(businessAccountService);
        verifyNoInteractions(socialAccountRepository);
        verifyNoInteractions(integrationRepository);
    }

    @Test
    void recoverAccounts_marksAccountsReconnectRequiredWhenTokenIsInvalid() {

        integration.setStatus("CONNECTED");

        SocialAccount account = new SocialAccount();
        account.setId(10L);
        account.setUserId(USER_ID);
        account.setPlatform(Platform.INSTAGRAM);
        account.setBusinessId(BUSINESS_ID);
        account.setPlatformAccountId("17841400000000001");
        account.setStatus("CONNECTED");

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenThrow(
                        new InstagramBusinessAccountService.MetaApiException(
                                true, "Invalid OAuth access token"
                        )
                );

        when(socialAccountRepository
                .findByUserIdAndPlatformAndBusinessId(
                        USER_ID,
                        Platform.INSTAGRAM,
                        BUSINESS_ID
                ))
                .thenReturn(List.of(account));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(USER_ID, BUSINESS_ID)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());

        assertEquals("RECONNECT_REQUIRED", integration.getStatus());
        assertEquals("RECONNECT_REQUIRED", account.getStatus());

        verify(integrationRepository).save(integration);
        verify(socialAccountRepository).save(account);
    }

    @Test
    void recoverAccounts_doesNotMarkReconnectRequiredForGenericMetaError() {

        integration.setStatus("CONNECTED");

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenThrow(
                        new InstagramBusinessAccountService.MetaApiException(
                                false, "Meta API permission error"
                        )
                );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(USER_ID, BUSINESS_ID)
        );

        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatusCode());
        assertEquals("CONNECTED", integration.getStatus());

        verify(integrationRepository, never()).save(any());
        verifyNoInteractions(socialAccountRepository);
    }


    @Test
    void recoverAccounts_skipsInvalidAccountRecordsAndRecoversValidAccounts() {

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenReturn(createResponse(
                        "", "missing_id",
                        "17841400000000001", "",
                        "17841400000000002", "valid_instagram"
                ));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID,
                        Platform.INSTAGRAM,
                        "17841400000000002"))
                .thenReturn(Optional.empty());

        when(socialAccountRepository.save(any(SocialAccount.class)))
                .thenAnswer(invocation -> {
                    SocialAccount account = invocation.getArgument(0);
                    account.setId(40L);
                    return account;
                });

        List<Long> recoveredIds =
                recoveryService.recoverAccounts(USER_ID, BUSINESS_ID);

        assertEquals(List.of(40L), recoveredIds);

        ArgumentCaptor<SocialAccount> captor =
                ArgumentCaptor.forClass(SocialAccount.class);

        verify(socialAccountRepository).save(captor.capture());

        assertEquals(
                "17841400000000002",
                captor.getValue().getPlatformAccountId()
        );

        assertEquals("valid_instagram", captor.getValue().getUsername());

        verify(integrationRepository).save(integration);
    }


    @Test
    void recoverAccounts_skipsDuplicatePlatformAccountIds() {

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenReturn(createResponse(
                        "17841400000000001", "instagram_one",
                        "17841400000000001", "duplicate_username",
                        "17841400000000002", "instagram_two"
                ));

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.INSTAGRAM, "17841400000000001"))
                .thenReturn(Optional.empty());

        when(socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        USER_ID, Platform.INSTAGRAM, "17841400000000002"))
                .thenReturn(Optional.empty());

        AtomicLong idGenerator = new AtomicLong(30L);

        when(socialAccountRepository.save(any(SocialAccount.class)))
                .thenAnswer(invocation -> {
                    SocialAccount account = invocation.getArgument(0);
                    account.setId(idGenerator.getAndIncrement());
                    return account;
                });

        List<Long> recoveredIds =
                recoveryService.recoverAccounts(USER_ID, BUSINESS_ID);

        assertEquals(List.of(30L, 31L), recoveredIds);

        ArgumentCaptor<SocialAccount> captor =
                ArgumentCaptor.forClass(SocialAccount.class);

        verify(socialAccountRepository, times(2)).save(captor.capture());

        List<SocialAccount> savedAccounts = captor.getAllValues();

        assertEquals("instagram_one", savedAccounts.get(0).getUsername());
        assertEquals("instagram_two", savedAccounts.get(1).getUsername());

        verify(integrationRepository).save(integration);
    }

    @Test
    void recoverAccounts_handlesNullMetaResponse() {

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenReturn(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(USER_ID, BUSINESS_ID)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(socialAccountRepository, never()).save(any());
        verify(integrationRepository, never()).save(any());
    }

    @Test
    void recoverAccounts_handlesNullMetaData() {

        InstagramBusinessAccountResponse response =
                new InstagramBusinessAccountResponse();

        response.setData(null);

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenReturn(response);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(USER_ID, BUSINESS_ID)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(socialAccountRepository, never()).save(any());
        verify(integrationRepository, never()).save(any());
    }

    @Test
    void recoverAccounts_handlesEmptyMetaData() {

        when(integrationRepository.findByUserIdAndBusinessId(
                USER_ID, BUSINESS_ID))
                .thenReturn(Optional.of(integration));

        when(encryptionService.decrypt("encrypted-test-token"))
                .thenReturn(ACCESS_TOKEN);

        when(businessAccountService.getAssignedAccounts(ACCESS_TOKEN))
                .thenReturn(createResponse());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(USER_ID, BUSINESS_ID)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(socialAccountRepository, never()).save(any());
        verify(integrationRepository, never()).save(any());
    }

    private InstagramBusinessAccountResponse createResponse(
            String... accountDetails) {

        InstagramBusinessAccountResponse response =
                new InstagramBusinessAccountResponse();

        List<InstagramBusinessAccountResponse.InstagramAccount> accounts =
                new java.util.ArrayList<>();

        for (int i = 0; i < accountDetails.length; i += 2) {

            InstagramBusinessAccountResponse.InstagramAccount account =
                    new InstagramBusinessAccountResponse.InstagramAccount();

            account.setId(accountDetails[i]);
            account.setUsername(accountDetails[i + 1]);

            accounts.add(account);
        }

        response.setData(accounts);

        return response;
    }
}
