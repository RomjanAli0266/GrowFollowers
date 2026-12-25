
package com.growfollowers.user.controller;

import com.growfollowers.user.dto.UserResponse;
import com.growfollowers.user.dto.UpdateUserRoleRequest;
import com.growfollowers.user.dto.AdminActivityLogResponse;
import com.growfollowers.user.dto.TopReferrerResponse;
import com.growfollowers.user.dto.RegistrationTrendResponse;
import com.growfollowers.user.service.UserService;
import com.growfollowers.user.service.AdminActivityLogService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserService userService;
    private final AdminActivityLogService adminActivityLogService;

    public AdminController(
            UserService userService,
            AdminActivityLogService adminActivityLogService) {
        this.userService = userService;
        this.adminActivityLogService = adminActivityLogService;
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping("/users/{userId}/role")
    public ResponseEntity<UserResponse> updateUserRole(
            @PathVariable Long userId,
            @Valid @RequestBody UpdateUserRoleRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        UserResponse response = userService.updateUserRole(
                userId,
                request.getRole(),
                userDetails.getUsername()
        );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/users/{userId}/status")
    public ResponseEntity<UserResponse> updateUserStatus(
            @PathVariable Long userId,
            @RequestBody Map<String, Boolean> request,
            @AuthenticationPrincipal UserDetails userDetails) {

        Boolean active = request.get("active");

        if (active == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "The active field is required");
        }

        UserResponse response = userService.updateUserStatus(
                userId,
                active,
                userDetails.getUsername()
        );

        return ResponseEntity.ok(response);
    }

    // Acquisition source distribution
    @GetMapping("/analytics/acquisition-sources")
    public ResponseEntity<List<com.growfollowers.user.dto.AcquisitionSourceStatsResponse>>
    getAcquisitionSourceStats() {

        return ResponseEntity.ok(
                userService.getAcquisitionSourceStats()
        );
    }

    // Monthly acquisition comparison
    @GetMapping("/analytics/monthly-acquisition")
    public ResponseEntity<List<com.growfollowers.user.dto.MonthlyAcquisitionResponse>>
    getMonthlyAcquisitionStats() {

        return ResponseEntity.ok(
                userService.getMonthlyAcquisitionStats()
        );
    }

    // Referral analytics summary
    @GetMapping("/analytics/referrals/summary")
    public ResponseEntity<Map<String, Object>> getReferralAnalyticsSummary() {
        return ResponseEntity.ok(
                userService.getReferralAnalyticsSummary()
        );
    }

    // Top users who referred successful registrations
    @GetMapping("/analytics/referrals/top-referrers")
    public ResponseEntity<List<TopReferrerResponse>> getTopReferrers() {
        return ResponseEntity.ok(
                userService.getTopReferrers()
        );
    }

    // Daily referral registration trends
    @GetMapping("/analytics/referrals/history")
    public ResponseEntity<List<RegistrationTrendResponse>>
    getReferralRegistrationHistory(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {

        return ResponseEntity.ok(
                userService.getReferralRegistrationTrends(
                        startDate,
                        endDate
                )
        );
    }

    @GetMapping("/activity-logs")
    public ResponseEntity<Page<AdminActivityLogResponse>> getActivityLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String actorEmail,
            @RequestParam(required = false) String targetUserEmail,
            @RequestParam(required = false) Long targetUserId,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate) {

        return ResponseEntity.ok(
                adminActivityLogService.getActivityLogs(
                        page,
                        size,
                        actorEmail,
                        targetUserEmail,
                        targetUserId,
                        actionType,
                        fromDate,
                        toDate
                )
        );
    }
}
