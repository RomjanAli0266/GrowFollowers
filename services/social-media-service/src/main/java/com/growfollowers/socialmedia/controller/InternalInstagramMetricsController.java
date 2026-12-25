
package com.growfollowers.socialmedia.controller;

import com.growfollowers.socialmedia.service.instagram.InstagramAccountRecoveryService;
import com.growfollowers.socialmedia.service.instagram.oauth.InstagramMetricsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/internal/instagram")
public class InternalInstagramMetricsController {

    private final InstagramMetricsService instagramMetricsService;
    private final InstagramAccountRecoveryService recoveryService;

    public InternalInstagramMetricsController(
            InstagramMetricsService instagramMetricsService,
            InstagramAccountRecoveryService recoveryService) {

        this.instagramMetricsService = instagramMetricsService;
        this.recoveryService = recoveryService;
    }

    @GetMapping("/{accountId}/metrics")
    public Map<String, Long> getMetrics(
            @PathVariable Long accountId,
            @RequestParam Long userId) {

        return instagramMetricsService.getProfileMetrics(
                userId,
                accountId
        );
    }

    @PostMapping("/recover")
    public Map<String, Object> recoverAccounts(
            @RequestParam Long userId,
            @RequestParam String businessId) {

        List<Long> accountIds = recoveryService.recoverAccounts(
                userId,
                businessId
        );

        return Map.of(
                "recoveredAccounts", accountIds,
                "count", accountIds.size()
        );
    }
}
