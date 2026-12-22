
package com.growfollowers.socialmedia.controller;

import com.growfollowers.socialmedia.service.instagram.oauth.InstagramMetricsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/internal/instagram")
public class InternalInstagramMetricsController {

    private final InstagramMetricsService instagramMetricsService;

    public InternalInstagramMetricsController(
            InstagramMetricsService instagramMetricsService) {
        this.instagramMetricsService = instagramMetricsService;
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
}
