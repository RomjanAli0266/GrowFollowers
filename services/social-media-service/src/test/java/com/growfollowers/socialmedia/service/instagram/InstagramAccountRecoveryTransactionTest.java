
package com.growfollowers.socialmedia.service.instagram;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;
import com.growfollowers.socialmedia.oauth.entity.InstagramBusinessIntegration;
import com.growfollowers.socialmedia.oauth.repository.InstagramBusinessIntegrationRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "meta.facebook.config-id=test-facebook-config",
        "meta.facebook.redirect-uri=http://localhost:8082/api/social-accounts/facebook/callback",
        "growfollowers.user-service.base-url=http://localhost:8081",
        "growfollowers.internal.api-key=test-internal-api-key"
})
class InstagramAccountRecoveryTransactionTest {

    private static final Long TEST_USER_ID = 987654321L;
    private static final String TEST_BUSINESS_ID = "987654321098765";

    @Autowired
    private InstagramAccountRecoveryService recoveryService;

    @Autowired
    private InstagramBusinessIntegrationRepository integrationRepository;

    @Autowired
    private SocialAccountRepository socialAccountRepository;

    @AfterEach
    void cleanup() {
        socialAccountRepository.deleteAll(
                socialAccountRepository.findByUserId(TEST_USER_ID)
        );

        integrationRepository.deleteAll(
                integrationRepository.findByUserId(TEST_USER_ID)
        );
    }

    @Test
    void expiredToken_shouldCommitReconnectRequiredStatuses() {

        InstagramBusinessIntegration integration =
                new InstagramBusinessIntegration();

        integration.setUserId(TEST_USER_ID);
        integration.setBusinessId(TEST_BUSINESS_ID);
        integration.setEncryptedAccessToken("dummy-encrypted-token");
        integration.setTokenExpiresAt(Instant.now().minusSeconds(60));
        integration.setStatus("CONNECTED");

        integrationRepository.saveAndFlush(integration);

        SocialAccount account = new SocialAccount();
        account.setUserId(TEST_USER_ID);
        account.setPlatform(Platform.INSTAGRAM);
        account.setPlatformAccountId("987654321000001");
        account.setBusinessId(TEST_BUSINESS_ID);
        account.setUsername("transaction_test_instagram");
        account.setDisplayName("Transaction Test");
        account.setProfileUrl("https://www.instagram.com/transaction_test_instagram/");
        account.setStatus("CONNECTED");

        socialAccountRepository.saveAndFlush(account);

        assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccounts(
                        TEST_USER_ID,
                        TEST_BUSINESS_ID
                )
        );

        InstagramBusinessIntegration savedIntegration =
                integrationRepository
                        .findByUserIdAndBusinessId(
                                TEST_USER_ID,
                                TEST_BUSINESS_ID
                        )
                        .orElseThrow();

        SocialAccount savedAccount =
                socialAccountRepository
                        .findByIdAndUserId(account.getId(), TEST_USER_ID)
                        .orElseThrow();

        assertEquals("RECONNECT_REQUIRED", savedIntegration.getStatus());
        assertEquals("RECONNECT_REQUIRED", savedAccount.getStatus());
    }
}
