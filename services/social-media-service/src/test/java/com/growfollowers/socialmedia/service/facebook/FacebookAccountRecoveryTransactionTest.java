
package com.growfollowers.socialmedia.service.facebook;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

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
class FacebookAccountRecoveryTransactionTest {

    private static final Long TEST_USER_ID = 987654322L;
    private static final String TEST_PAGE_ID = "987654322098765";

    @Autowired
    private FacebookAccountRecoveryService recoveryService;

    @Autowired
    private FacebookPageIntegrationRepository integrationRepository;

    @Autowired
    private SocialAccountRepository socialAccountRepository;

    @AfterEach
    void cleanup() {
        socialAccountRepository.deleteAll(
                socialAccountRepository.findByUserId(TEST_USER_ID)
        );

        integrationRepository.deleteAll(
                integrationRepository.findByUserIdAndStatus(
                        TEST_USER_ID,
                        "CONNECTED"
                )
        );

        integrationRepository.findByUserIdAndStatus(
                TEST_USER_ID,
                "RECONNECT_REQUIRED"
        ).forEach(integrationRepository::delete);
    }

    @Test
    void expiredToken_shouldCommitReconnectRequiredStatuses() {

        FacebookPageIntegration integration =
                new FacebookPageIntegration();

        integration.setUserId(TEST_USER_ID);
        integration.setPageId(TEST_PAGE_ID);
        integration.setPageName("Facebook Transaction Test");
        integration.setEncryptedAccessToken("dummy-encrypted-token");
        integration.setTokenExpiresAt(Instant.now().minusSeconds(60));
        integration.setStatus("CONNECTED");

        integrationRepository.saveAndFlush(integration);

        SocialAccount account = new SocialAccount();
        account.setUserId(TEST_USER_ID);
        account.setPlatform(Platform.FACEBOOK);
        account.setPlatformAccountId(TEST_PAGE_ID);
        account.setUsername("facebook_transaction_test");
        account.setDisplayName("Facebook Transaction Test");
        account.setProfileUrl(
                "https://www.facebook.com/" + TEST_PAGE_ID
        );
        account.setStatus("CONNECTED");

        socialAccountRepository.saveAndFlush(account);

        assertThrows(
                ResponseStatusException.class,
                () -> recoveryService.recoverAccount(
                        TEST_USER_ID,
                        TEST_PAGE_ID
                )
        );

        FacebookPageIntegration savedIntegration =
                integrationRepository
                        .findByUserIdAndPageId(
                                TEST_USER_ID,
                                TEST_PAGE_ID
                        )
                        .orElseThrow();

        SocialAccount savedAccount =
                socialAccountRepository
                        .findByIdAndUserId(
                                account.getId(),
                                TEST_USER_ID
                        )
                        .orElseThrow();

        assertEquals(
                "RECONNECT_REQUIRED",
                savedIntegration.getStatus()
        );

        assertEquals(
                "RECONNECT_REQUIRED",
                savedAccount.getStatus()
        );
    }
}
