
package com.growfollowers.user.controller;

import com.growfollowers.user.dto.*;
import com.growfollowers.user.service.UserService;

import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody RegisterRequest request) {

        UserResponse response =
                userService.registerUser(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> loginUser(
            @Valid @RequestBody LoginRequest request) {

        AuthResponse response =
                userService.loginUser(request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getUserProfile(
            @AuthenticationPrincipal UserDetails userDetails) {

        UserResponse response =
                userService.getUserProfile(userDetails.getUsername());

        return ResponseEntity.ok(response);
    }

    @GetMapping("/referral-code")
    public ResponseEntity<Map<String, String>> getReferralCode(
            @AuthenticationPrincipal UserDetails userDetails) {

        String referralCode =
                userService.getOrCreateReferralCode(
                        userDetails.getUsername());

        return ResponseEntity.ok(
                Map.of("referralCode", referralCode));
    }

    // Update authenticated user's profile
    @PutMapping("/profile")
    public ResponseEntity<UserResponse> updateProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody UpdateProfileRequest request) {

        UserResponse response =
                userService.updateProfile(
                        userDetails.getUsername(),
                        request);

        return ResponseEntity.ok(response);
    }

    // Change authenticated user's password
    @PutMapping("/change-password")
    public ResponseEntity<String> changePassword(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequest request) {

        userService.changePassword(
                userDetails.getUsername(),
                request);

        return ResponseEntity.ok(
                "Password changed successfully");
    }

    // Admin dashboard statistics
    @GetMapping("/dashboard/stats")
    public ResponseEntity<DashboardStatsResponse> getDashboardStats() {

        DashboardStatsResponse response =
                userService.getDashboardStats();

        return ResponseEntity.ok(response);
    }

    // Admin dashboard registration trends
    @GetMapping("/dashboard/registration-trends")
    public ResponseEntity<List<RegistrationTrendResponse>>
    getRegistrationTrends(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate) {

        List<RegistrationTrendResponse> response =
                userService.getRegistrationTrends(startDate, endDate);

        return ResponseEntity.ok(response);
    }
}
