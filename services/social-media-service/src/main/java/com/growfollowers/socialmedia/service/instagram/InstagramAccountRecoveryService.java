
package com.growfollowers.socialmedia.service.instagram;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.dto.InstagramBusinessAccountResponse;
import com.growfollowers.socialmedia.oauth.entity.InstagramBusinessIntegration;
import com.growfollowers.socialmedia.oauth.repository.InstagramBusinessIntegrationRepository;
import com.growfollowers.socialmedia.oauth.service.InstagramBusinessAccountService;
import com.growfollowers.socialmedia.oauth.service.InstagramTokenEncryptionService;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import java.util.HashSet;
import java.util.Set;

@Service
public class InstagramAccountRecoveryService {

    private final InstagramBusinessIntegrationRepository integrationRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final InstagramTokenEncryptionService encryptionService;
    private final InstagramBusinessAccountService businessAccountService;

    public InstagramAccountRecoveryService(
            InstagramBusinessIntegrationRepository integrationRepository,
            SocialAccountRepository socialAccountRepository,
            InstagramTokenEncryptionService encryptionService,
            InstagramBusinessAccountService businessAccountService) {

        this.integrationRepository = integrationRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.encryptionService = encryptionService;
        this.businessAccountService = businessAccountService;
    }

    @Transactional(noRollbackFor = ReconnectRequiredException.class)
    public List<Long> recoverAccounts(Long userId, String businessId) {

        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid user ID."
            );
        }

        if (businessId == null || !businessId.matches("[0-9]{1,100}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid Instagram business ID."
            );
        }

        InstagramBusinessIntegration integration =
                integrationRepository
                        .findByUserIdAndBusinessId(userId, businessId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Instagram integration not found."
                        ));

        if (integration.getEncryptedAccessToken() == null
                || integration.getEncryptedAccessToken().isBlank()) {

            markReconnectRequired(integration, userId, businessId);

            throw new ReconnectRequiredException(
                    HttpStatus.UNAUTHORIZED,
                    "Instagram access token is missing. Reconnect your account."
            );
        }

        if (integration.getTokenExpiresAt() != null
                && !integration.getTokenExpiresAt().isAfter(Instant.now())) {

            markReconnectRequired(integration, userId, businessId);

            throw new ReconnectRequiredException(
                    HttpStatus.UNAUTHORIZED,
                    "Instagram access token has expired. Reconnect your account."
            );
        }

        String accessToken;

        try {
            accessToken = encryptionService.decrypt(
                    integration.getEncryptedAccessToken()
            );
        } catch (IllegalStateException exception) {

            markReconnectRequired(integration, userId, businessId);

            throw new ReconnectRequiredException(
                    HttpStatus.UNAUTHORIZED,
                    "Instagram access token could not be decrypted. Reconnect your account."
            );
        }

        InstagramBusinessAccountResponse response;

        try {
            response = businessAccountService.getAssignedAccounts(accessToken);

        } catch (InstagramBusinessAccountService.MetaApiException exception) {

            if (exception.isInvalidAccessToken()) {
                markReconnectRequired(integration, userId, businessId);

                throw new ReconnectRequiredException(
                        HttpStatus.UNAUTHORIZED,
                        "Instagram access token is invalid. Reconnect your account."
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Instagram account recovery request failed with Meta."
            );
        }

        if (response == null || response.getData() == null
                || response.getData().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No Instagram accounts are assigned to this business integration."
            );
        }

        List<InstagramBusinessAccountResponse.InstagramAccount> accounts =
                response.getData();

        List<Long> recoveredAccountIds = new ArrayList<>();
        Set<String> processedPlatformAccountIds = new HashSet<>();

        for (InstagramBusinessAccountResponse.InstagramAccount discovered : accounts) {

            if (discovered.getId() == null
                    || discovered.getId().isBlank()
                    || discovered.getUsername() == null
                    || discovered.getUsername().isBlank()
                    || !processedPlatformAccountIds.add(discovered.getId())) {
                continue;
            }

            SocialAccount account =
                    socialAccountRepository
                            .findByUserIdAndPlatformAndPlatformAccountId(
                                    userId,
                                    Platform.INSTAGRAM,
                                    discovered.getId()
                            )
                            .orElseGet(SocialAccount::new);

            account.setUserId(userId);
            account.setPlatform(Platform.INSTAGRAM);
            account.setPlatformAccountId(discovered.getId());
            account.setBusinessId(businessId);
            account.setUsername(discovered.getUsername());
            account.setDisplayName(discovered.getUsername());
            account.setProfileUrl(
                    "https://www.instagram.com/"
                            + discovered.getUsername()
                            + "/"
            );
            account.setStatus("CONNECTED");

            SocialAccount savedAccount =
                    socialAccountRepository.save(account);

            recoveredAccountIds.add(savedAccount.getId());
        }

        if (recoveredAccountIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Meta returned no valid Instagram accounts."
            );
        }

        integration.setStatus("CONNECTED");
        integrationRepository.save(integration);

        return recoveredAccountIds;
    }

    private void markReconnectRequired(
            InstagramBusinessIntegration integration,
            Long userId,
            String businessId) {

        integration.setStatus("RECONNECT_REQUIRED");
        integrationRepository.save(integration);

        List<SocialAccount> accounts =
                socialAccountRepository
                        .findByUserIdAndPlatformAndBusinessId(
                                userId,
                                Platform.INSTAGRAM,
                                businessId
                        );

        for (SocialAccount account : accounts) {
            account.setStatus("RECONNECT_REQUIRED");
            socialAccountRepository.save(account);
        }
    }

    private static class ReconnectRequiredException
            extends ResponseStatusException {

        public ReconnectRequiredException(
                HttpStatus status,
                String reason) {
            super(status, reason);
        }
    }
}

