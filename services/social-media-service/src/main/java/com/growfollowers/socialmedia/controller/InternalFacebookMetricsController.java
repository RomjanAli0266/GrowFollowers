
package com.growfollowers.socialmedia.controller;

import com.growfollowers.socialmedia.service.facebook.FacebookAccountRecoveryService;
import com.growfollowers.socialmedia.service.facebook.FacebookMetricsService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/internal/facebook")
public class InternalFacebookMetricsController {

    private final FacebookMetricsService facebookMetricsService;
    private final FacebookAccountRecoveryService recoveryService;

    public InternalFacebookMetricsController(
            FacebookMetricsService facebookMetricsService,
            FacebookAccountRecoveryService recoveryService) {

        this.facebookMetricsService = facebookMetricsService;
        this.recoveryService = recoveryService;
    }

    @GetMapping("/{accountId}/metrics")
    public Map<String, Long> getMetrics(
            @PathVariable Long accountId,
            @RequestParam Long userId) {

        return facebookMetricsService.getPageMetrics(
                userId,
                accountId
        );
    }

    @PostMapping("/recover")
    public Map<String, Long> recoverAccount(
            @RequestParam Long userId,
            @RequestParam String pageId) {

        Long accountId = recoveryService.recoverAccount(
                userId,
                pageId
        );

        return Map.of("accountId", accountId);
    }
}
