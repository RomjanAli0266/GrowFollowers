
package com.growfollowers.socialmedia.controller;

import com.growfollowers.socialmedia.service.facebook.FacebookMetricsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/internal/facebook")
public class InternalFacebookMetricsController {

    private final FacebookMetricsService facebookMetricsService;

    public InternalFacebookMetricsController(
            FacebookMetricsService facebookMetricsService) {
        this.facebookMetricsService = facebookMetricsService;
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
}
