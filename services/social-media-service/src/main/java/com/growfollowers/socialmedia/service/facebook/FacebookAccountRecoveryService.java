
package com.growfollowers.socialmedia.service.facebook;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import org.springframework.transaction.annotation.Transactional;

@Service
public class FacebookAccountRecoveryService {

    private final FacebookPageIntegrationRepository integrationRepository;
    private final SocialAccountRepository socialAccountRepository;
    private final FacebookMetricsService facebookMetricsService;

    public FacebookAccountRecoveryService(
            FacebookPageIntegrationRepository integrationRepository,
            SocialAccountRepository socialAccountRepository,
            FacebookMetricsService facebookMetricsService) {

        this.integrationRepository = integrationRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.facebookMetricsService = facebookMetricsService;
    }

    /**
     * Recovers a missing Facebook SocialAccount using the user's
     * existing Facebook Page integration.
     *
     * The stored Page token is validated against Meta before any
     * SocialAccount record is created or reactivated.
     *
     * @return ID of the recovered or already-existing account.
     */

    @Transactional(
            noRollbackFor = FacebookMetricsService.ReconnectRequiredException.class
    )
    public Long recoverAccount(Long userId, String pageId) {

        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid user ID."
            );
        }

        if (pageId == null || !pageId.trim().matches("\\d{1,100}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid Facebook Page ID."
            );
        }

        String normalizedPageId = pageId.trim();

        FacebookPageIntegration integration =
                integrationRepository
                        .findByUserIdAndPageId(userId, normalizedPageId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Facebook Page integration not found."
                        ));

        String pageName = integration.getPageName();

        if (pageName == null || pageName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Facebook Page name is missing."
            );
        }

        if (pageName.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Facebook Page name exceeds the supported username length."
            );
        }

        // Validate the user's own stored Page token before changing data.
        facebookMetricsService.validatePageIntegration(
                userId,
                normalizedPageId
        );

        SocialAccount account = socialAccountRepository
                .findByUserIdAndPlatformAndPlatformAccountId(
                        userId,
                        Platform.FACEBOOK,
                        normalizedPageId
                )
                .orElse(null);

        if (account != null) {

            if (!"CONNECTED".equalsIgnoreCase(account.getStatus())) {
                account.setStatus("CONNECTED");
                account.setUsername(pageName);
                account.setDisplayName(pageName);
                account.setProfileUrl(
                        "https://www.facebook.com/" + normalizedPageId
                );

                account = socialAccountRepository.save(account);
            }

            return account.getId();
        }

        SocialAccount newAccount = new SocialAccount();

        newAccount.setUserId(userId);
        newAccount.setPlatform(Platform.FACEBOOK);
        newAccount.setPlatformAccountId(normalizedPageId);
        newAccount.setUsername(pageName);
        newAccount.setDisplayName(pageName);
        newAccount.setProfileUrl(
                "https://www.facebook.com/" + normalizedPageId
        );
        newAccount.setStatus("CONNECTED");

        SocialAccount savedAccount =
                socialAccountRepository.save(newAccount);

        return savedAccount.getId();
    }
}
