
package com.growfollowers.socialmedia.oauth.service;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.dto.InstagramBusinessAccountResponse;
import com.growfollowers.socialmedia.oauth.dto.InstagramBusinessContextResponse;
import com.growfollowers.socialmedia.oauth.dto.InstagramOAuthTokenResponse;
import com.growfollowers.socialmedia.oauth.entity.InstagramBusinessIntegration;
import com.growfollowers.socialmedia.oauth.repository.InstagramBusinessIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class InstagramOAuthCallbackService {

    private final InstagramOAuthStateService stateService;
    private final InstagramOAuthTokenService tokenService;
    private final InstagramBusinessContextService businessContextService;
    private final InstagramBusinessAccountService businessAccountService;
    private final InstagramTokenEncryptionService encryptionService;
    private final InstagramBusinessIntegrationRepository integrationRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final InstagramPermissionDiagnosticService permissionDiagnosticService;

    public InstagramOAuthCallbackService(
            InstagramOAuthStateService stateService,
            InstagramOAuthTokenService tokenService,
            InstagramBusinessContextService businessContextService,
            InstagramBusinessAccountService businessAccountService,
            InstagramTokenEncryptionService encryptionService,
            InstagramBusinessIntegrationRepository integrationRepository,
            SocialAccountRepository socialAccountRepository,
            InstagramPermissionDiagnosticService permissionDiagnosticService) {

        this.stateService = stateService;
        this.tokenService = tokenService;
        this.businessContextService = businessContextService;
        this.businessAccountService = businessAccountService;
        this.encryptionService = encryptionService;
        this.integrationRepository = integrationRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.permissionDiagnosticService = permissionDiagnosticService;
    }

    @Transactional
    public int completeConnection(String code, String state) {

        if (code == null || code.isBlank()
                || state == null || state.isBlank()) {
            throw new IllegalArgumentException(
                    "Instagram authorization code or state is missing."
            );
        }

        // Validate and consume the one-time OAuth state.
        Long userId = stateService.consumeState(state);

        // Exchange the authorization code for a Meta token.
        InstagramOAuthTokenResponse tokenResponse =
                tokenService.exchangeCode(code);

        String accessToken = tokenResponse.getAccessToken();
        permissionDiagnosticService.diagnose(accessToken);

        // Retrieve the business portfolio ID.
        InstagramBusinessContextResponse businessContext =
                businessContextService.getBusinessContext(accessToken);

        String businessId = businessContext.getClientBusinessId();

        if (businessId == null || businessId.isBlank()) {
            throw new IllegalStateException(
                    "Meta did not return a business portfolio ID."
            );
        }

        // Discover Instagram accounts assigned to this integration.
        InstagramBusinessAccountResponse accountResponse =
                businessAccountService.getAssignedAccounts(accessToken);

        List<InstagramBusinessAccountResponse.InstagramAccount> accounts =
                accountResponse.getData();

        if (accounts == null || accounts.isEmpty()) {
            throw new IllegalStateException(
                    "No Instagram accounts were assigned to this Meta integration."
            );
        }

        // Store the encrypted token once per user/business integration.
        InstagramBusinessIntegration integration =
                integrationRepository
                        .findByUserIdAndBusinessId(userId, businessId)
                        .orElseGet(InstagramBusinessIntegration::new);

        integration.setUserId(userId);
        integration.setBusinessId(businessId);
        integration.setEncryptedAccessToken(
                encryptionService.encrypt(accessToken)
        );
        integration.setTokenExpiresAt(
                tokenResponse.getExpiresIn() == null
                        ? null
                        : Instant.now().plusSeconds(
                        tokenResponse.getExpiresIn()
                )
        );
        integration.setStatus("CONNECTED");

        integrationRepository.save(integration);

        // Save or update each discovered Instagram account.
        int savedCount = 0;

        for (InstagramBusinessAccountResponse.InstagramAccount account : accounts) {

            if (account.getId() == null || account.getId().isBlank()
                    || account.getUsername() == null
                    || account.getUsername().isBlank()) {
                continue;
            }

            SocialAccount socialAccount =
                    socialAccountRepository
                            .findByUserIdAndPlatformAndPlatformAccountId(
                                    userId,
                                    Platform.INSTAGRAM,
                                    account.getId()
                            )
                            .orElseGet(SocialAccount::new);

            socialAccount.setUserId(userId);
            socialAccount.setPlatform(Platform.INSTAGRAM);
            socialAccount.setPlatformAccountId(account.getId());
            socialAccount.setBusinessId(businessId);
            socialAccount.setUsername(account.getUsername());
            socialAccount.setDisplayName(account.getUsername());
            socialAccount.setProfileUrl(
                    "https://www.instagram.com/"
                            + account.getUsername()
                            + "/"
            );
            socialAccount.setStatus("CONNECTED");

            socialAccountRepository.save(socialAccount);
            savedCount++;
        }

        if (savedCount == 0) {
            throw new IllegalStateException(
                    "Meta returned no valid Instagram accounts."
            );
        }

        return savedCount;
    }
}
