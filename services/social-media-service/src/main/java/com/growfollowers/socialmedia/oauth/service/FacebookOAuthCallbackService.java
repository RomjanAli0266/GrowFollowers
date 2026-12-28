
package com.growfollowers.socialmedia.oauth.service;

import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.entity.SocialAccount;
import com.growfollowers.socialmedia.oauth.dto.FacebookOAuthTokenResponse;
import com.growfollowers.socialmedia.oauth.dto.FacebookPageListResponse;
import com.growfollowers.socialmedia.oauth.entity.FacebookPageIntegration;
import com.growfollowers.socialmedia.oauth.repository.FacebookPageIntegrationRepository;
import com.growfollowers.socialmedia.repository.SocialAccountRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.time.Instant;

@Service
public class FacebookOAuthCallbackService {

    private static final Logger logger =
            LoggerFactory.getLogger(FacebookOAuthCallbackService.class);

    private static final String PENDING_SELECTION = "PENDING_SELECTION";
    private static final String CONNECTED = "CONNECTED";
    private static final String DISCONNECTED = "DISCONNECTED";

    private final InstagramOAuthStateService stateService;
    private final FacebookOAuthTokenService tokenService;
    private final FacebookPageDiscoveryService pageDiscoveryService;
    private final InstagramTokenEncryptionService encryptionService;
    private final FacebookPageIntegrationRepository integrationRepository;
    private final SocialAccountRepository socialAccountRepository;

    public FacebookOAuthCallbackService(
            InstagramOAuthStateService stateService,
            FacebookOAuthTokenService tokenService,
            FacebookPageDiscoveryService pageDiscoveryService,
            InstagramTokenEncryptionService encryptionService,
            FacebookPageIntegrationRepository integrationRepository,
            SocialAccountRepository socialAccountRepository
    ) {
        this.stateService = stateService;
        this.tokenService = tokenService;
        this.pageDiscoveryService = pageDiscoveryService;
        this.encryptionService = encryptionService;
        this.integrationRepository = integrationRepository;
        this.socialAccountRepository = socialAccountRepository;
    }

    @Transactional
    public int completeConnection(String code, String state) {

        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException(
                    "Facebook authorization code is missing."
            );
        }

        if (state == null || state.isBlank()) {
            throw new IllegalArgumentException(
                    "Facebook OAuth state is missing."
            );
        }

        InstagramOAuthStateService.OAuthStateData stateData =
                stateService.consumeStateDetails(state);

        Long userId = stateData.getUserId();

        if (userId == null) {
            throw new IllegalStateException(
                    "Facebook OAuth user could not be identified."
            );
        }

        FacebookOAuthTokenResponse tokenResponse =
                tokenService.exchangeCode(code);

        if (tokenResponse == null
                || tokenResponse.getAccessToken() == null
                || tokenResponse.getAccessToken().isBlank()) {
            throw new IllegalStateException(
                    "Facebook did not return a valid access token."
            );
        }

        String userAccessToken = tokenResponse.getAccessToken();

        List<FacebookPageListResponse.FacebookPage> pages =
                pageDiscoveryService.getManagedPages(userAccessToken);

        if (pages == null || pages.isEmpty()) {

            String requestedPageId = stateData.getFacebookPageId();

            if (requestedPageId != null && !requestedPageId.isBlank()) {

                logger.info(
                        "Automatic Facebook Page discovery returned no Pages. "
                                + "Trying requested Page ID. userId={}",
                        userId
                );

                FacebookPageListResponse.FacebookPage requestedPage =
                        pageDiscoveryService.getPageById(
                                requestedPageId,
                                userAccessToken
                        );

                pages = new ArrayList<>();
                pages.add(requestedPage);

            } else {
                throw new IllegalStateException(
                        "No Facebook Pages were found for this account. "
                                + "Verify your Page access and grant the required "
                                + "Pages permissions."
                );
            }
        }

        int savedCount = saveDiscoveredPages(userId, pages);

        if (savedCount == 0) {
            throw new IllegalStateException(
                    "No usable Facebook Pages were returned by Meta."
            );
        }

        logger.info(
                "Facebook Page discovery completed. userId={}, "
                        + "discoveredPages={}, savedPages={}",
                userId,
                pages.size(),
                savedCount
        );

        return savedCount;
    }

    private int saveDiscoveredPages(
            Long userId,
            List<FacebookPageListResponse.FacebookPage> pages) {

        int savedCount = 0;
        Set<String> processedPageIds = new HashSet<>();

        for (FacebookPageListResponse.FacebookPage page : pages) {

            if (!hasUsablePageData(page)) {
                logger.warn(
                        "Skipping Facebook Page with incomplete data. userId={}",
                        userId
                );
                continue;
            }

            String pageId = page.getId().trim();

            if (!processedPageIds.add(pageId)) {
                continue;
            }

            Instant tokenExpiresAt =
                    tokenService.inspectPageToken(page.getAccessToken());

            String encryptedToken =
                    encryptionService.encrypt(page.getAccessToken());

            FacebookPageIntegration integration =
                    integrationRepository
                            .findByUserIdAndPageId(userId, pageId)
                            .orElseGet(FacebookPageIntegration::new);

            integration.setUserId(userId);
            integration.setPageId(pageId);
            integration.setPageName(page.getName().trim());
            integration.setEncryptedAccessToken(encryptedToken);
            integration.setTokenExpiresAt(tokenExpiresAt);

            SocialAccount socialAccount =
                    socialAccountRepository
                            .findByUserIdAndPlatformAndPlatformAccountId(
                                    userId,
                                    Platform.FACEBOOK,
                                    pageId
                            )
                            .orElse(null);

            boolean accountAlreadyConnected =
                    socialAccount != null
                            && CONNECTED.equalsIgnoreCase(
                            socialAccount.getStatus()
                    );

            integration.setStatus(
                    accountAlreadyConnected
                            ? CONNECTED
                            : PENDING_SELECTION
            );

            integrationRepository.save(integration);
            savedCount++;

            logger.info(
                    "Facebook Page prepared. userId={}, pageId={}, status={}",
                    userId,
                    pageId,
                    integration.getStatus()
            );
        }

        return savedCount;
    }

    @Transactional(readOnly = true)
    public List<FacebookPageOption> getPendingPages(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException("User ID is required.");
        }

        List<FacebookPageIntegration> integrations =
                integrationRepository.findByUserIdAndStatus(
                        userId,
                        PENDING_SELECTION
                );

        List<FacebookPageOption> result = new ArrayList<>();

        for (FacebookPageIntegration integration : integrations) {
            result.add(new FacebookPageOption(
                    integration.getPageId(),
                    integration.getPageName()
            ));
        }

        return result;
    }

    @Transactional
    public void selectPage(Long userId, String pageId) {

        if (userId == null) {
            throw new IllegalArgumentException("User ID is required.");
        }

        if (pageId == null || !pageId.trim().matches("\\d{1,100}")) {
            throw new IllegalArgumentException(
                    "A valid Facebook Page ID is required."
            );
        }

        String normalizedPageId = pageId.trim();

        FacebookPageIntegration integration =
                integrationRepository
                        .findByUserIdAndPageId(userId, normalizedPageId)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "This Facebook Page is not available "
                                        + "for your account."
                        ));

        if (!PENDING_SELECTION.equalsIgnoreCase(integration.getStatus())) {
            throw new IllegalStateException(
                    "This Facebook Page is not awaiting selection."
            );
        }

        SocialAccount socialAccount =
                socialAccountRepository
                        .findByUserIdAndPlatformAndPlatformAccountId(
                                userId,
                                Platform.FACEBOOK,
                                normalizedPageId
                        )
                        .orElseGet(SocialAccount::new);

        socialAccount.setUserId(userId);
        socialAccount.setPlatform(Platform.FACEBOOK);
        socialAccount.setPlatformAccountId(normalizedPageId);
        socialAccount.setUsername(integration.getPageName());
        socialAccount.setDisplayName(integration.getPageName());
        socialAccount.setProfileUrl(
                "https://www.facebook.com/" + normalizedPageId
        );
        socialAccount.setStatus(CONNECTED);

        socialAccountRepository.save(socialAccount);

        integration.setStatus(CONNECTED);
        integrationRepository.save(integration);

        logger.info(
                "Facebook Page selected and connected. userId={}, pageId={}",
                userId,
                normalizedPageId
        );
    }

    private boolean hasUsablePageData(
            FacebookPageListResponse.FacebookPage page) {

        return page != null
                && page.getId() != null
                && page.getId().trim().matches("\\d{1,100}")
                && page.getName() != null
                && !page.getName().isBlank()
                && page.getAccessToken() != null
                && !page.getAccessToken().isBlank();
    }

    public record FacebookPageOption(
            String pageId,
            String pageName
    ) {
    }
}
