
package com.growfollowers.analytics.controller;

import com.growfollowers.analytics.service.AnalyticsRetentionService;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/analytics/retention")
@Profile("dev")
public class AnalyticsRetentionController {

    private final AnalyticsRetentionService retentionService;

    public AnalyticsRetentionController(
            AnalyticsRetentionService retentionService
    ) {
        this.retentionService = retentionService;
    }

    @PostMapping("/cleanup")
    public Map<String, Object> triggerCleanup() {

        int deletedRecords =
                retentionService.deleteOldSnapshots();

        return Map.of(
                "message", "Analytics retention cleanup completed",
                "deletedRecords", deletedRecords
        );
    }
}
