
package com.growfollowers.socialmedia.controller;

import com.growfollowers.socialmedia.dto.SocialAccountRequest;
import com.growfollowers.socialmedia.dto.SocialAccountResponse;
import com.growfollowers.socialmedia.entity.Platform;
import com.growfollowers.socialmedia.service.SocialAccountService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/social-accounts")
public class SocialAccountController {

    private final SocialAccountService socialAccountService;

    public SocialAccountController(SocialAccountService socialAccountService) {
        this.socialAccountService = socialAccountService;
    }

    // Connect a social media account
    @PostMapping
    public ResponseEntity<SocialAccountResponse> connectAccount(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody SocialAccountRequest request
    ) {
        SocialAccountResponse response =
                socialAccountService.connectAccount(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all connected accounts
    @GetMapping
    public ResponseEntity<List<SocialAccountResponse>> getUserAccounts(
            @AuthenticationPrincipal Long userId
    ) {
        return ResponseEntity.ok(
                socialAccountService.getUserAccounts(userId)
        );
    }

    // Get one connected account
    @GetMapping("/{accountId}")
    public ResponseEntity<SocialAccountResponse> getAccount(
            @PathVariable Long accountId,
            @AuthenticationPrincipal Long userId
    ) {
        return ResponseEntity.ok(
                socialAccountService.getAccount(accountId, userId)
        );
    }

    // Disconnect an account
    @DeleteMapping("/{accountId}")
    public ResponseEntity<Void> disconnectAccount(
            @PathVariable Long accountId,
            @AuthenticationPrincipal Long userId
    ) {
        socialAccountService.disconnectAccount(accountId, userId);

        return ResponseEntity.noContent().build();
    }


    // Update an account
    @PutMapping("/{accountId}")
    public ResponseEntity<SocialAccountResponse> updateAccount(
            @PathVariable Long accountId,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody SocialAccountRequest request
    ) {
        SocialAccountResponse response =
                socialAccountService.updateAccount(
                        accountId,
                        userId,
                        request
                );

        return ResponseEntity.ok(response);
    }


    @GetMapping(params = "platform")
    public ResponseEntity<List<SocialAccountResponse>> getAccountsByPlatform(
            @AuthenticationPrincipal Long userId,
            @RequestParam Platform platform
    ) {
        return ResponseEntity.ok(
                socialAccountService.getUserAccountsByPlatform(
                        userId,
                        platform
                )
        );
    }


    @GetMapping(params = {"page", "size"})
    public ResponseEntity<Page<SocialAccountResponse>> getUserAccountsPaginated(
            @AuthenticationPrincipal Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ) {
        return ResponseEntity.ok(
                socialAccountService.getUserAccountsPaginated(
                        userId,
                        page,
                        size
                )
        );
    }



}
