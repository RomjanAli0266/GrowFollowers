package com.growfollowers.analytics.controller;

import com.growfollowers.analytics.dto.*;
import com.growfollowers.analytics.entity.AnalyticsSnapshot;
import com.growfollowers.analytics.service.AnalyticsSnapshotService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsSnapshotService analyticsSnapshotService;

    public AnalyticsController(
            AnalyticsSnapshotService analyticsSnapshotService) {
        this.analyticsSnapshotService = analyticsSnapshotService;
    }

    // Save analytics snapshot
    @PostMapping("/snapshots")
    public ResponseEntity<AnalyticsSnapshot> saveSnapshot(
            @AuthenticationPrincipal Long userId,
            HttpServletRequest httpRequest,
            @Valid @RequestBody AnalyticsRequest request) {

        String authorizationHeader =
                httpRequest.getHeader(HttpHeaders.AUTHORIZATION);

        AnalyticsSnapshot snapshot =
                analyticsSnapshotService.saveSnapshot(
                        userId,
                        authorizationHeader,
                        request
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(snapshot);
    }

    // Get all analytics for logged-in user
    @GetMapping
    public ResponseEntity<List<AnalyticsSnapshot>> getUserAnalytics(
            @AuthenticationPrincipal Long userId) {

        return ResponseEntity.ok(
                analyticsSnapshotService.getUserAnalytics(userId)
        );
    }

    // Get analytics for a specific social account
    @GetMapping("/account/{socialAccountId}")
    public ResponseEntity<List<AnalyticsSnapshot>> getAccountAnalytics(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long socialAccountId) {

        return ResponseEntity.ok(
                analyticsSnapshotService.getAccountAnalytics(
                        userId,
                        socialAccountId
                )
        );
    }

    // Get analytics by platform
    @GetMapping("/platform/{platform}")
    public ResponseEntity<List<AnalyticsSnapshot>> getPlatformAnalytics(
            @AuthenticationPrincipal Long userId,
            @PathVariable String platform) {

        return ResponseEntity.ok(
                analyticsSnapshotService.getPlatformAnalytics(
                        userId,
                        platform
                )
        );
    }


    @GetMapping("/summary")
    public ResponseEntity<AnalyticsSummaryResponse> getAnalyticsSummary(
            @AuthenticationPrincipal Long userId
    ) {
        AnalyticsSummaryResponse summary =
                analyticsSnapshotService.getAnalyticsSummary(userId);

        return ResponseEntity.ok(summary);
    }

    @GetMapping("/account/{socialAccountId}/history")
    public ResponseEntity<List<AnalyticsSnapshot>> getAccountAnalyticsHistory(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long socialAccountId
    ) {
        List<AnalyticsSnapshot> history =
                analyticsSnapshotService.getAccountAnalyticsHistory(
                        userId,
                        socialAccountId
                );

        return ResponseEntity.ok(history);
    }

    @GetMapping("/account/{socialAccountId}/growth")
    public ResponseEntity<FollowerGrowthResponse> getFollowerGrowth(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long socialAccountId
    ) {
        FollowerGrowthResponse growth =
                analyticsSnapshotService.getFollowerGrowth(
                        userId,
                        socialAccountId
                );

        return ResponseEntity.ok(growth);
    }

    @GetMapping("/platform-comparison")
    public ResponseEntity<List<PlatformComparisonResponse>> getPlatformComparison(
            @AuthenticationPrincipal Long userId
    ) {
        List<PlatformComparisonResponse> comparison =
                analyticsSnapshotService.getPlatformComparison(userId);

        return ResponseEntity.ok(comparison);
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AnalyticsDashboardResponse> getAnalyticsDashboard(
            @AuthenticationPrincipal Long userId
    ) {
        AnalyticsDashboardResponse dashboard =
                analyticsSnapshotService.getAnalyticsDashboard(userId);

        return ResponseEntity.ok(dashboard);
    }

    @GetMapping("/date-range")
    public ResponseEntity<List<AnalyticsSnapshot>> getAnalyticsByDateRange(
            @AuthenticationPrincipal Long userId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate
    ) {
        List<AnalyticsSnapshot> analytics =
                analyticsSnapshotService.getAnalyticsByDateRange(
                        userId,
                        startDate,
                        endDate
                );

        return ResponseEntity.ok(analytics);
    }

    @GetMapping("/account/{socialAccountId}/period-growth")
    public ResponseEntity<PeriodGrowthResponse> getPeriodGrowth(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long socialAccountId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate
    ) {
        PeriodGrowthResponse growth =
                analyticsSnapshotService.getPeriodGrowth(
                        userId,
                        socialAccountId,
                        startDate,
                        endDate
                );

        return ResponseEntity.ok(growth);
    }

    // Get historical analytics trends for a social account

    @GetMapping("/account/{socialAccountId}/trends")
    public ResponseEntity<Page<AnalyticsTrendResponse>> getAnalyticsTrends(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long socialAccountId,
            @RequestParam LocalDateTime startDate,
            @RequestParam LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be non-negative and size must be between 1 and 100"
            );
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<AnalyticsTrendResponse> trends =
                analyticsSnapshotService.getAnalyticsTrends(
                        userId,
                        socialAccountId,
                        startDate,
                        endDate,
                        pageable
                );

        return ResponseEntity.ok(trends);
    }


}
