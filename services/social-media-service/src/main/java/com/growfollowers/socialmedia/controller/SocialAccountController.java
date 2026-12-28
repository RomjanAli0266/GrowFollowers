
package com.growfollowers.socialmedia.controller;

import com.growfollowers.socialmedia.dto.SocialAccountRequest;
import com.growfollowers.socialmedia.dto.SocialAccountResponse;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.oauth.service.FacebookOAuthService;
import com.growfollowers.socialmedia.oauth.service.FacebookOAuthCallbackService;
import com.growfollowers.socialmedia.oauth.service.FacebookOAuthCallbackService.FacebookPageOption;
import com.growfollowers.socialmedia.oauth.service.InstagramOAuthService;
import com.growfollowers.socialmedia.oauth.service.InstagramOAuthCallbackService;
import com.growfollowers.socialmedia.service.SocialAccountService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/social-accounts")
public class SocialAccountController {

    private final SocialAccountService socialAccountService;
    private final InstagramOAuthService instagramOAuthService;
    private final InstagramOAuthCallbackService instagramOAuthCallbackService;
    private final FacebookOAuthService facebookOAuthService;
    private final FacebookOAuthCallbackService facebookOAuthCallbackService;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public SocialAccountController(
            SocialAccountService socialAccountService,
            InstagramOAuthService instagramOAuthService,
            InstagramOAuthCallbackService instagramOAuthCallbackService,
            FacebookOAuthService facebookOAuthService,
            FacebookOAuthCallbackService facebookOAuthCallbackService
    ) {
        this.socialAccountService = socialAccountService;
        this.instagramOAuthService = instagramOAuthService;
        this.instagramOAuthCallbackService = instagramOAuthCallbackService;
        this.facebookOAuthService = facebookOAuthService;
        this.facebookOAuthCallbackService = facebookOAuthCallbackService;
    }

    // Start Instagram OAuth
    @GetMapping("/instagram/connect")
    public ResponseEntity<Map<String, String>> connectInstagram(
            @AuthenticationPrincipal Long userId) {

        String authorizationUrl =
                instagramOAuthService.createAuthorizationUrl(userId);

        return ResponseEntity.ok(
                Map.of("authorizationUrl", authorizationUrl)
        );
    }

    // Instagram OAuth callback
    @GetMapping("/instagram/callback")
    public ResponseEntity<String> instagramCallback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error,
            @RequestParam(name = "error_description", required = false)
            String errorDescription) {

        if (error != null) {
            return ResponseEntity.badRequest().body(
                    "Instagram authorization was denied: "
                            + (errorDescription == null
                            ? error
                            : errorDescription)
            );
        }

        try {
            int connectedAccounts =
                    instagramOAuthCallbackService.completeConnection(
                            code,
                            state
                    );

            return ResponseEntity.ok(
                    "Instagram connected successfully. Accounts connected: "
                            + connectedAccounts
            );

        } catch (IllegalArgumentException | IllegalStateException exception) {
            return ResponseEntity.badRequest().body(
                    "Instagram connection failed: " + exception.getMessage()
            );
        }
    }

    // Start Facebook OAuth
    @GetMapping("/facebook/connect")
    public ResponseEntity<Map<String, String>> connectFacebook(
            @AuthenticationPrincipal Long userId,
            @RequestParam(required = false) String facebookPageId) {

        String authorizationUrl =
                facebookOAuthService.createAuthorizationUrl(
                        userId,
                        facebookPageId
                );

        return ResponseEntity.ok(
                Map.of("authorizationUrl", authorizationUrl)
        );
    }
    // Facebook OAuth callback
    @GetMapping("/facebook/callback")
    public ResponseEntity<Void> facebookCallback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error,
            @RequestParam(name = "error_reason", required = false)
            String errorReason,
            @RequestParam(name = "error_description", required = false)
            String errorDescription,
            @RequestParam(name = "error_code", required = false)
            String errorCode) {

        if (hasText(error)
                || hasText(errorReason)
                || hasText(errorDescription)
                || hasText(errorCode)) {

            return redirectToFrontend("error");
        }

        if (!hasText(code) || !hasText(state)) {
            return redirectToFrontend("error");
        }

        try {
            int discoveredPages =
                    facebookOAuthCallbackService.completeConnection(
                            code,
                            state
                    );

            if (discoveredPages < 1) {
                return redirectToFrontend("error");
            }

            return redirectToFrontend("select");

        } catch (IllegalArgumentException | IllegalStateException exception) {
            return redirectToFrontend("error");
        }
    }

    // Redirect Facebook OAuth result to the React frontend.
    private ResponseEntity<Void> redirectToFrontend(String status) {

        URI redirectUri = UriComponentsBuilder
                .fromUriString(frontendUrl)
                .path("/social-accounts")
                .queryParam("facebook", status)
                .build()
                .encode()
                .toUri();

        return ResponseEntity
                .status(HttpStatus.SEE_OTHER)
                .location(redirectUri)
                .build();
    }

    // List pending Facebook Pages for the authenticated user.
    @GetMapping("/facebook/pending-pages")
    public ResponseEntity<List<FacebookPageOption>> getPendingFacebookPages(
            @AuthenticationPrincipal Long userId) {

        return ResponseEntity.ok(
                facebookOAuthCallbackService.getPendingPages(userId)
        );
    }

    // Select and activate one of the authenticated user's pending Pages.
    @PostMapping("/facebook/select-page")
    public ResponseEntity<Map<String, String>> selectFacebookPage(
            @AuthenticationPrincipal Long userId,
            @RequestBody FacebookPageSelectionRequest request) {

        if (request == null || !hasText(request.pageId())) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Facebook Page ID is required.")
            );
        }

        try {
            facebookOAuthCallbackService.selectPage(
                    userId,
                    request.pageId()
            );

            return ResponseEntity.ok(
                    Map.of("message", "Facebook Page connected successfully.")
            );

        } catch (IllegalArgumentException | IllegalStateException exception) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", sanitizeMessage(exception.getMessage()))
            );
        }
    }

    public record FacebookPageSelectionRequest(String pageId) {
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String sanitizeMessage(String value) {
        if (value == null) {
            return "";
        }

        String sanitized = value
                .replaceAll("[\\r\\n\\t]", " ")
                .trim();

        return sanitized.length() > 300
                ? sanitized.substring(0, 300)
                : sanitized;
    }

    // Manually connect an account
    @PostMapping
    public ResponseEntity<SocialAccountResponse> connectAccount(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody SocialAccountRequest request) {

        SocialAccountResponse response =
                socialAccountService.connectAccount(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all accounts
    @GetMapping
    public ResponseEntity<List<SocialAccountResponse>> getUserAccounts(
            @AuthenticationPrincipal Long userId) {

        return ResponseEntity.ok(
                socialAccountService.getUserAccounts(userId)
        );
    }

    // Get one account
    @GetMapping("/{accountId}")
    public ResponseEntity<SocialAccountResponse> getAccount(
            @PathVariable Long accountId,
            @AuthenticationPrincipal Long userId) {

        return ResponseEntity.ok(
                socialAccountService.getAccount(accountId, userId)
        );
    }

    // Disconnect account
    @DeleteMapping("/{accountId}")
    public ResponseEntity<Void> disconnectAccount(
            @PathVariable Long accountId,
            @AuthenticationPrincipal Long userId) {

        socialAccountService.disconnectAccount(accountId, userId);
        return ResponseEntity.noContent().build();
    }

    // Update account
    @PutMapping("/{accountId}")
    public ResponseEntity<SocialAccountResponse> updateAccount(
            @PathVariable Long accountId,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody SocialAccountRequest request) {

        SocialAccountResponse response =
                socialAccountService.updateAccount(
                        accountId,
                        userId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    // Filter accounts by platform
    @GetMapping(params = "platform")
    public ResponseEntity<List<SocialAccountResponse>> getAccountsByPlatform(
            @AuthenticationPrincipal Long userId,
            @RequestParam Platform platform) {

        return ResponseEntity.ok(
                socialAccountService.getUserAccountsByPlatform(
                        userId,
                        platform
                )
        );
    }

    // Paginated accounts
    @GetMapping(params = {"page", "size"})
    public ResponseEntity<Page<SocialAccountResponse>> getUserAccountsPaginated(
            @AuthenticationPrincipal Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {

        return ResponseEntity.ok(
                socialAccountService.getUserAccountsPaginated(
                        userId,
                        page,
                        size
                )
        );
    }
}
