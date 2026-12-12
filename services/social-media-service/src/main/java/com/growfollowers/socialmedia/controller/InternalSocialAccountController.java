package com.growfollowers.socialmedia.controller;

import com.growfollowers.socialmedia.dto.SocialAccountResponse;
import com.growfollowers.socialmedia.service.SocialAccountService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/social-accounts")
public class InternalSocialAccountController {

    private final SocialAccountService socialAccountService;

    public InternalSocialAccountController(
            SocialAccountService socialAccountService
    ) {
        this.socialAccountService = socialAccountService;
    }

    @GetMapping
    public List<SocialAccountResponse> getAllAccounts() {

        return socialAccountService.getAllAccountsForInternalService();
    }
}
